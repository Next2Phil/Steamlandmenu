package de.citybuild.menu;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.math.Axis;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Steamland-HUD: ersetzt die Seitenleiste durch ein animiertes Panel im Menü-Design
 * (Messing-Rahmen, drehende Zahnräder, echte Item-Symbole, gleitende Balken, Wert-Änderungen
 * blitzen auf, Geld-Änderungen schweben als +/− hoch). Daten kommen vom Steamland-Server.
 */
public final class HudOverlay {
    private HudOverlay() {
    }

    private record Row(String key, String type, String icon, String label, String value, double progress, int color, Long number, String group,
                       double x, double z, boolean manual) {
        /** Wegweiser-Zeile, deren Ziel in dieser Welt liegt. */
        boolean hasTarget() {
            return type.equals("nav") && !Double.isNaN(x) && !Double.isNaN(z);
        }
    }

    /** Animationszustand pro Zeile (über Updates hinweg, per Schlüssel). */
    private static final boolean MINIMAP = net.neoforged.fml.ModList.get().isLoaded("ftbchunks");
    private static final class Anim {
        double shown;         // Balken: angezeigter Fortschritt
        double appear;        // 0..1 Einblenden der Zeile
        long flashAt;         // Zeitpunkt der letzten Wertänderung
        int flashColor;
        long popAt;           // Symbol "hüpft"
        long shineAt;         // Glanz über den Balken
    }

    private record Floater(String key, String text, int color, long start) {
    }

    private static volatile List<Row> rows = List.of();
    private static volatile String foot = "";
    private static volatile boolean off = true;
    private static final Map<String, ItemStack> ICONS = new HashMap<>();
    private static final Map<String, Anim> ANIM = new HashMap<>();
    private static final List<Floater> FLOATERS = new ArrayList<>();

    private static double panelShown;   // 0..1 Hereingleiten des Panels
    private static double panelHeight = -1;
    private static long lastFrame;
    private static long shownSince;

    private static final int PAD = 5;
    private static final int ICON = 12;
    private static final int MIN_W = 112;
    private static final int MAX_W = 176;

    // Daten
    public static void receive(String json) {
        try {
            JsonObject o = JsonParser.parseString(json).getAsJsonObject();
            if (o.has("off") && o.get("off").getAsBoolean()) {
                off = true;
                return;
            }
            List<Row> list = new ArrayList<>();
            Map<String, Integer> seen = new HashMap<>();
            String lastKey = "top";
            for (JsonElement e : o.getAsJsonArray("rows")) {
                JsonObject r = e.getAsJsonObject();
                String type = str(r, "t");
                String icon = str(r, "i");
                String base = (type.equals("row") || type.equals("alert") || type.equals("nav")) ? type + "|" + icon : type + "|" + lastKey;
                int n = seen.merge(base, 1, Integer::sum);
                String key = base + "|" + n;
                if (type.equals("row") || type.equals("alert")) {
                    lastKey = key;
                }
                list.add(new Row(key, type, icon, str(r, "l"), str(r, "v"),
                        r.has("p") ? r.get("p").getAsDouble() : 0, color(str(r, "c")),
                        r.has("n") ? r.get("n").getAsLong() : null, str(r, "g"),
                        r.has("x") ? r.get("x").getAsDouble() : Double.NaN, r.has("z") ? r.get("z").getAsDouble() : Double.NaN,
                        r.has("man") && r.get("man").getAsBoolean()));
            }
            diff(rows, list);
            rows = list;
            foot = str(o, "foot");
            if (off) {
                shownSince = System.currentTimeMillis();
            }
            off = false;
        } catch (Exception ex) {
            CityBuildMenu.LOGGER.debug("HUD-Daten unlesbar", ex);
        }
    }

    /** Vergleicht alte und neue Zeilen: Änderungen blitzen auf, Geld schwebt als +/− hoch. */
    private static void diff(List<Row> old, List<Row> now) {
        long t = System.currentTimeMillis();
        Map<String, Row> before = new HashMap<>();
        for (Row r : old) {
            before.put(r.key, r);
        }
        synchronized (ANIM) {
            for (Row r : now) {
                Anim a = ANIM.computeIfAbsent(r.key, k -> {
                    Anim n = new Anim();
                    n.appear = old.isEmpty() ? 1 : 0;
                    n.shown = 0;
                    return n;
                });
                Row b = before.get(r.key);
                if (b == null) {
                    continue;
                }
                if (r.type.equals("bar") && r.progress > b.progress + 0.001) {
                    a.shineAt = t;
                }
                if (!r.value.equals(b.value) && (r.type.equals("row") || r.type.equals("alert"))) {
                    a.flashAt = t;
                    a.popAt = t;
                    a.flashColor = 0xF0C060;
                    if (r.number != null && b.number != null && !r.number.equals(b.number)) {
                        long d = r.number - b.number;
                        a.flashColor = d > 0 ? 0x6FE06F : 0xE06060;
                        if (r.icon.startsWith("numismatics")) {
                            synchronized (FLOATERS) {
                                FLOATERS.add(new Floater(r.key, money(d), a.flashColor, t));
                            }
                            if (d > 0) {
                                Sounds.play("money");
                            }
                        } else if (d > 0) {
                            a.flashColor = 0xFFD27A; // Level-Aufstieg: gold
                            synchronized (FLOATERS) {
                                FLOATERS.add(new Floater(r.key, "▲ " + r.number, 0xFFD27A, t));
                            }
                            Sounds.play("level");
                        }
                    }
                }
            }
            // Zeilen, die es nicht mehr gibt, vergessen
            ANIM.keySet().removeIf(k -> now.stream().noneMatch(r -> r.key.equals(k)));
        }
    }

    /** Ausgeblendete Bereiche entfernen und doppelte/überflüssige Trennlinien aufräumen. */
    private static List<Row> visibleRows(List<Row> all, List<String> hidden) {
        List<Row> out = new ArrayList<>();
        for (Row r : all) {
            if (!r.group.isEmpty() && hidden.contains(r.group)) {
                continue;
            }
            if (Theme.settings().hudCompact && (r.type.equals("sub") || r.type.equals("bar"))) {
                continue;
            }
            if (r.type.equals("sep") && (out.isEmpty() || out.get(out.size() - 1).type.equals("sep"))) {
                continue;
            }
            out.add(r);
        }
        while (!out.isEmpty() && out.get(out.size() - 1).type.equals("sep")) {
            out.remove(out.size() - 1);
        }
        return out;
    }

    /** Für das Einstellungsfenster: liegen schon Daten vom Server vor? */
    public static boolean hasData() {
        return !off && !rows.isEmpty();
    }

    private static String money(long d) {
        String sign = d > 0 ? "+" : "−";
        long v = Math.abs(d);
        return v >= 64 ? sign + String.format(java.util.Locale.GERMANY, "%,d", v / 64) + " Cogs" : sign + v + " Sp";
    }

    public static void clear() {
        rows = List.of();
        off = true;
        panelShown = 0;
        panelHeight = -1;
        synchronized (ANIM) {
            ANIM.clear();
        }
        synchronized (FLOATERS) {
            FLOATERS.clear();
        }
    }

    private static String str(JsonObject o, String k) {
        return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : "";
    }

    private static int color(String hex) {
        if (hex == null || hex.isBlank()) {
            return 0xE0A54A;
        }
        try {
            return Theme.safe(0xFF000000 | Integer.parseInt(hex.replace("#", ""), 16)) & 0xFFFFFF;
        } catch (NumberFormatException e) {
            return 0xE0A54A;
        }
    }

    static ItemStack icon(String id) {
        return ICONS.computeIfAbsent(id, k -> {
            ResourceLocation rl = ResourceLocation.tryParse(k);
            if (rl == null || !BuiltInRegistries.ITEM.containsKey(rl)) {
                return new ItemStack(Items.PAPER);
            }
            return new ItemStack(BuiltInRegistries.ITEM.get(rl));
        });
    }

    private static int rowHeight(Row r) {
        return switch (r.type) {
            case "row", "alert", "nav" -> 14;
            case "sub" -> 10;
            case "bar" -> r.value.isEmpty() ? 6 : 10;
            case "sep" -> 5;
            case "chips" -> 12;
            default -> 0;
        };
    }

    private static int alpha(int argb, int a) {
        return (Math.max(0, Math.min(255, a)) << 24) | (argb & 0xFFFFFF);
    }

    private static double ease(double x) {
        x = Math.max(0, Math.min(1, x));
        return 1 - Math.pow(1 - x, 3);
    }

    private static double approach(double cur, double target, double dt, double speed) {
        return cur + (target - cur) * (1 - Math.exp(-dt * speed));
    }

    // Zeichnen
    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        long now = System.currentTimeMillis();
        double dt = lastFrame == 0 ? 0 : Math.min(0.1, (now - lastFrame) / 1000.0);
        lastFrame = now;

        Theme.Settings st = Theme.settings();
        boolean anim = st.hudAnim;
        List<Row> rs = visibleRows(rows, st.hudHidden);
        String foot = st.hudHidden.contains("foot") ? "" : HudOverlay.foot;
        boolean visible = !off && !rs.isEmpty() && mc.player != null && !mc.options.hideGui && Theme.settings().hud
                && !mc.getDebugOverlay().showDebugScreen();
        panelShown = anim ? approach(panelShown, visible ? 1 : 0, dt, visible ? 7 : 12) : (visible ? 1 : 0);
        if (mc.player != null && !mc.options.hideGui && !mc.getDebugOverlay().showDebugScreen()
                && (!visible || rs.stream().noneMatch(r -> r.type.equals("nav")))) {
            navPill(g, mc, delta.getGameTimeDeltaPartialTick(true));
        }
        if (panelShown < 0.01 || rs.isEmpty() || mc.player == null) {
            return;
        }
        Font font = mc.font;
        Theme t = Theme.c();
        String title = "STEAMLAND";

        // Breite aus dem Inhalt
        int w = font.width(title) + 2 * PAD + 34;
        for (Row r : rs) {
            int need = switch (r.type) {
                case "row", "alert" -> ICON + 4 + font.width(r.label) + 10 + font.width(r.value);
                case "nav" -> ICON + 4 + font.width(r.label) + 10 + font.width(navValue(mc, r));
                case "sub" -> ICON + 4 + font.width(r.label);
                case "chips" -> font.width(r.label);
                case "bar" -> r.value.isEmpty() ? 0 : 60 + font.width(r.value);
                default -> 0;
            };
            w = Math.max(w, need + 2 * PAD);
        }
        if (!foot.isEmpty()) {
            w = Math.max(w, font.width(foot) + 2 * PAD);
        }
        w = Math.max(MIN_W, Math.min(MAX_W, w));
        int inner = w - 2 * PAD;
        int targetH = 18;
        for (Row r : rs) {
            targetH += rowHeight(r);
        }
        if (!foot.isEmpty()) {
            targetH += 11;
        }
        targetH += PAD - 2;
        panelHeight = panelHeight < 0 || !anim ? targetH : approach(panelHeight, targetH, dt, 10);
        int h = (int) Math.round(panelHeight);

        float scale = Theme.settings().hudScale;
        if (scale < 0.5f || scale > 1.5f) {
            scale = 1f;
        }
        boolean left = Theme.settings().hudLeft;
        int sw = g.guiWidth(), sh = g.guiHeight();
        double slide = (1 - ease(panelShown)) * (w * scale + 8);
        int sx = (int) Math.round(left ? 3 - slide : sw - w * scale - 3 + slide);
        int sy = switch (st.hudVertical) {
            case 0 -> 24;
            case 2 -> Math.round(sh - h * scale - 4);
            default -> Math.round((sh - h * scale) / 2f);
        };
        if (st.hudVertical == 1 && !left && MINIMAP) {
            // Die Karte von FTB Chunks liegt oben rechts und ist rund 210 Bildpunkte hoch: Eine lange Leiste rutscht darunter
            int below = (int) Math.ceil(212 / Minecraft.getInstance().getWindow().getGuiScale());
            sy = Math.max(sy, Math.min(below, Math.round(sh - h * scale - 4)));
        }
        double op = Math.max(0.2, Math.min(1, st.hudOpacity / 100.0));

        g.pose().pushPose();
        g.pose().translate(sx, sy, 0);
        g.pose().scale(scale, scale, 1f);

        // Rahmen & Hintergrund
        int brass = t.btnLine | 0xFF000000;
        g.fill(0, 0, w, h, alpha(t.panel, (int) (0xC8 * op)));
        g.fill(0, 0, w, 15, alpha(t.header, (int) (0xE6 * op)));
        // Messing-Rahmen mit wanderndem Lichtpunkt
        g.fill(0, 0, w, 1, brass);
        g.fill(0, h - 1, w, h, brass);
        g.fill(0, 0, 1, h, brass);
        g.fill(w - 1, 0, w, h, brass);
        int perim = 2 * (w + h);
        if (anim) {
        int glint = (int) ((now / 12) % perim);
        for (int k = -6; k <= 6; k++) {
            int pos = Math.floorMod(glint + k, perim);
            int a = (int) (200 * (1 - Math.abs(k) / 7.0));
            int col = alpha(t.tabSelected, a);
            if (pos < w) {
                g.fill(pos, 0, pos + 1, 1, col);
            } else if (pos < w + h) {
                g.fill(w - 1, pos - w, w, pos - w + 1, col);
            } else if (pos < 2 * w + h) {
                int px = w - 1 - (pos - w - h);
                g.fill(px, h - 1, px + 1, h, col);
            } else {
                int py = h - 1 - (pos - 2 * w - h);
                g.fill(0, py, 1, py + 1, col);
            }
        }
        }
        g.fill(1, 15, w - 1, 16, alpha(t.border, 0xAA));
        int rivet = t.tabSelected | 0xFF000000;
        g.fill(2, 2, 4, 4, rivet);
        g.fill(w - 4, 2, w - 2, 4, rivet);
        g.fill(2, h - 4, 4, h - 2, rivet);
        g.fill(w - 4, h - 4, w - 2, h - 2, rivet);

        // Titel: Glanz über den Buchstaben, Zahnräder drehen sich
        int base = t.tabSelected & 0xFFFFFF;
        int tw = font.width(title);
        int tx = (w - tw) / 2;
        double shine = anim ? (now % 4000) / 4000.0 * (title.length() + 12) - 6 : -99;
        for (int i = 0; i < title.length(); i++) {
            String ch = String.valueOf(title.charAt(i));
            double dist = Math.abs(i - shine);
            int col = dist < 1 ? 0xFFFFFF : dist < 2 ? mix(base, 0xFFFFFF, 0.5) : base;
            Ui.draw(g, font, ch, tx, 4, 0xFF000000 | col, !t.light);
            tx += font.width(ch);
        }
        float angle = anim ? (now % 3600) / 10f : 0;
        gear(g, font, (w - tw) / 2 - 9, 7.5f, angle, base);
        gear(g, font, (w + tw) / 2 + 9, 7.5f, -angle, base);

        // Inhalt (beim Wachsen/Schrumpfen abgeschnitten)
        int clipTop = Math.round(sy + 16 * scale);
        int clipBottom = Math.round(sy + (h - 2) * scale);
        int clipLeft = Math.max(0, sx);
        g.enableScissor(clipLeft, clipTop, Math.max(clipLeft + 1, Math.round(sx + w * scale)), Math.max(clipTop + 1, clipBottom));
        List<int[]> floatRows = new ArrayList<>();
        int y = 18;
        int rowIndex = 0;
        for (Row r : rs) {
            int rh = rowHeight(r);
            Anim a;
            synchronized (ANIM) {
                a = ANIM.computeIfAbsent(r.key, k -> new Anim());
            }
            a.appear = anim ? approach(a.appear, 1, dt, 6) : 1;
            double delay = anim ? Math.min(1, (now - shownSince) / 900.0 - rowIndex * 0.06) : 1;
            double ap = ease(Math.min(a.appear, Math.max(0, delay * 1.6)));
            int ox = (int) Math.round((1 - ap) * 24 * (left ? -1 : 1));
            g.pose().pushPose();
            g.pose().translate(ox, 0, 0);

            // Aufblitzen bei Wertänderung
            long since = now - a.flashAt;
            if (anim && a.flashAt > 0 && since < 1200) {
                double f = 1 - since / 1200.0;
                g.fill(2, y, w - 2, y + rh - 1, alpha(a.flashColor, (int) (f * f * 120)));
            }
            switch (r.type) {
                case "alert" -> {
                    float pulse = (float) (0.55 + 0.25 * Math.sin(now / 250.0));
                    g.fill(2, y, w - 2, y + rh - 1, alpha(r.color, (int) (pulse * 200)));
                    drawRow(g, font, r, a, y, inner, now);
                }
                case "row" -> drawRow(g, font, r, a, y, inner, now);
                case "nav" -> drawNav(g, mc, font, r, a, y, inner, now, delta.getGameTimeDeltaPartialTick(true));
                case "sub" -> Ui.draw(g, font, Theme.adapt(cut(font, r.label, inner - ICON - 4)), PAD + ICON + 4, y + 1, t.muted, false);
                case "bar" -> drawBar(g, font, r, a, y, inner, now, anim ? dt : 10, t, anim);
                case "sep" -> {
                    for (int sx2 = PAD; sx2 < w - PAD; sx2 += 3) {
                        g.fill(sx2, y + 2, sx2 + 1, y + 3, alpha(t.border, 0xCC));
                    }
                }
                case "chips" -> {
                    String s = cut(font, r.label, inner);
                    Ui.draw(g, font, Theme.adapt(s), (w - font.width(s)) / 2, y + 2, t.text, false);
                }
                default -> {
                }
            }
            g.pose().popPose();
            if (r.type.equals("row")) {
                floatRows.add(new int[]{rs.indexOf(r), y});
            }
            y += rh;
            rowIndex++;
        }
        if (!foot.isEmpty()) {
            Ui.draw(g, font, Theme.adapt(foot), (w - font.width(foot)) / 2, y + 1, t.muted, false);
        }
        g.disableScissor();
        for (int[] fr : anim ? floatRows : List.<int[]>of()) {
            drawFloaters(g, font, rs.get(fr[0]), fr[1], w, now);
        }
        g.pose().popPose();
    }

    private static void gear(GuiGraphics g, Font font, int cx, float cy, float angle, int color) {
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(angle));
        String s = "⚙";
        Ui.draw(g, font, s, -font.width(s) / 2f, -4f, 0xFF000000 | color, false);
        g.pose().popPose();
    }

    private static void drawRow(GuiGraphics g, Font font, Row r, Anim a, int y, int inner, long now) {
        Theme t = Theme.c();
        float pop = 0;
        long since = now - a.popAt;
        if (Theme.settings().hudAnim && a.popAt > 0 && since < 400) {
            pop = (float) Math.sin(since / 400.0 * Math.PI) * 0.25f;
        }
        g.pose().pushPose();
        g.pose().translate(PAD + 6, y + 7, 0);
        g.pose().scale(0.75f * (1 + pop), 0.75f * (1 + pop), 1f);
        g.renderItem(icon(r.icon), -8, -8);
        g.pose().popPose();
        int vw = font.width(r.value);
        String label = cut(font, r.label, inner - ICON - 4 - vw - 6);
        Ui.draw(g, font, Theme.adapt(label), PAD + ICON + 4, y + 3, t.text, !t.light);
        Ui.draw(g, font, Theme.adapt(r.value), PAD + inner - vw, y + 3, t.text, !t.light);
    }

    // ---- Wegweiser ------------------------------------------------------------------------------

    /** Rechts in der Zeile: Entfernung, oder der Hinweis vom Server (andere Welt, passender Befehl). */
    private static String navValue(Minecraft mc, Row r) {
        if (!r.hasTarget() || mc.player == null) {
            return r.value;
        }
        int d = (int) Math.round(Math.hypot(r.x - mc.player.getX(), r.z - mc.player.getZ()));
        return d < 8 ? "§a✔" : "§f" + (d >= 10_000 ? d / 1000 + " km" : d + " m");
    }

    /** Pfeil um den Mittelpunkt: zeigt nach oben, wenn das Ziel genau vor einem liegt. */
    private static void navArrow(GuiGraphics g, Minecraft mc, Row r, float cx, float cy, float size, float partial, int color) {
        double dx = r.x - mc.player.getX(), dz = r.z - mc.player.getZ();
        float target = (float) Math.toDegrees(Math.atan2(-dx, dz));
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(target - mc.player.getViewYRot(partial)));
        g.pose().scale(size, size, 1f);
        // Spitze aus Zeilen, unten eingekerbt; ein dunkler Rand macht ihn auf jedem Design lesbar
        for (int pass = 0; pass < 2; pass++) {
            int c = pass == 0 ? 0xC0000000 : 0xFF000000 | color, o = pass == 0 ? 1 : 0;
            for (int i = 0; i < 10; i++) {
                int half = i / 2 + 1, gap = i > 6 ? i - 6 : 0;
                int y = -6 + i;
                if (gap == 0) {
                    g.fill(-half - o, y - o, half + o, y + 1 + o, c);
                } else {
                    g.fill(-half - o, y - o, -gap + o, y + 1 + o, c);
                    g.fill(gap - o, y - o, half + o, y + 1 + o, c);
                }
            }
        }
        g.pose().popPose();
    }

    private static void drawNav(GuiGraphics g, Minecraft mc, Font font, Row r, Anim a, int y, int inner, long now, float partial) {
        if (!r.hasTarget()) {
            drawRow(g, font, r, a, y, inner, now);
            return;
        }
        Theme t = Theme.c();
        String value = navValue(mc, r);
        navArrow(g, mc, r, PAD + 6, y + 7, 0.75f, partial, 0x5FC8FF);
        int vw = font.width(value);
        Ui.draw(g, font, Theme.adapt(cut(font, r.label, inner - ICON - 4 - vw - 6)), PAD + ICON + 4, y + 3, t.text, !t.light);
        Ui.draw(g, font, Theme.adapt(value), PAD + inner - vw, y + 3, t.text, !t.light);
    }

    /** Leiste aus oder Bereich ausgeblendet: Ein selbst gewähltes Ziel erscheint klein über der Hotbar. */
    private static void navPill(GuiGraphics g, Minecraft mc, float partial) {
        if (off) {
            return;
        }
        for (Row r : rows) {
            if (r.type.equals("nav") && r.manual) {
                Font font = mc.font;
                String text = r.label + "  " + navValue(mc, r);
                int w = font.width(text) + 24, x = (g.guiWidth() - w) / 2, y = g.guiHeight() - 84;
                Ui.round(g, x, y, w, 14, 4, 0xB0101018);
                if (r.hasTarget()) {
                    navArrow(g, mc, r, x + 10, y + 7, 0.75f, partial, 0x5FC8FF);
                } else {
                    g.pose().pushPose();
                    g.pose().translate(x + 4, y + 1, 0);
                    g.pose().scale(0.75f, 0.75f, 1f);
                    g.renderItem(icon(r.icon), 0, 0);
                    g.pose().popPose();
                }
                Ui.outside(g, font, text, x + 19, y + 3);
                return;
            }
        }
    }

    private static void drawBar(GuiGraphics g, Font font, Row r, Anim a, int y, int inner, long now, double dt, Theme t, boolean anim) {
        a.shown = approach(a.shown, r.progress, dt, 3.5);
        int textW = r.value.isEmpty() ? 0 : font.width(r.value) + 4;
        int bx = PAD + ICON + 4, bw = inner - ICON - 4 - textW;
        int by = y + (r.value.isEmpty() ? 1 : 3);
        g.fill(bx, by, bx + bw, by + 4, t.light ? 0x30000000 : 0x60000000);
        int fw = (int) Math.round(bw * Math.max(0, Math.min(1, a.shown)));
        if (fw > 0) {
            g.fill(bx, by, bx + fw, by + 4, 0xFF000000 | r.color);
            g.fill(bx, by, bx + fw, by + 1, 0xFF000000 | mix(r.color, 0xFFFFFF, 0.45));
            // Glanz läuft über den gefüllten Teil (alle 3 s, sofort bei Fortschritt)
            long cycle = anim ? 3000 : Long.MAX_VALUE;
            long phase = a.shineAt > 0 && now - a.shineAt < 900 ? now - a.shineAt : (now + r.key.hashCode()) % cycle;
            if (anim && phase < 900) {
                int sxp = bx + (int) ((fw + 12) * (phase / 900.0)) - 6;
                for (int k = 0; k < 6; k++) {
                    int px = sxp + k;
                    if (px >= bx && px < bx + fw) {
                        int al = (int) (150 * (1 - Math.abs(k - 2.5) / 3.0));
                        g.fill(px, by, px + 1, by + 4, alpha(0xFFFFFF, al));
                    }
                }
            }
            // Voll: kleines Funkeln am Ende
            if (anim && a.shown > 0.995) {
                int sp = (int) (now / 120 % 6);
                g.fill(bx + fw - 1, by - 1 + (sp % 2), bx + fw, by + (sp % 2), alpha(0xFFFFFF, 220));
            }
        }
        if (!r.value.isEmpty()) {
            Ui.draw(g, font, Theme.adapt(r.value), PAD + inner - font.width(r.value), y + 1, t.text, false);
        }
    }

    private static void drawFloaters(GuiGraphics g, Font font, Row r, int y, int w, long now) {
        synchronized (FLOATERS) {
            Iterator<Floater> it = FLOATERS.iterator();
            while (it.hasNext()) {
                Floater f = it.next();
                long age = now - f.start;
                if (age > 1800) {
                    it.remove();
                    continue;
                }
                if (!f.key.equals(r.key)) {
                    continue;
                }
                double p = age / 1800.0;
                int a = (int) (255 * (p < 0.7 ? 1 : 1 - (p - 0.7) / 0.3));
                int fy = y + 3 - (int) Math.round(ease(p) * 12);
                int fx = w - PAD - font.width(f.text) - 2;
                if (a > 8) {
                    g.pose().pushPose();
                    g.pose().translate(0, 0, 200);
                    Ui.draw(g, font, f.text, fx, fy, alpha(f.color, a), true);
                    g.pose().popPose();
                }
            }
        }
    }

    private static String cut(Font font, String s, int max) {
        if (font.width(s) <= max) {
            return s;
        }
        return font.plainSubstrByWidth(s, Math.max(0, max - font.width("…"))) + "…";
    }

    private static int mix(int a, int b, double f) {
        int r = (int) (((a >> 16) & 255) * (1 - f) + ((b >> 16) & 255) * f);
        int gg = (int) (((a >> 8) & 255) * (1 - f) + ((b >> 8) & 255) * f);
        int bb = (int) ((a & 255) * (1 - f) + (b & 255) * f);
        return (r << 16) | (gg << 8) | bb;
    }
}
