package de.citybuild.menu;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Icon-Stile des Menüs und die Zuordnung von Knöpfen zu Symbolen.
 * Bilder liegen unter textures/gui/icons/&lt;stil&gt;/&lt;id&gt;.png (64×64); "leuchtend" nutzt die weichen Bilder
 * und pulsiert, "items" zeigt die Minecraft-Gegenstände aus der Menü-Konfiguration.
 */
public final class Icons {
    private Icons() {
    }

    /** Alle Stile in Menü-Reihenfolge. */
    public static final List<String> STYLES = List.of("weich", "messing", "items", "gold", "neon", "leuchtend");
    /** Nur ab Ordensschwester / Unterstützer / Team (rein optisch). */
    public static final Set<String> PREMIUM = Set.of("gold", "neon", "leuchtend");

    public static boolean allowed(String style) {
        return STYLES.contains(style) && (!PREMIUM.contains(style) || BgImage.allowed());
    }

    /** Der Stil, der gerade gilt (gesperrte oder unbekannte Stile fallen auf "weich" zurück). */
    public static String style() {
        String s = Theme.settings().iconStyle;
        return s != null && allowed(s) ? s : "weich";
    }

    public static boolean items() {
        return style().equals("items");
    }

    public static boolean glow() {
        return style().equals("leuchtend");
    }

    /** "citybuildmenu:icons/name" → Bild im aktuellen Stil (null bei Stil "items" oder fremden Icons). */
    public static ResourceLocation tex(String id) {
        String prefix = CityBuildMenu.MODID + ":icons/";
        if (id == null || !id.startsWith(prefix)) {
            return null;
        }
        return byName(id.substring(prefix.length()));
    }

    static ResourceLocation byName(String name) {
        String st = style();
        if (st.equals("items")) {
            return null;
        }
        String folder = st.equals("leuchtend") ? "weich" : st;
        return ResourceLocation.fromNamespaceAndPath(CityBuildMenu.MODID, "textures/gui/icons/" + folder + "/" + name + ".png");
    }

    // ------------------------------------------------------------------ Knopf → Symbol

    private static Map<String, String> two, one, types;
    private static Map<String, String> verbs;

    private static void load() {
        if (one != null) {
            return;
        }
        two = new HashMap<>();
        one = new HashMap<>();
        types = new HashMap<>();
        verbs = new HashMap<>();
        try (InputStream in = Icons.class.getResourceAsStream("/assets/" + CityBuildMenu.MODID + "/action_icons.json")) {
            if (in == null) {
                return;
            }
            JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            copy(o.getAsJsonObject("two"), two);
            copy(o.getAsJsonObject("one"), one);
            copy(o.getAsJsonObject("types"), types);
            JsonObject v = o.getAsJsonObject("verbs");
            if (v != null) {
                for (Map.Entry<String, JsonElement> e : v.entrySet()) {
                    JsonArray arr = e.getValue().getAsJsonArray();
                    for (JsonElement w : arr) {
                        verbs.put(w.getAsString(), e.getKey());
                    }
                }
            }
        } catch (Exception e) {
            CityBuildMenu.LOGGER.warn("Knopf-Symbole nicht lesbar", e);
        }
    }

    private static void copy(JsonObject o, Map<String, String> into) {
        if (o == null) {
            return;
        }
        for (Map.Entry<String, JsonElement> e : o.entrySet()) {
            into.put(e.getKey(), e.getValue().getAsString());
        }
    }

    /** Symbol-Name (z. B. "a_bank") für einen Knopf, oder null. */
    public static String actionName(String type, String value) {
        load();
        String t = type == null ? "command" : type.toLowerCase(Locale.ROOT);
        String v = value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
        if (v.startsWith("/")) {
            v = v.substring(1);
        }
        if (t.equals("theme")) {
            if (v.startsWith("#")) {
                return types.get("theme:#");
            }
            String s = types.get("theme:" + v);
            return s != null ? s : types.get("theme");
        }
        if (!t.equals("command") && !t.equals("form")) {
            return types.get(t);
        }
        String[] w = v.split("\\s+");
        if (w.length == 0 || w[0].isEmpty()) {
            return null;
        }
        if (w.length > 1) {
            String s = two.get(w[0] + " " + w[1]);
            if (s != null) {
                return s;
            }
            s = verbs.get(w[1]);
            if (s != null) {
                return s;
            }
        }
        return one.get(w[0]);
    }

    /** Bild für einen Knopf im aktuellen Stil, oder null (dann bleibt das Item). */
    public static ResourceLocation action(MenuConfig.Btn b) {
        if (b == null || items()) {
            return null;
        }
        String name;
        if ("group".equalsIgnoreCase(b.type)) {
            name = null;
            if (b.buttons != null) {
                for (MenuConfig.Btn c : b.buttons) {
                    name = actionName(c.type, c.value);
                    if (name != null && !name.equals("a_stop") && !name.equals("a_add")) {
                        break;
                    }
                }
            }
        } else {
            name = actionName(b.type, b.value);
        }
        return name == null ? null : byName(name);
    }

    // ------------------------------------------------------------------ Zeichnen

    private static final Set<ResourceLocation> FILTERED = new HashSet<>();

    /** Weiche Skalierung für die 64-Pixel-Bilder (sonst wirken sie bei 16 Pixeln pixelig). */
    public static void smooth(ResourceLocation tex) {
        if (FILTERED.add(tex)) {
            try {
                Minecraft.getInstance().getTextureManager().getTexture(tex).setFilter(true, false);
            } catch (Exception ignored) {
                // Bild fehlt: Minecraft zeigt das Fehlermuster
            }
        }
    }
}
