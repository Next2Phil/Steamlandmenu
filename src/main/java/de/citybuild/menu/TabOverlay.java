package de.citybuild.menu;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Eigene TAB-Liste im Menü-Design: Spieler nach Gruppen (Team, Unterstützer, Spieler) mit Kopf, Rang,
 * Beruf, Ping und AFK. Ohne Daten vom Server (fremder Server, alter Core) bleibt die Minecraft-Liste.
 */
public final class TabOverlay {
    private TabOverlay() {
    }

    private static volatile Map<String, JsonObject> players = Map.of();
    private static volatile String event = "", restart = "";
    private static volatile int max;
    private static long shownAt;

    static void read(JsonObject o) {
        Map<String, JsonObject> m = new HashMap<>();
        if (o.has("p")) {
            for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("p").entrySet()) {
                m.put(e.getKey(), e.getValue().getAsJsonObject());
            }
        }
        players = m;
        event = o.has("event") ? o.get("event").getAsString() : "";
        restart = o.has("restart") ? o.get("restart").getAsString() : "";
        max = o.has("max") ? o.get("max").getAsInt() : 0;
    }

    static void clear() {
        players = Map.of();
        event = restart = "";
    }

    /** Daten für die Spielerkarte (Rang, Beruf). */
    static JsonObject info(String name) {
        return players.get(name);
    }

    static boolean active() {
        return Theme.settings().tabList && !players.isEmpty();
    }

    public static void onLayer(RenderGuiLayerEvent.Pre e) {
        if (!e.getName().equals(VanillaGuiLayers.TAB_LIST) || !active()) {
            return;
        }
        e.setCanceled(true);
        Minecraft mc = Minecraft.getInstance();
        if (!mc.options.keyPlayerList.isDown() || mc.getConnection() == null) {
            shownAt = 0;
            return;
        }
        if (shownAt == 0) {
            shownAt = System.currentTimeMillis();
        }
        render(e.getGuiGraphics(), mc);
    }

    private record Entry(PlayerInfo info, String name, String group, String rank, int color, String job, String jobName, boolean afk) {
    }

    private static final String[] GROUPS = {"team", "supporter", "player"};
    private static final int ROW = 12, COL_W = 190, MAX_ROWS = 18;

    private static void render(GuiGraphics g, Minecraft mc) {
        Font font = mc.font;
        Theme t = Theme.c();
        int accent = Theme.accent(0xE0A54A);
        Map<String, List<Entry>> byGroup = new HashMap<>();
        for (PlayerInfo pi : mc.getConnection().getListedOnlinePlayers()) {
            String name = pi.getProfile().getName();
            JsonObject d = players.get(name);
            String group = d != null && d.has("g") ? d.get("g").getAsString() : "player";
            String rank = d != null && d.has("r") ? d.get("r").getAsString() : "";
            int color = 0xFFFFFF55;
            if (d != null && d.has("c")) {
                try {
                    color = 0xFF000000 | Integer.parseInt(d.get("c").getAsString().replace("#", ""), 16);
                } catch (NumberFormatException ignored) {
                    // Standardfarbe
                }
            }
            byGroup.computeIfAbsent(group, k -> new ArrayList<>()).add(new Entry(pi, name, group, rank, color,
                    d != null && d.has("j") ? d.get("j").getAsString() : "",
                    d != null && d.has("jn") ? d.get("jn").getAsString() : "",
                    d != null && d.has("a") && d.get("a").getAsBoolean()));
        }
        // Zeilen aufbauen: Gruppen-Überschrift + Spieler
        List<Object> rows = new ArrayList<>();
        int total = 0;
        for (String gr : GROUPS) {
            List<Entry> l = byGroup.getOrDefault(gr, List.of());
            if (l.isEmpty()) {
                continue;
            }
            l.sort((a, b) -> a.name.compareToIgnoreCase(b.name));
            rows.add(gr + ":" + l.size());
            rows.addAll(l);
            total += l.size();
        }
        int cols = Math.max(1, Math.min(3, (rows.size() + MAX_ROWS - 1) / MAX_ROWS));
        int perCol = (rows.size() + cols - 1) / cols;
        int w = cols * COL_W + (cols - 1) * 8 + 16;
        int sw = g.guiWidth();
        String head = "§6⚙ §lSteamland §7– §fCommunity Edition", on = Lang.tr("citybuildmenu.tab.online", total, max > 0 ? max : total);
        w = Math.max(w, font.width(head) + font.width(on) + 36); // bei wenigen Spielern sonst zu schmal für die Kopfzeile
        w = Math.min(w, sw - 10);
        int colW = (w - 16 - (cols - 1) * 8) / cols;
        int headH = 30;
        List<String> foot = new ArrayList<>();
        if (!event.isEmpty()) {
            foot.add("§d★ " + event);
        }
        if (!restart.isEmpty()) {
            foot.add("§7⟳ " + Lang.tr("citybuildmenu.tab.restart", restart));
        }
        int h = headH + perCol * ROW + 8 + (foot.isEmpty() ? 0 : foot.size() * 10 + 8);
        int x = (sw - w) / 2, y = 8;
        float in = Ui.since(shownAt, 180);
        g.pose().pushPose();
        g.pose().translate(0, (1 - in) * -10, 500);
        Ui.panel(g, x, y, w, h, 22, 0, t, accent);
        Ui.draw(g, font, head, x + 8, y + 7, t.tabSelected, !t.light);
        Ui.pill(g, x + w - font.width(on) - 18, y + 4, font.width(on) + 10, 14, t.highlight);
        Ui.draw(g, font, "§a● §f" + on.substring(Math.min(2, on.length())), x + w - font.width(on) - 13, y + 7, t.btnText, false);
        int cy = y + headH;
        for (int i = 0; i < rows.size(); i++) {
            int col = i / perCol, r = i % perCol;
            int rx = x + 8 + col * (colW + 8), ry = cy + r * ROW;
            Object o = rows.get(i);
            if (o instanceof String s) {
                String[] p = s.split(":");
                String label = Lang.tr("citybuildmenu.tab.g." + p[0]) + " §8(" + p[1] + ")";
                int gc = p[0].equals("team") ? 0xFFFF5555 : p[0].equals("supporter") ? 0xFF5599FF : 0xFFFFFF55;
                g.fill(rx, ry + 9, rx + colW, ry + 10, Ui.fade(gc, 0.5f));
                Ui.draw(g, font, Theme.adapt("§l" + label), rx, ry + 1, Ui.ink(gc), false);
                continue;
            }
            Entry e = (Entry) o;
            PlayerFaceRenderer.draw(g, e.info.getSkin(), rx, ry + 1, 8);
            int nx = rx + 11;
            if (!e.rank.isEmpty()) {
                String tag = e.rank.substring(0, 1).toUpperCase();
                Ui.pill(g, nx, ry + 1, 9, 9, e.color);
                Ui.draw(g, font, tag, nx + 2, ry + 2, 0xFF000000, false);
                nx += 12;
            }
            String nm = e.name + (e.afk ? " §7[AFK]" : "");
            Ui.draw(g, font, nm, nx, ry + 2, Ui.ink(e.afk ? 0xFF999999 : e.color), false);
            nx += font.width(nm) + 4;
            if (!e.job.isEmpty() && nx < rx + colW - 40) {
                g.pose().pushPose();
                g.pose().translate(nx, ry + 1, 0);
                g.pose().scale(0.6f, 0.6f, 1f);
                g.renderItem(HudOverlay.icon(e.job), 0, 0);
                g.pose().popPose();
            }
            pingBars(g, rx + colW - 12, ry + 2, e.info.getLatency());
        }
        int fy = cy + perCol * ROW + 6;
        if (!foot.isEmpty()) {
            g.fill(x + 6, fy - 2, x + w - 6, fy - 1, Ui.fade(t.border, 0.5f));
            for (String f : foot) {
                Ui.draw(g, font, Theme.adapt(f), x + 8, fy + 3, t.text, false);
                fy += 10;
            }
        }
        g.pose().popPose();
    }

    /** 4 Balken: grün gut, gelb mittel, rot schlecht. */
    private static void pingBars(GuiGraphics g, int x, int y, int ms) {
        int bars = ms < 0 ? 0 : ms < 80 ? 4 : ms < 150 ? 3 : ms < 300 ? 2 : 1;
        int c = bars >= 4 ? 0xFF55FF55 : bars == 3 ? 0xFFB5E655 : bars == 2 ? 0xFFFFC65A : 0xFFFF5555;
        if (Theme.settings().colorBlind) {
            c = bars >= 3 ? 0xFF55AAFF : 0xFFFFAA00;
        }
        for (int i = 0; i < 4; i++) {
            int bh = 2 + i * 2;
            g.fill(x + i * 3, y + 8 - bh, x + i * 3 + 2, y + 8, i < bars ? c : 0x55FFFFFF);
        }
    }
}
