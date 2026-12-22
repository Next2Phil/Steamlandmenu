package de.citybuild.menu;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/** Moderations-Zentrale fürs Team: Tickets, Einsprüche, Verwarnungen und Admin-Protokoll in einer Ansicht. */
public class ModCenterWindow extends Window {
    private static final String[] TABS = {"tickets", "appeals", "warnings", "log"};
    private static final int ROW = 30;
    private static int tab;
    private static int scroll;
    private final JsonObject d;
    /** Meldung unter der Maus: zeigt die letzten Chat-Zeilen. */
    private JsonObject hover;

    private ModCenterWindow(Screen parent, JsonObject d) {
        super(parent, Component.literal(Lang.tr("citybuildmenu.mod.title")));
        this.d = d;
    }

    static void show(JsonObject o) {
        Minecraft.getInstance().setScreen(new ModCenterWindow(host(ModCenterWindow.class), o));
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
        return "⚑";
    }

    @Override
    protected String path() {
        return "Team";
    }

    private List<JsonObject> rows() {
        List<JsonObject> l = new ArrayList<>();
        JsonArray a = d.has(TABS[tab]) ? d.getAsJsonArray(TABS[tab]) : new JsonArray();
        for (JsonElement e : a) {
            l.add(e.getAsJsonObject());
        }
        return l;
    }

    private int visible() {
        return Math.max(1, (bodyBottom() - bodyTop() - 24) / ROW);
    }

    private static String s(JsonObject o, String k) {
        return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : "";
    }

    @Override
    protected void build() {
        int acc = accent();
        int tw = (bodyWidth() - 3 * GAP) / 4;
        for (int i = 0; i < TABS.length; i++) {
            int idx = i;
            int n = d.has(TABS[i]) ? d.getAsJsonArray(TABS[i]).size() : 0;
            addRenderableWidget(new FlatButton(bodyLeft() + i * (tw + GAP), bodyTop(), tw, 16,
                    Component.literal(Lang.tr("citybuildmenu.mod.t." + TABS[i]) + (n > 0 && i < 2 ? " §c" + n : "")), ItemStack.EMPTY,
                    FlatButton.Style.TAB, acc, () -> {
                tab = idx;
                scroll = 0;
                rebuildWidgets();
            }).selected(tab == i));
        }
        List<JsonObject> rows = rows();
        scroll = Math.max(0, Math.min(scroll, rows.size() - visible()));
        int y = bodyTop() + 24;
        int bx = left + panelW - PAD;
        for (int i = scroll; i < rows.size() && i < scroll + visible(); i++) {
            JsonObject r = rows.get(i);
            if (tab == 0) {
                long id = r.get("id").getAsLong();
                act(bx - 3 * 52 - 8, y + 6, 50, "§a✔ " + Lang.tr("citybuildmenu.mod.done"), "ticketaktion " + id + " done");
                act(bx - 2 * 52 - 4, y + 6, 50, Lang.tr("citybuildmenu.mod.take"), "ticketaktion " + id + " take");
                act(bx - 52, y + 6, 50, Lang.tr("citybuildmenu.mod.tp"), "ticketaktion " + id + " tp");
            } else if (tab == 1) {
                long id = r.get("id").getAsLong();
                act(bx - 2 * 62 - 4, y + 6, 60, "§a" + Lang.tr("citybuildmenu.mod.accept"), "einspruch entscheiden " + id + " annehmen");
                act(bx - 62, y + 6, 60, "§c" + Lang.tr("citybuildmenu.mod.reject"), "einspruch entscheiden " + id + " ablehnen");
            }
            y += ROW;
        }
        footButton(Lang.tr("citybuildmenu.mod.tickets"), new ItemStack(Items.NAME_TAG), () -> {
            Minecraft.getInstance().setScreen(null);
            command("tickets");
        });
        footButton(Lang.tr("citybuildmenu.mod.refresh"), new ItemStack(Items.COMPASS), () -> command("modzentrale"));
        footMain(Lang.tr("citybuildmenu.version.ok"), this::onClose);
    }

    private void act(int x, int y, int w, String label, String cmd) {
        addRenderableWidget(new FlatButton(x, y, w, 16, Component.literal(label), ItemStack.EMPTY, FlatButton.Style.ACTION, accent(), () -> {
            command(cmd);
            if (cmd.endsWith(" tp")) {
                Minecraft.getInstance().setScreen(null);
            } else {
                command("modzentrale");
            }
        }));
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        scroll = Math.max(0, scroll - (int) Math.signum(sy));
        rebuildWidgets();
        return true;
    }

    @Override
    protected void renderBody(GuiGraphics g, int mx, int my, float pt) {
        Theme t = Theme.c();
        List<JsonObject> rows = rows();
        int y = bodyTop() + 24, x = bodyLeft(), w = bodyWidth();
        int textW = tab <= 1 ? w - 170 : w;
        hover = null;
        if (rows.isEmpty()) {
            g.drawCenteredString(this.font, Theme.adapt("§7" + Lang.tr("citybuildmenu.mod.empty." + TABS[tab])), x + w / 2, y + 20, t.muted);
        }
        for (int i = scroll; i < rows.size() && i < scroll + visible(); i++) {
            JsonObject r = rows.get(i);
            Ui.round(g, x, y, w, ROW - 3, 2, t.btn);
            String l1, l2;
            switch (tab) {
                case 0 -> {
                    String st = s(r, "state").equals("bearbeitung") ? " §e(" + s(r, "by") + ")" : " §c(" + Lang.tr("citybuildmenu.mod.open") + ")";
                    l1 = "§d#" + s(r, "id") + " §f" + s(r, "name") + st + " §8· " + s(r, "ago") + " · " + s(r, "where");
                    l2 = "§7" + s(r, "text");
                }
                case 1 -> {
                    l1 = "§6#" + s(r, "id") + " §f" + s(r, "name") + " §8· " + s(r, "ago") + " · §7" + s(r, "reason");
                    l2 = "§7„" + s(r, "text") + "“";
                }
                case 2 -> {
                    l1 = "§f" + s(r, "name") + " §8· " + s(r, "ago") + " · " + Lang.tr("citybuildmenu.mod.by") + " " + s(r, "by");
                    l2 = "§7" + s(r, "reason");
                }
                default -> {
                    l1 = "§f" + s(r, "who") + " §8· " + s(r, "ago");
                    l2 = "§7" + s(r, "what");
                }
            }
            g.drawString(this.font, WinView.fit(this.font, Theme.adapt(l1), textW - 8), x + 5, y + 4, t.text, false);
            g.drawString(this.font, WinView.fit(this.font, Theme.adapt(l2), textW - 8), x + 5, y + 15, t.muted, false);
            if (tab == 0 && r.has("chat") && mx >= x && mx < x + textW && my >= y && my < y + ROW - 3) {
                hover = r;
            }
            y += ROW;
        }
        if (rows.size() > visible()) {
            g.drawString(this.font, "§8" + (scroll + 1) + "–" + Math.min(rows.size(), scroll + visible()) + " / " + rows.size(), x, bodyBottom() - 8, t.muted, false);
        }
    }

    @Override
    protected void renderOver(GuiGraphics g, int mx, int my, float pt) {
        super.renderOver(g, mx, my, pt);
        if (hover == null) {
            return;
        }
        List<net.minecraft.util.FormattedCharSequence> lines = new ArrayList<>();
        lines.addAll(this.font.split(Component.literal("§c" + s(hover, "about") + " §8· " + s(hover, "aboutWhere")), 280));
        lines.addAll(this.font.split(Component.literal("§f" + s(hover, "text")), 280));
        JsonArray chat = hover.getAsJsonArray("chat");
        lines.addAll(this.font.split(Component.literal("§6" + Lang.tr(chat.isEmpty() ? "citybuildmenu.mod.nochat" : "citybuildmenu.mod.chat")), 280));
        for (JsonElement e : chat) {
            lines.addAll(this.font.split(Component.literal("§7" + e.getAsString()), 280));
        }
        Ui.tooltipLines(g, this.font, lines, mx, my, accent());
    }
}
