package de.citybuild.menu;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.neoforged.fml.loading.FMLPaths;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Inhalt des Menüs. Wird aus config/citybuild-menu.json geladen.
 * Fehlt die Datei, wird die mitgelieferte Standard-Datei dorthin kopiert.
 */
public class MenuConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final String DEFAULT_RESOURCE = "/assets/citybuildmenu/default_menu.json";
    public static final String FILE_NAME = "citybuild-menu.json";

    public String title = "&6&lCityBuild";
    public String subtitle = "";
    public String footer = "";
    public boolean showOnFirstJoin = true;
    public String firstJoinTab = "";
    public boolean inventoryButton = true;
    /** Leer = auf allen Servern. Sonst nur, wenn die Serveradresse einen dieser Texte enthält (für Auto-Öffnen). */
    public List<String> onlyOnServers = new ArrayList<>();
    public List<Tab> tabs = new ArrayList<>();

    public static class Tab {
        public String name = "Tab";
        public String icon = "minecraft:paper";
        public String title = "";
        /** Nur für Spieler mit OP-Level 2+ sichtbar. */
        public boolean adminOnly = false;
        public List<String> text = new ArrayList<>();
        public List<Btn> buttons = new ArrayList<>();
    }

    public static class Btn {
        public String label = "Button";
        public String tooltip = "";
        /** command | chat | url | tab | advancements | close */
        public String type = "command";
        public String value = "";
        /** Menü nach dem Klick schließen (nur bei type=command). */
        public boolean close = true;
    }

    public boolean serverMatches(String serverKey) {
        if (onlyOnServers == null || onlyOnServers.isEmpty()) {
            return true;
        }
        String key = serverKey.toLowerCase(Locale.ROOT);
        for (String s : onlyOnServers) {
            if (s != null && !s.isBlank() && key.contains(s.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    public static Path path() {
        return FMLPaths.CONFIGDIR.get().resolve(FILE_NAME);
    }

    public static MenuConfig load() {
        Path file = path();
        try {
            if (!Files.exists(file)) {
                try (InputStream in = MenuConfig.class.getResourceAsStream(DEFAULT_RESOURCE)) {
                    if (in != null) {
                        Files.createDirectories(file.getParent());
                        Files.copy(in, file);
                    }
                }
            }
            if (Files.exists(file)) {
                try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                    MenuConfig cfg = GSON.fromJson(reader, MenuConfig.class);
                    if (cfg != null) {
                        return cfg.sanitize();
                    }
                }
            }
        } catch (Exception e) {
            CityBuildMenu.LOGGER.error("Fehler in {} – nutze Standard-Menü. Bitte JSON prüfen!", file, e);
        }
        return loadDefault();
    }

    private static MenuConfig loadDefault() {
        try (InputStream in = MenuConfig.class.getResourceAsStream(DEFAULT_RESOURCE)) {
            if (in != null) {
                MenuConfig cfg = GSON.fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), MenuConfig.class);
                if (cfg != null) {
                    return cfg.sanitize();
                }
            }
        } catch (Exception e) {
            CityBuildMenu.LOGGER.error("Standard-Menü konnte nicht geladen werden", e);
        }
        return new MenuConfig().sanitize();
    }

    /** Fehlende Felder auffüllen, damit das Menü nie abstürzt. */
    private MenuConfig sanitize() {
        if (title == null) title = "CityBuild";
        if (subtitle == null) subtitle = "";
        if (footer == null) footer = "";
        if (firstJoinTab == null) firstJoinTab = "";
        if (onlyOnServers == null) onlyOnServers = new ArrayList<>();
        if (tabs == null) tabs = new ArrayList<>();
        tabs.removeIf(t -> t == null);
        for (Tab t : tabs) {
            if (t.name == null) t.name = "Tab";
            if (t.icon == null) t.icon = "minecraft:paper";
            if (t.title == null || t.title.isBlank()) t.title = t.name;
            if (t.text == null) t.text = new ArrayList<>();
            if (t.buttons == null) t.buttons = new ArrayList<>();
            t.buttons.removeIf(b -> b == null);
            for (Btn b : t.buttons) {
                if (b.label == null) b.label = "?";
                if (b.tooltip == null) b.tooltip = "";
                if (b.type == null) b.type = "command";
                if (b.value == null) b.value = "";
            }
        }
        if (tabs.isEmpty()) {
            Tab t = new Tab();
            t.name = "Info";
            t.text.add("Keine Tabs in config/" + FILE_NAME + " gefunden.");
            tabs.add(t);
        }
        return this;
    }
}
