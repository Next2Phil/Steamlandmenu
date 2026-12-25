package de.citybuild.menu;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Chronik: die Geschichte aus dem Questbuch zum Nachlesen. Links die Kapitel, rechts die Texte der geschafften Quests. */
public class ChronicleWindow extends Window {
    private static final int ROW = 20, LINE = 11;

    private record Line(FormattedCharSequence text, ItemStack icon, int y) {
    }

    private static int listScroll;
    private final JsonObject d;
    private final List<Line> lines = new ArrayList<>();
    private int scroll, textH;

    private ChronicleWindow(Screen parent, JsonObject d) {
        super(parent, Component.literal(Lang.tr("citybuildmenu.chronicle.title")));
        this.d = d;
    }

    static void show(JsonObject o) {
        Minecraft.getInstance().setScreen(new ChronicleWindow(host(ChronicleWindow.class), o));
    }

    private static String s(JsonObject o, String k) {
        return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : "";
    }

    private JsonArray chapters() {
        return d.has("chapters") ? d.getAsJsonArray("chapters") : new JsonArray();
    }

    @Override
    protected Size size() {
        return Size.L;
    }

    @Override
    protected int wantHeight() {
        return 340;
    }

    @Override
    protected String icon() {
        return "✎";
    }

    @Override
    protected String path() {
        return Lang.tr("citybuildmenu.questbook");
    }

    @Override
    protected int sidebarWidth() {
        return 168;
    }

    private int rows() {
        return Math.max(1, (top + panelH - 8 - (top + HEADER + 6)) / ROW);
    }

    @Override
    protected void build() {
        JsonArray ch = chapters();
        listScroll = Math.max(0, Math.min(listScroll, ch.size() - rows()));
        String open = s(d, "open");
        int y = top + HEADER + 6;
        for (int i = listScroll; i < ch.size() && i < listScroll + rows(); i++) {
            JsonObject c = ch.get(i).getAsJsonObject();
            int done = c.get("done").getAsInt(), total = c.get("total").getAsInt();
            String label = (done == 0 ? "§8" : "") + s(c, "title");
            FlatButton b = addRenderableWidget(new FlatButton(left + 4, y, sidebarWidth() - 8, ROW - 2, Component.literal(label),
                    HudOverlay.icon(s(c, "icon")), FlatButton.Style.TAB, accent(), () -> command("chronik " + s(c, "key"))).selected(open.equals(s(c, "key"))));
            b.tip(s(c, "title") + "\n§7" + (done == total ? "§a✔ " : "") + Lang.tr("citybuildmenu.chronicle.count", done, total));
            y += ROW;
        }
        layoutText();
        footMain(Lang.tr("citybuildmenu.version.ok"), this::onClose);
    }

    private void layoutText() {
        lines.clear();
        int w = bodyWidth() - 10, y = 0;
        JsonArray pages = d.has("pages") ? d.getAsJsonArray("pages") : new JsonArray();
        for (JsonElement e : pages) {
            JsonObject p = e.getAsJsonObject();
            lines.add(new Line(Component.literal(Theme.adapt("§6§l" + s(p, "title"))).getVisualOrderText(), HudOverlay.icon(s(p, "icon")), y + 4));
            y += 20;
            for (JsonElement t : p.getAsJsonArray("text")) {
                String txt = MenuScreen.color(t.getAsString());
                if (txt.isBlank()) {
                    y += 5;
                    continue;
                }
                for (FormattedCharSequence l : this.font.split(Component.literal(txt), w)) {
                    lines.add(new Line(l, ItemStack.EMPTY, y));
                    y += LINE;
                }
                y += 3;
            }
            y += 9;
        }
        textH = y;
        scroll = Math.max(0, Math.min(scroll, maxScroll()));
    }

    private int viewH() {
        return bodyBottom() - bodyTop();
    }

    private int maxScroll() {
        return Math.max(0, textH - viewH());
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (mx < left + sidebarWidth()) {
            listScroll = Math.max(0, Math.min(chapters().size() - rows(), listScroll - (int) Math.signum(sy)));
            rebuildWidgets();
        } else {
            scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) Math.round(sy * 24)));
        }
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        int step = key == 264 ? 24 : key == 265 ? -24 : key == 267 ? viewH() - 20 : key == 266 ? 20 - viewH() : 0; // Pfeile und Bild auf/ab
        if (step != 0) {
            scroll = Math.max(0, Math.min(maxScroll(), scroll + step));
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    protected void renderBody(GuiGraphics g, int mx, int my, float pt) {
        Theme t = Theme.c();
        int x = bodyLeft(), y0 = bodyTop(), w = bodyWidth();
        if (lines.isEmpty()) {
            int y = y0 + 30;
            for (var l : this.font.split(Component.literal(Theme.adapt("§7" + Lang.tr("citybuildmenu.chronicle.empty"))), w - 40)) {
                Ui.draw(g, this.font, l, x + 20, y, t.muted, false);
                y += LINE;
            }
            return;
        }
        g.enableScissor(x, y0, x + w, bodyBottom());
        for (Line l : lines) {
            int y = y0 + l.y - scroll;
            if (y < y0 - 20 || y > bodyBottom()) {
                continue;
            }
            int tx = x;
            if (!l.icon.isEmpty()) {
                g.renderItem(l.icon, x, y - 5);
                tx += 20;
            }
            Ui.draw(g, this.font, l.text, tx, y, t.text, false);
        }
        g.disableScissor();
        if (maxScroll() > 0) {
            int h = viewH(), bar = Math.max(16, h * h / textH), by = y0 + (h - bar) * scroll / maxScroll();
            Ui.round(g, x + w - 3, y0, 3, h, 1, Ui.fade(t.border, 0.4f));
            Ui.round(g, x + w - 3, by, 3, bar, 1, t.border | 0xFF000000);
        }
    }
}
