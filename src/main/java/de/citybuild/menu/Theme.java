package de.citybuild.menu;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.neoforged.fml.loading.FMLPaths;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Menü-Designs (dunkel, hell, kupfer) und persönliche Client-Einstellungen
 * (config/citybuild-menu-client.json – wird bei Menü-Updates NICHT überschrieben).
 */
public final class Theme {
    public int panel, header, sidebar, border, text, muted;
    public int btn, btnHover, btnLine, btnText, btnDisabled, btnDisabledText;
    public int tabText, tabSelected, highlight, hoverBg;
    /** Heller Hintergrund: helle Farbcodes im Text werden abgedunkelt. */
    public boolean light;
    public String name = "abend";

    private static Theme current;

    public static final class Settings {
        public String theme = "abend";
        /** 2 = Abendrot-Design eingeführt (alte Standard-Einstellung "dunkel" wird einmalig umgestellt). */
        public int themeVersion = 2;
        /** Eigene Akzentfarbe (Hex) – leer = die des Servers. */
        public String accent = "";
        /** Adresse für den "Steamland beitreten"-Knopf im Hauptmenü – leer = aus dem Menü-Config. */
        public String joinAddress = "";
        /** Zuletzt in die Serverliste eingetragene Adresse (intern). */
        public String serverListAddress = "";
        /** Shop-/Auktionspreise im Item-Tooltip anzeigen. */
        public boolean priceTooltip = true;
    }

    private static Settings settings;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve("citybuild-menu-client.json");
    }

    public static Settings settings() {
        if (settings == null) {
            try {
                if (Files.exists(file())) {
                    try (Reader r = Files.newBufferedReader(file(), StandardCharsets.UTF_8)) {
                        settings = GSON.fromJson(r, Settings.class);
                    }
                }
            } catch (Exception e) {
                CityBuildMenu.LOGGER.warn("citybuild-menu-client.json unlesbar – Standard", e);
            }
            if (settings == null) {
                settings = new Settings();
            }
            if (settings.themeVersion < 2) {
                if (settings.theme == null || settings.theme.equals("dunkel")) {
                    settings.theme = "abend";
                }
                settings.themeVersion = 2;
                save();
            }
        }
        return settings;
    }

    public static void save() {
        try (Writer w = Files.newBufferedWriter(file(), StandardCharsets.UTF_8)) {
            GSON.toJson(settings(), w);
        } catch (Exception e) {
            CityBuildMenu.LOGGER.warn("Konnte Client-Einstellungen nicht speichern", e);
        }
    }

    public static Theme c() {
        if (current == null) {
            current = of(settings().theme);
        }
        return current;
    }

    public static void set(String name) {
        settings().theme = name;
        current = of(name);
        save();
    }

    public static int accent(int serverAccent) {
        String a = settings().accent;
        if (a == null || a.isBlank()) {
            return serverAccent;
        }
        try {
            return Integer.parseInt(a.replace("#", ""), 16) & 0xFFFFFF;
        } catch (NumberFormatException e) {
            return serverAccent;
        }
    }

    public static void setAccent(String hex) {
        settings().accent = hex == null || hex.equalsIgnoreCase("reset") ? "" : hex;
        save();
    }

    /** Auf hellem Hintergrund wären §f/§7/§e … kaum lesbar – passende dunkle Töne verwenden. */
    public static String adapt(String s) {
        if (!c().light || s == null) {
            return s;
        }
        StringBuilder out = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            out.append(ch);
            if (ch == '§' && i + 1 < s.length()) {
                char code = Character.toLowerCase(s.charAt(i + 1));
                char mapped = switch (code) {
                    case 'f' -> '0';
                    case '7' -> '8';
                    case 'e' -> '6';
                    case 'a' -> '2';
                    case 'b' -> '3';
                    case 'd' -> '5';
                    case 'c' -> '4';
                    case '9' -> '1';
                    default -> code;
                };
                out.append(mapped);
                i++;
            }
        }
        return out.toString();
    }

    private static Theme of(String name) {
        Theme t = new Theme();
        switch (name == null ? "" : name) {
            case "hell" -> {
                t.light = true;
                t.name = "hell";
                t.panel = 0xF2F4F4F7;
                t.header = 0xFFE3E3EA;
                t.sidebar = 0xFFE9E9EF;
                t.border = 0x33000000;
                t.text = 0xFF202028;
                t.muted = 0xFF5A5A66;
                t.btn = 0xFFFFFFFF;
                t.btnHover = 0xFFE4E4EE;
                t.btnLine = 0xFFC8C8D4;
                t.btnText = 0xFF15151C;
                t.btnDisabled = 0xFFEDEDF0;
                t.btnDisabledText = 0xFFA0A0AA;
                t.tabText = 0xFF4A4A55;
                t.tabSelected = 0xFF000000;
                t.highlight = 0x22000000;
                t.hoverBg = 0x12000000;
            }
            case "kupfer" -> {
                t.name = "kupfer";
                t.panel = 0xF21C1410;
                t.header = 0xFF2A1D14;
                t.sidebar = 0xFF160F0B;
                t.border = 0x44E8A33D;
                t.text = 0xFFF1E0C8;
                t.muted = 0xFFB8946A;
                t.btn = 0xFF2E2016;
                t.btnHover = 0xFF3E2B1C;
                t.btnLine = 0xFF5A3B22;
                t.btnText = 0xFFFFF3E0;
                t.btnDisabled = 0xFF1E150F;
                t.btnDisabledText = 0xFF6E5A46;
                t.tabText = 0xFFC9A77F;
                t.tabSelected = 0xFFFFFFFF;
                t.highlight = 0x30E8A33D;
                t.hoverBg = 0x18E8A33D;
            }
            case "dunkel" -> {
                t.name = "dunkel";
                t.panel = 0xF2131318;
                t.header = 0xFF1A1A22;
                t.sidebar = 0xFF0F0F14;
                t.border = 0x33FFFFFF;
                t.text = 0xFFD9D9E0;
                t.muted = 0xFF8A8A96;
                t.btn = 0xFF21212B;
                t.btnHover = 0xFF2D2D3B;
                t.btnLine = 0xFF30303E;
                t.btnText = 0xFFFFFFFF;
                t.btnDisabled = 0xFF15151B;
                t.btnDisabledText = 0xFF5E5E6A;
                t.tabText = 0xFFA9A9B4;
                t.tabSelected = 0xFFFFFFFF;
                t.highlight = 0x30FFFFFF;
                t.hoverBg = 0x18FFFFFF;
            }
            default -> {
                // Abendrot: Pflaume + Messing, passend zum Steamland-Startmenü
                t.name = "abend";
                t.panel = 0xF0241830;
                t.header = 0xFF33203F;
                t.sidebar = 0xFF1C1226;
                t.border = 0x66E0A54A;
                t.text = 0xFFF6E7D2;
                t.muted = 0xFFC9A58A;
                t.btn = 0xFF3A2440;
                t.btnHover = 0xFF55324F;
                t.btnLine = 0xFF8A5A2C;
                t.btnText = 0xFFFFF4E0;
                t.btnDisabled = 0xFF261A2C;
                t.btnDisabledText = 0xFF7A6478;
                t.tabText = 0xFFD9B48C;
                t.tabSelected = 0xFFFFD27A;
                t.highlight = 0x33F0A050;
                t.hoverBg = 0x1EF0A050;
            }
        }
        return t;
    }
}
