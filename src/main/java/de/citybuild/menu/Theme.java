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
    /** Animierter Hintergrund (leer = keiner): steam, stars, gears, royal. */
    public String fx = "";
    /** Freischaltung: "" = für alle, "supporter" = Unterstützer/Ordensschwester/Team, "team" = nur Team. */
    public String tier = "";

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
        /** Steamland-HUD statt der Seitenleiste anzeigen. */
        public boolean hud = true;
        /** HUD links statt rechts. */
        public boolean hudLeft = false;
        /** HUD-Größe (1.0 = normal). */
        public float hudScale = 1.0f;
        /** HUD-Höhe: 0 = oben, 1 = Mitte, 2 = unten. */
        public int hudVertical = 1;
        /** HUD-Deckkraft in Prozent (20–100). */
        public int hudOpacity = 100;
        /** HUD-Animationen (Glanz, Hereingleiten, schwebende Beträge). */
        public boolean hudAnim = true;
        /** Ausgeblendete HUD-Bereiche (money, job, world, tasks, calendar, project, info, foot). */
        public java.util.List<String> hudHidden = new java.util.ArrayList<>();
        /** Vom Server freigeschaltete Vorteile (supporter, team) – zuletzt bekannter Stand. */
        public String perks = "";
    }

    /** Alle Designs in Menü-Reihenfolge. */
    public static final String[] ALL = {"abend", "dunkel", "hell", "kupfer", "mitternacht", "moos", "pergament", "rubin",
            "dampfwerk", "sternenkuppel", "zahnwerk", "stadtrat"};

    public static boolean isTheme(String name) {
        for (String n : ALL) {
            if (n.equalsIgnoreCase(name)) {
                return true;
            }
        }
        return false;
    }

    public static boolean hasPerk(String perk) {
        String p = settings().perks == null ? "" : settings().perks;
        for (String s : p.split(",")) {
            if (s.trim().equalsIgnoreCase(perk)) {
                return true;
            }
        }
        return false;
    }

    /** Darf der Spieler dieses Design benutzen? */
    public static boolean unlocked(String name) {
        String tier = of(name).tier;
        if (tier.isEmpty()) {
            return true;
        }
        if (tier.equals("team")) {
            return hasPerk("team");
        }
        return hasPerk("supporter") || hasPerk("team");
    }

    public static String tierOf(String name) {
        return of(name).tier;
    }

    /** Neue Freischaltungen vom Server. */
    public static void setPerks(String perks) {
        String p = perks == null ? "" : perks;
        if (!p.equals(settings().perks)) {
            settings().perks = p;
            save();
        }
        current = null;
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
            String n = settings().theme;
            current = unlocked(n) ? of(n) : of("abend");
        }
        return current;
    }

    public static void set(String name) {
        settings().theme = name;
        current = null;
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

    private static void set(Theme t, int panel, int header, int sidebar, int border, int text, int muted, int btn, int btnHover,
                            int btnLine, int btnText, int btnDisabled, int btnDisabledText, int tabText, int tabSelected, int highlight, int hoverBg) {
        t.panel = panel;
        t.header = header;
        t.sidebar = sidebar;
        t.border = border;
        t.text = text;
        t.muted = muted;
        t.btn = btn;
        t.btnHover = btnHover;
        t.btnLine = btnLine;
        t.btnText = btnText;
        t.btnDisabled = btnDisabled;
        t.btnDisabledText = btnDisabledText;
        t.tabText = tabText;
        t.tabSelected = tabSelected;
        t.highlight = highlight;
        t.hoverBg = hoverBg;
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
            case "mitternacht" -> {
                t.name = "mitternacht";
                set(t, 0xF0101828, 0xFF16223A, 0xFF0C1322, 0x664FC3F7, 0xFFE3ECF7, 0xFF8FA6C2, 0xFF1A2842, 0xFF243759, 0xFF3B5A86,
                        0xFFF2F7FF, 0xFF131C2E, 0xFF56667E, 0xFF9FB8D6, 0xFF8FD8FF, 0x334FC3F7, 0x1E4FC3F7);
            }
            case "moos" -> {
                t.name = "moos";
                set(t, 0xF0142018, 0xFF1C2E21, 0xFF101A13, 0x66C9A14A, 0xFFE6F0DF, 0xFF9DB590, 0xFF203527, 0xFF2C4835, 0xFF6B7A35,
                        0xFFF4FFEE, 0xFF17241B, 0xFF5F7363, 0xFFB8CF9F, 0xFFE8D27A, 0x33C9A14A, 0x1EC9A14A);
            }
            case "pergament" -> {
                t.name = "pergament";
                t.light = true;
                set(t, 0xF2F3E7CF, 0xFFE8D7B4, 0xFFEEDDBD, 0x668A5A2C, 0xFF3A2614, 0xFF7A5A3A, 0xFFFBF2DF, 0xFFF0E0BE, 0xFFC79A5A,
                        0xFF2E1D0E, 0xFFEDE2CC, 0xFFA8957A, 0xFF6B4A2A, 0xFF8A3B12, 0x228A5A2C, 0x148A5A2C);
            }
            case "rubin" -> {
                t.name = "rubin";
                set(t, 0xF0220E12, 0xFF331419, 0xFF1A0A0D, 0x66E8B84A, 0xFFF7E4E0, 0xFFC79A94, 0xFF3A171E, 0xFF52202A, 0xFF8C2F3A,
                        0xFFFFF1EC, 0xFF26101A, 0xFF7A5A5E, 0xFFE0A9A0, 0xFFFFD27A, 0x33E8B84A, 0x1EE8B84A);
            }
            case "dampfwerk" -> {
                t.name = "dampfwerk";
                t.fx = "steam";
                t.tier = "supporter";
                set(t, 0xEE1A1C1F, 0xFF24272B, 0xFF141619, 0x88D9A441, 0xFFF0E6D6, 0xFFAFA28E, 0xFF2A2D31, 0xFF3A3E44, 0xFFB07A2E,
                        0xFFFFF5E6, 0xFF1E2023, 0xFF6A6560, 0xFFD6BE92, 0xFFFFC65A, 0x33D9A441, 0x1ED9A441);
            }
            case "sternenkuppel" -> {
                t.name = "sternenkuppel";
                t.fx = "stars";
                t.tier = "supporter";
                set(t, 0xEE0B0E24, 0xFF12163A, 0xFF080A1C, 0x889D7CFF, 0xFFEDEBFF, 0xFFA59FD6, 0xFF181D48, 0xFF242B66, 0xFF5A4FC2,
                        0xFFFFFFFF, 0xFF10132E, 0xFF5A5880, 0xFFBDB4F2, 0xFF9CF0FF, 0x339D7CFF, 0x1E9D7CFF);
            }
            case "zahnwerk" -> {
                t.name = "zahnwerk";
                t.fx = "gears";
                t.tier = "supporter";
                set(t, 0xEE231710, 0xFF33220F, 0xFF1A110A, 0x88F0B445, 0xFFFBEBD2, 0xFFC8A67C, 0xFF3A2614, 0xFF50351B, 0xFFA8702A,
                        0xFFFFF4E0, 0xFF261A10, 0xFF7A6450, 0xFFE6C08A, 0xFFFFD27A, 0x33F0B445, 0x1EF0B445);
            }
            case "stadtrat" -> {
                t.name = "stadtrat";
                t.fx = "royal";
                t.tier = "team";
                set(t, 0xEE0E0E10, 0xFF18181C, 0xFF0A0A0C, 0xAAFFD27A, 0xFFF5EFE0, 0xFFB8AC8A, 0xFF1C1C22, 0xFF2A2A33, 0xFFC9A14A,
                        0xFFFFF8E8, 0xFF141418, 0xFF66604E, 0xFFE3CF94, 0xFFFFE08A, 0x40FFD27A, 0x22FFD27A);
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
