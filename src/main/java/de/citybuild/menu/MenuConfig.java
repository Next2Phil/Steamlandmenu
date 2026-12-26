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
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Inhalt des Menüs. Wird aus config/citybuild-menu.json geladen.
 * Fehlt die Datei, wird die mitgelieferte Standard-Datei dorthin kopiert.
 */
public class MenuConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static String defaultResource() {
        return Lang.german() ? "/assets/citybuildmenu/default_menu.json" : "/assets/citybuildmenu/default_menu_en.json";
    }

    public static String fileName() {
        return Lang.german() ? "citybuild-menu.json" : "citybuild-menu-en.json";
    }

    /** Wird die mitgelieferte Version höher, ersetzt die Mod die alte Datei automatisch (Backup: .bak). */
    public int configVersion = 0;
    public String title = "&6&lCityBuild";
    public String subtitle = "";
    public String footer = "";
    /** Akzentfarbe als Hex, z.B. "#E8A33D". */
    public String accentColor = "#E8A33D";
    public boolean showOnFirstJoin = true;
    public String firstJoinTab = "";
    public boolean inventoryButton = true;
    /** Adresse für den Knopf "▶ … beitreten" im Hauptmenü (leer = kein Knopf). */
    public String serverAddress = "";
    public String serverName = "Steamland";
    /** Name in der Multiplayer-Liste. */
    public String serverListName = "§6Steamland §7– Community Edition";
    /** Server automatisch in die Multiplayer-Liste eintragen. */
    public boolean addToServerList = true;
    /** Leer = auf allen Servern. Sonst nur, wenn die Serveradresse einen dieser Texte enthält (für Auto-Öffnen). */
    public List<String> onlyOnServers = new ArrayList<>();
    /** Hauptpunkte der Seitenleiste. Leer = alte, flache Tab-Liste. */
    public List<Section> sections = new ArrayList<>();
    public List<Tab> tabs = new ArrayList<>();
    /** Einfaches Menü für neue Spieler: wenige Seiten ohne Hauptpunkte. Leer = es gibt nur das volle Menü. */
    public List<Tab> simpleTabs = new ArrayList<>();

    /** Aufklappbarer Hauptpunkt; seine Unterseiten sind die Tabs mit section = name. */
    public static class Section {
        public String name = "Bereich";
        public String icon = "minecraft:paper";
        /** Gegenstand für den Icon-Stil "Minecraft-Items" (wenn icon ein eigenes Bild ist). */
        public String item = "";
        /** Überschrift der Übersichtsseite. */
        public String title = "";
        public List<String> text = new ArrayList<>();
        /** Schlüssel eines Server-Werts, der als kleine Zahl/Markierung neben dem Namen steht (z. B. badge.community). */
        public String badge = "";
        /** Farbe des Bereichs (#RRGGBB) für Knöpfe und Karten. */
        public String color = "";
        public boolean adminOnly = false;
        public boolean teamOnly = false;
    }

    public static class Tab {
        public String name = "Tab";
        public String icon = "minecraft:paper";
        /** Gegenstand für den Icon-Stil "Minecraft-Items" (wenn icon ein eigenes Bild ist). */
        public String item = "";
        /** info (Standard) oder players (Liste der Online-Spieler zum Auswählen). */
        public String type = "info";
        public String title = "";
        /** Nur für Spieler mit OP-Level 2+ sichtbar. */
        public boolean adminOnly = false;
        /** Nur für das Team (Mod, Architekt, Admin) sichtbar. */
        public boolean teamOnly = false;
        public List<String> text = new ArrayList<>();
        public List<Btn> buttons = new ArrayList<>();
        /** Name des Hauptpunkts, unter dem dieser Tab aufklappt. */
        public String section = "";
        /** Eine Zeile Erklärung auf der Übersichtsseite. */
        public String desc = "";
        /** Schlüssel eines Server-Werts für die Übersichtsseite (z. B. money, plot, job). */
        public String live = "";
    }

    /** Eingabefeld eines Formular-Knopfs (type=form). */
    public static class Field {
        public String k = "";
        public String l = "";
        /** text | word | number | player | choice */
        public String t = "text";
        public String d = "";
        public String h = "";
        public boolean opt = false;
        /** In Anführungszeichen einsetzen (Namen mit Leerzeichen). */
        public boolean q = false;
        public List<String> o = new ArrayList<>();
    }

    public static class Btn {
        public String label = "Button";
        public String tooltip = "";
        /** Optionales Item-Icon, z.B. "minecraft:compass". */
        public String icon = "";
        /** Vor dem Ausführen nachfragen. */
        public boolean confirm = false;
        /** command | chat | url | tab | advancements | close */
        public String type = "command";
        public String value = "";
        /** Menü nach dem Klick schließen (nur bei type=command). */
        public boolean close = true;
        /** Nur bei type=group: Unterknöpfe, die sich wie ein Ordner öffnen. */
        public List<Btn> buttons = new ArrayList<>();
        /** Nur bei type=group: Erklärtext über den Unterknöpfen. */
        public List<String> text = new ArrayList<>();
        /** Nur bei type=form: Eingabefelder, eingesetzt in value als {schlüssel}. */
        public List<Field> fields = new ArrayList<>();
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

    public int accent() {
        try {
            String hex = accentColor.trim().replace("#", "");
            return Integer.parseInt(hex, 16) & 0xFFFFFF;
        } catch (Exception e) {
            return 0xE8A33D;
        }
    }

    public static Path path() {
        return FMLPaths.CONFIGDIR.get().resolve(fileName());
    }

    public static MenuConfig load() {
        Path file = path();
        MenuConfig bundled = loadDefault();
        try {
            if (Files.exists(file)) {
                MenuConfig cfg;
                try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                    cfg = GSON.fromJson(reader, MenuConfig.class);
                }
                if (cfg != null && cfg.configVersion >= bundled.configVersion) {
                    return cfg.sanitize();
                }
                // Veraltete Datei: sichern und durch die neue Standard-Datei ersetzen
                int old = cfg == null ? 0 : cfg.configVersion;
                Files.copy(file, file.resolveSibling(fileName() + ".bak-v" + old), StandardCopyOption.REPLACE_EXISTING);
                CityBuildMenu.LOGGER.info("{} war Version {}, aktualisiert auf {}", fileName(), old, bundled.configVersion);
            }
            try (InputStream in = MenuConfig.class.getResourceAsStream(defaultResource())) {
                if (in != null) {
                    Files.createDirectories(file.getParent());
                    Files.copy(in, file, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        } catch (Exception e) {
            CityBuildMenu.LOGGER.error("Fehler in {} – nutze Standard-Menü. Bitte JSON prüfen!", file, e);
        }
        return bundled;
    }

    private static MenuConfig loadDefault() {
        try (InputStream in = MenuConfig.class.getResourceAsStream(defaultResource())) {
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
        if (accentColor == null) accentColor = "#E8A33D";
        if (firstJoinTab == null) firstJoinTab = "";
        if (onlyOnServers == null) onlyOnServers = new ArrayList<>();
        if (tabs == null) tabs = new ArrayList<>();
        if (simpleTabs == null) simpleTabs = new ArrayList<>();
        tabs.removeIf(t -> t == null);
        simpleTabs.removeIf(t -> t == null);
        List<Tab> all = new ArrayList<>(tabs);
        all.addAll(simpleTabs);
        for (Tab t : all) {
            if (t.name == null) t.name = "Tab";
            if (t.icon == null) t.icon = "minecraft:paper";
            if (t.type == null) t.type = "info";
            if (t.title == null || t.title.isBlank()) t.title = t.name;
            if (t.text == null) t.text = new ArrayList<>();
            if (t.buttons == null) t.buttons = new ArrayList<>();
            t.buttons.removeIf(b -> b == null);
            for (Btn b : t.buttons) {
                if (b.label == null) b.label = "?";
                if (b.tooltip == null) b.tooltip = "";
                if (b.type == null) b.type = "command";
                if (b.value == null) b.value = "";
                if (b.icon == null) b.icon = "";
            }
        }
        if (tabs.isEmpty()) {
            Tab t = new Tab();
            t.name = "Info";
            t.text.add(Lang.tr("citybuildmenu.notabs.file", fileName()));
            tabs.add(t);
        }
        return this;
    }
}
