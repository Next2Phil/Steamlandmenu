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
 * Menü-Designs (Farbwelten, animierte Designs) und persönliche Client-Einstellungen
 * (config/citybuild-menu-client.json – wird bei Menü-Updates NICHT überschrieben).
 */
public final class Theme {
    public int panel, header, sidebar, border, text, muted;
    public int btn, btnHover, btnLine, btnText, btnDisabled, btnDisabledText;
    public int tabText, tabSelected, highlight, hoverBg;
    /** Heller Hintergrund: helle Farbcodes im Text werden abgedunkelt. */
    public boolean light;
    public String name = "abend";
    /** Animierter Hintergrund (leer = keiner): steam, stars, gears, royal, snow, deep, embers, neon, petals, circuit. */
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
        /** Eigener Menü-Hintergrund (Datei in config/steamland/hintergruende) und wie stark er abgedunkelt wird (%). */
        public String bgImage = "";
        public int bgDim = 55;
        /** Saison-Tipp schon gezeigt (z. B. "2026-12"). */
        public String seasonHint = "";
        /** Menü-Animationen (Öffnen, Übergänge, Klick-Wellen, Design-Effekte). */
        public boolean uiAnim = true;
        /** HUD-Animationen (Glanz, Hereingleiten, schwebende Beträge). */
        public boolean hudAnim = true;
        /** Ausgeblendete HUD-Bereiche (money, job, world, tasks, calendar, project, info, foot). */
        public java.util.List<String> hudHidden = new java.util.ArrayList<>();
        /** Icon-Stil: weich (Standard), messing, items, gold, neon, leuchtend (die letzten drei ab Ordensschwester). */
        public String iconStyle = "weich";
        /** HUD kompakt: nur eine Zeile pro Bereich (ohne Balken und Unterzeilen). */
        public boolean hudCompact = false;
        /** Eigene TAB-Liste im Menü-Design statt der Minecraft-Liste. */
        public boolean tabList = true;
        /** Start-Seite: eigene Reihenfolge und ausgeblendete Kacheln (Seitennamen ohne Farbcodes). */
        public java.util.List<String> startOrder = new java.util.ArrayList<>();
        public java.util.List<String> startHidden = new java.util.ArrayList<>();
        /** Einführungs-Tour schon gesehen. */
        public boolean tourDone = false;
        /** Angepinnte Knöpfe (Favoriten) – Kennung "Reiter/Beschriftung". */
        public java.util.List<String> favorites = new java.util.ArrayList<>();
        /** Barrierefreiheit: größere Schrift im Menü, starker Kontrast, Farbenblind-Modus. */
        public boolean bigText = false;
        public boolean highContrast = false;
        public boolean colorBlind = false;
        /** Einfaches Menü mit wenigen Knöpfen: auto = der Server entscheidet (neue Spieler), an, aus. */
        public String simpleMenu = "auto";
        /** Gewähltes Leistungs-Profil (leer = eigene Werte), die Werte von vorher und ob der Tipp schon kam. */
        public String perfProfile = "";
        public java.util.Map<String, String> perfBackup = new java.util.LinkedHashMap<>();
        public boolean perfHint = false;
        /** Kompaktansicht: kleineres Menü ohne Erklärtexte. */
        public boolean compactMenu = false;
        /** Ausgeschaltete Klänge (money, level, quest, post, arrive) und ihre Lautstärke in Prozent. */
        public java.util.List<String> soundsOff = new java.util.ArrayList<>();
        public int soundVolume = 60;
        /** Schnellrad: acht Felder als "Knopf-Typ|Befehl" (leer = Feld ist frei). */
        public java.util.List<String> wheel = new java.util.ArrayList<>(java.util.List.of(WheelScreen.DEFAULT));
        /** Vom Server freigeschaltete Vorteile (supporter, team) – zuletzt bekannter Stand. */
        public String perks = "";
    }

    /** Alle Designs in Menü-Reihenfolge. */
    public static final String[] ALL = {"abend", "dunkel", "hell", "kupfer", "mitternacht", "moos", "pergament", "rubin",
            "dampfwerk", "sternenkuppel", "zahnwerk", "stadtrat",
            "winternacht", "tiefsee", "glut", "neonstadt", "kirschbluete", "schaltkreis"};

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
        boolean changed = !p.equals(settings().perks);
        if (changed) {
            settings().perks = p;
            save();
        }
        current = null;
        if (changed) {
            MenuScreen.rightsChanged();
        }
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
            if (settings().highContrast) {
                contrast(current);
            }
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

    /** Starker Kontrast: fast schwarze Flächen, weißer Text, gelbe Markierung, deutliche Rahmen, keine Hintergrund-Effekte. */
    private static void contrast(Theme t) {
        set(t, 0xFA0A0A0A, 0xFF000000, 0xFF050505, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFE0E0E0, 0xFF1A1A1A, 0xFF333300,
                0xFFFFFF00, 0xFFFFFFFF, 0xFF101010, 0xFF9A9A9A, 0xFFFFFFFF, 0xFFFFFF00, 0x66FFFF00, 0x33FFFF00);
        t.light = false;
        t.fx = "";
    }

    /** Neu laden (nach Änderung der Barrierefreiheit). */
    public static void refresh() {
        current = null;
    }

    /** Farbenblind-Modus: Grün → Blau, Rot → Orange (für Balken, Ping, Hinweise). */
    public static int safe(int argb) {
        if (!settings().colorBlind) {
            return argb;
        }
        int r = (argb >> 16) & 0xFF, g = (argb >> 8) & 0xFF, b = argb & 0xFF, a = argb & 0xFF000000;
        if (g > r + 40 && g > b + 20) {
            return a | 0x3D8BFF; // grün → blau
        }
        if (r > g + 60 && r > b + 40) {
            return a | 0xFF9A1F; // rot → orange
        }
        return argb;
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
            case "winternacht" -> {
                t.name = "winternacht";
                t.fx = "snow";
                t.tier = "supporter";
                set(t, 0xEE101A2A, 0xFF17253B, 0xFF0C1422, 0x88BFE3FF, 0xFFEAF4FF, 0xFF9DB4CC, 0xFF1B2A42, 0xFF26395A, 0xFF7FB2E5,
                        0xFFF6FBFF, 0xFF141F31, 0xFF5D6E84, 0xFFB7CCE4, 0xFFFFFFFF, 0x33BFE3FF, 0x1EBFE3FF);
            }
            case "tiefsee" -> {
                t.name = "tiefsee";
                t.fx = "deep";
                t.tier = "supporter";
                set(t, 0xEE06202A, 0xFF0A2E3B, 0xFF041820, 0x8838D9C9, 0xFFDDF7F4, 0xFF84B9B4, 0xFF0D3542, 0xFF134A5A, 0xFF22A39A,
                        0xFFF0FFFD, 0xFF0A2832, 0xFF4E7A7A, 0xFF8FD6CF, 0xFF7CFFE9, 0x3338D9C9, 0x1E38D9C9);
            }
            case "glut" -> {
                t.name = "glut";
                t.fx = "embers";
                t.tier = "supporter";
                set(t, 0xEE1A0D08, 0xFF28130B, 0xFF140905, 0x88FF7A2E, 0xFFFFE9DA, 0xFFC99478, 0xFF2E160D, 0xFF452012, 0xFFD2541E,
                        0xFFFFF2E8, 0xFF22100A, 0xFF7A5446, 0xFFF0A27A, 0xFFFFB35A, 0x33FF7A2E, 0x1EFF7A2E);
            }
            case "neonstadt" -> {
                t.name = "neonstadt";
                t.fx = "neon";
                t.tier = "supporter";
                set(t, 0xEE120A22, 0xFF1C0F33, 0xFF0C0618, 0xAAFF3FD0, 0xFFF4E8FF, 0xFFB39BD6, 0xFF221240, 0xFF33195E, 0xFF00E5FF,
                        0xFFFFFFFF, 0xFF180C2C, 0xFF6A5A88, 0xFFE0A8FF, 0xFF4DF3FF, 0x40FF3FD0, 0x24FF3FD0);
            }
            case "kirschbluete" -> {
                t.name = "kirschbluete";
                t.fx = "petals";
                t.tier = "supporter";
                set(t, 0xEE2A1622, 0xFF3A1F2F, 0xFF20101A, 0x88FFB7D5, 0xFFFFEEF5, 0xFFD6A5BC, 0xFF3F2233, 0xFF5A2F48, 0xFFE58FB5,
                        0xFFFFF6FA, 0xFF2E1825, 0xFF84677A, 0xFFF2BBD3, 0xFFFFD1E6, 0x33FFB7D5, 0x1EFFB7D5);
            }
            case "schaltkreis" -> {
                t.name = "schaltkreis";
                t.fx = "circuit";
                t.tier = "supporter";
                set(t, 0xEE160A0A, 0xFF231010, 0xFF100606, 0x88FF3B3B, 0xFFF6E6E6, 0xFFB89090, 0xFF2A1313, 0xFF3E1A1A, 0xFFB52222,
                        0xFFFFF0F0, 0xFF1E0E0E, 0xFF705454, 0xFFE89A9A, 0xFFFF5A5A, 0x33FF3B3B, 0x1EFF3B3B);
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
