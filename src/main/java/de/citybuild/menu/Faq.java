package de.citybuild.menu;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Die Suche versteht ganze Fragen: „wo sind meine items nach dem tod“ findet den Todesort.
 * Fragen und Antworten stehen in faq.txt. Verglichen werden Wortstämme, kleine Tippfehler zählen auch.
 */
final class Faq {
    private Faq() {
    }

    /** kind = Knopf-Typ des Menüs (command, tour, hudsettings …), value = Befehl. */
    record Entry(String kind, String value, String question, String answer, Set<String> words, Set<String> title) {
    }

    private static List<Entry> entries;
    private static boolean german;

    /** Füllwörter: kommen in fast jeder Frage vor und sagen nichts über das Thema. */
    private static final Set<String> STOP = Set.of("wie", "was", "wo", "wer", "wann", "warum", "wieso", "woran", "ist", "sind", "bin", "der", "die", "das", "den", "dem",
            "ein", "eine", "einen", "einem", "einer", "ich", "du", "wir", "man", "mir", "mich", "mein", "meine", "meinen", "meinem", "meiner", "dein", "deine", "es", "im", "in",
            "an", "am", "auf", "aus", "zu", "zum", "zur", "von", "vom", "mit", "fuer", "und", "oder", "nach", "bei", "kann", "koennen", "darf", "will", "moechte", "muss", "soll",
            "hier", "da", "dort", "denn", "eigentlich", "bitte", "mal", "nicht", "gibt", "habe", "hat", "haben", "werde", "wird", "komme", "kommt", "gehe", "machen", "mache", "bekomme", "bekommt", "bekommen", "krieg", "kriege", "viel", "ganz", "noch", "so", "um", "als", "ihr", "sich",
            "how", "what", "where", "who", "when", "why", "is", "are", "the", "a", "do", "does", "i", "my", "me", "to", "of", "for", "and", "or", "can", "on", "it",
            "you", "your", "with", "from", "at", "be", "have", "has", "get", "there", "want", "should", "please");

    private static synchronized List<Entry> all() {
        boolean de = Lang.german();
        if (entries != null && german == de) {
            return entries;
        }
        List<Entry> l = new ArrayList<>();
        try (InputStream in = Faq.class.getResourceAsStream("/assets/" + CityBuildMenu.MODID + "/faq.txt")) {
            if (in != null) {
                BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                for (String line = r.readLine(); line != null; line = r.readLine()) {
                    String[] c = line.split(" \\| ");
                    if (line.startsWith("#") || c.length != 6) {
                        continue;
                    }
                    String kind = "command", value = c[0].trim();
                    if (value.startsWith("!")) {
                        String[] kv = value.substring(1).split(":", 2);
                        kind = kv[0];
                        value = kv.length > 1 ? kv[1] : "";
                    }
                    String q = c[de ? 2 : 4].trim(), a = c[de ? 3 : 5].trim();
                    l.add(new Entry(kind, value, q, a, words(c[1] + " " + c[2] + " " + c[4]), words(q)));
                }
            }
        } catch (Exception e) {
            CityBuildMenu.LOGGER.warn("Fragen-Suche nicht lesbar", e);
        }
        entries = l;
        german = de;
        return l;
    }

    /** Text in Wortstämme zerlegen, ohne Füllwörter. */
    static Set<String> words(String text) {
        Set<String> out = new LinkedHashSet<>();
        String s = text.toLowerCase(Locale.ROOT).replace("ä", "ae").replace("ö", "oe").replace("ü", "ue").replace("ß", "ss").replace("'", "");
        for (String w : s.split("[^a-z0-9]+")) {
            if (w.length() > 1 && !STOP.contains(w)) {
                out.add(stem(w));
            }
        }
        return out;
    }

    private static String stem(String w) {
        for (String end : new String[]{"ungen", "ern", "en", "er", "es", "em", "ing", "e", "n", "s", "t"}) {
            if (w.length() - end.length() >= 4 && w.endsWith(end)) {
                return w.substring(0, w.length() - end.length());
            }
        }
        return w;
    }

    /** Wie gut passt ein gesuchtes Wort zu einem vorhandenen? 0 = gar nicht, 3 = genau. */
    private static int match(String want, Set<String> have) {
        if (have.contains(want)) {
            return 3;
        }
        int best = 0;
        for (String h : have) {
            if (want.length() >= 3 && h.startsWith(want) || h.length() >= 4 && want.startsWith(h)) {
                best = 2;
            } else if (best == 0 && want.length() >= 5 && Math.abs(h.length() - want.length()) <= 1 && oneOff(want, h)) {
                best = 1;
            }
        }
        return best;
    }

    /** Höchstens ein Tippfehler (falscher, fehlender, zusätzlicher oder vertauschter Buchstabe). */
    static boolean oneOff(String a, String b) {
        int i = 0, max = Math.min(a.length(), b.length());
        while (i < max && a.charAt(i) == b.charAt(i)) {
            i++;
        }
        String ra = a.substring(i), rb = b.substring(i);
        if (ra.isEmpty() || rb.isEmpty()) {
            return ra.length() + rb.length() <= 1;
        }
        return ra.substring(1).equals(rb.substring(1)) || ra.substring(1).equals(rb) || ra.equals(rb.substring(1))
                || ra.length() > 1 && rb.length() > 1 && ra.charAt(0) == rb.charAt(1) && ra.charAt(1) == rb.charAt(0) && ra.substring(2).equals(rb.substring(2));
    }

    /** Punkte für einen Text: jedes gefundene Wort zählt, gar nichts gefunden = 0. */
    static int score(Set<String> query, Set<String> have) {
        int sum = 0;
        for (String q : query) {
            sum += match(q, have);
        }
        return sum;
    }

    /** Beste Antworten auf eine Frage (leer, wenn nichts wirklich passt). */
    static List<Entry> find(String query, int max) {
        Set<String> q = words(query);
        if (q.isEmpty() || query.trim().length() < 3) {
            return List.of();
        }
        record Hit(Entry e, int points) {
        }
        List<Hit> hits = new ArrayList<>();
        // mindestens die Hälfte der Wörter muss passen, sonst ist es geraten
        int need = Math.max(2, q.size());
        for (Entry e : all()) {
            int p = score(q, e.words);
            if (p >= need) {
                hits.add(new Hit(e, p * 40 + score(q, e.title) * 10 - e.title.size())); // bei Gleichstand gewinnt die kürzere Frage
            }
        }
        hits.sort(Comparator.comparingInt(Hit::points).reversed());
        List<Entry> out = new ArrayList<>();
        int best = hits.isEmpty() ? 0 : hits.get(0).points;
        for (Hit h : hits) {
            if (out.size() < max && h.points * 2 >= best) {
                out.add(h.e);
            }
        }
        return out;
    }

    static List<Entry> list() {
        return all();
    }

    private static final Map<String, String> ICONS = Map.of("hudsettings", "minecraft:spyglass", "sounds", "minecraft:note_block", "wheel", "minecraft:compass",
            "theme", "minecraft:painting", "access", "minecraft:spyglass", "perf", "minecraft:redstone", "voicesettings", "minecraft:note_block", "tour", "minecraft:book",
            "players", "minecraft:player_head");

    /** Eintrag als Menü-Knopf. known = Knöpfe des Menüs: gibt es den Befehl dort schon (mit Eingabefeldern), wird dieser benutzt. */
    static MenuConfig.Btn button(Entry e, List<MenuConfig.Btn> known) {
        MenuConfig.Btn b = new MenuConfig.Btn();
        b.type = e.kind;
        b.value = e.value;
        b.icon = ICONS.getOrDefault(e.kind, "minecraft:book");
        for (MenuConfig.Btn k : known) {
            if (k.value != null && k.value.equals(e.value) && (e.kind.equals(k.type) || e.kind.equals("command") && "form".equals(k.type))) {
                b.type = k.type;
                b.icon = k.icon;
                b.fields = k.fields;
                b.confirm = k.confirm;
                b.close = k.close;
                break;
            }
        }
        b.label = "&e? &f" + e.question;
        b.tooltip = e.answer;
        return b;
    }
}
