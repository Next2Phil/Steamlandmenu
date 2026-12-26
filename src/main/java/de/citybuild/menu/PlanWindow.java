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
import java.util.Comparator;
import java.util.List;

/** Bauplan-Börse: Karten mit Bild, ein Klick zeigt den Bauplan groß mit Beschreibung und Kaufen-Knopf. */
public class PlanWindow extends Window {
    private static final int COLS = 4, GAP_X = 8, IMG_RATIO_W = 320, IMG_RATIO_H = 200;
    private static final String[] TABS = {"all", "popular", "cheap", "owned", "own"};
    private static int tab, scroll;
    /** Geöffneter Bauplan, 0 = Übersicht. */
    private static long open;

    private final JsonObject d;
    private final List<JsonObject> shown = new ArrayList<>();

    private PlanWindow(Screen parent, JsonObject d) {
        super(parent, Component.literal(Lang.tr("citybuildmenu.plans.title")));
        this.d = d;
    }

    static void show(JsonObject o) {
        if (!(Minecraft.getInstance().screen instanceof PlanWindow)) {
            open = 0;
        }
        Minecraft.getInstance().setScreen(new PlanWindow(host(PlanWindow.class), o));
    }

    private static String s(JsonObject o, String k) {
        return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : "";
    }

    private static boolean b(JsonObject o, String k) {
        return o.has(k) && o.get(k).getAsBoolean();
    }

    private static long n(JsonObject o, String k) {
        return o.has(k) ? o.get(k).getAsLong() : 0;
    }

    private JsonObject current() {
        for (JsonElement e : items()) {
            if (n(e.getAsJsonObject(), "id") == open) {
                return e.getAsJsonObject();
            }
        }
        return null;
    }

    private JsonArray items() {
        return d.has("items") ? d.getAsJsonArray("items") : new JsonArray();
    }

    @Override
    protected Size size() {
        return Size.L;
    }

    @Override
    protected int wantHeight() {
        return 330;
    }

    @Override
    protected String icon() {
        return "✎";
    }

    @Override
    protected String path() {
        return open == 0 ? "" : Lang.tr("citybuildmenu.plans.title");
    }

    @Override
    protected String headerTitle() {
        JsonObject c = open == 0 ? null : current();
        return c == null ? super.headerTitle() : s(c, "t");
    }

    @Override
    protected boolean hasBack() {
        return open != 0;
    }

    @Override
    protected void back() {
        open = 0;
        rebuildWidgets();
    }

    private static String price(JsonObject o) {
        long p = n(o, "p");
        return p <= 0 ? Lang.tr("citybuildmenu.plans.free") : LedgerWindow.money(p);
    }

    // ---- Aufbau --------------------------------------------------------------------------------

    @Override
    protected void build() {
        JsonObject c = open == 0 ? null : current();
        if (c != null) {
            detail(c);
            return;
        }
        open = 0;
        int x = bodyLeft(), w = (bodyWidth() - (TABS.length - 1) * GAP) / TABS.length;
        for (int i = 0; i < TABS.length; i++) {
            int t = i;
            addRenderableWidget(new FlatButton(x + i * (w + GAP), bodyTop(), w, 16, Component.literal(Lang.tr("citybuildmenu.plans.tab." + TABS[i])), ItemStack.EMPTY,
                    FlatButton.Style.ACTION, accent(), () -> {
                tab = t;
                scroll = 0;
                rebuildWidgets();
            }).selected(tab == i));
        }
        shown.clear();
        for (JsonElement e : items()) {
            JsonObject o = e.getAsJsonObject();
            if (tab == 3 ? b(o, "have") : tab != 4 || b(o, "own")) {
                shown.add(o);
            }
        }
        if (tab == 1) {
            shown.sort(Comparator.comparingLong((JsonObject o) -> n(o, "n")).reversed());
        } else if (tab == 2) {
            shown.sort(Comparator.comparingLong(o -> n(o, "p")));
        }
        scroll = Math.max(0, Math.min(scroll, maxScroll()));
        footButton(Lang.tr("citybuildmenu.plans.sell"), new ItemStack(Items.WRITABLE_BOOK), () -> command("bauplanboerse anbieten"))
                .tip(Lang.tr("citybuildmenu.plans.sell.tip", n(d, "fee")));
        footMain(Lang.tr("citybuildmenu.plans.close"), this::onClose);
    }

    private void detail(JsonObject c) {
        long id = n(c, "id");
        boolean mine = b(c, "own"), have = b(c, "have");
        footButton(Lang.tr("citybuildmenu.plans.material"), new ItemStack(Items.CHEST), () -> command("bauplanboerse material " + id));
        if (mine || b(d, "team")) {
            footButton(Lang.tr("citybuildmenu.plans.remove"), new ItemStack(Items.BARRIER), () -> ask(Lang.tr("citybuildmenu.plans.remove"),
                    Lang.tr(mine ? "citybuildmenu.plans.remove.own" : "citybuildmenu.plans.remove.team", s(c, "t")), "bauplanboerse entfernen " + id));
        }
        if (mine || have) {
            footMain(Lang.tr("citybuildmenu.plans.again"), () -> command("bauplanboerse kaufen " + id));
        } else if (n(c, "p") > n(d, "money")) {
            footMain(price(c), () -> {
            }).tip(Lang.tr("citybuildmenu.plans.poor", LedgerWindow.money(n(d, "money")))).active = false;
        } else {
            footMain(Lang.tr("citybuildmenu.plans.buy", price(c)), () -> {
                if (n(c, "p") <= 0) {
                    command("bauplanboerse kaufen " + id);
                } else {
                    ask(Lang.tr("citybuildmenu.plans.buy.title"), Lang.tr("citybuildmenu.plans.buy.ask", s(c, "t"), price(c), s(c, "s")), "bauplanboerse kaufen " + id);
                }
            });
        }
    }

    private void ask(String title, String text, String cmd) {
        Minecraft mc = Minecraft.getInstance();
        mc.setScreen(new ConfirmWindow(this, title, text, "", yes -> {
            mc.setScreen(this);
            if (yes) {
                command(cmd);
            }
        }));
    }

    // ---- Übersicht -----------------------------------------------------------------------------

    private int cardW() {
        return (bodyWidth() - (COLS - 1) * GAP_X) / COLS;
    }

    private int imgH() {
        return cardW() * IMG_RATIO_H / IMG_RATIO_W;
    }

    private int rowH() {
        return imgH() + 36;
    }

    private int gridTop() {
        return bodyTop() + 22;
    }

    private int visibleRows() {
        return Math.max(1, (bodyBottom() - gridTop() + 6) / rowH());
    }

    private int maxScroll() {
        return Math.max(0, (shown.size() + COLS - 1) / COLS - visibleRows());
    }

    /** Karte unter der Maus oder -1. */
    private int cardAt(double mx, double my) {
        for (int i = scroll * COLS; i < shown.size() && i < (scroll + visibleRows()) * COLS; i++) {
            int x = bodyLeft() + i % COLS * (cardW() + GAP_X), y = gridTop() + (i / COLS - scroll) * rowH();
            if (mx >= x && mx < x + cardW() && my >= y && my < y + rowH() - 6) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int i = open == 0 ? cardAt(mx, my) : -1;
        if (i >= 0 && button == 0) {
            open = n(shown.get(i), "id");
            Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1f));
            rebuildWidgets();
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (open == 0) {
            scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) Math.signum(sy)));
        }
        return true;
    }

    private void image(GuiGraphics g, JsonObject o, int x, int y, int w, int h) {
        Theme t = Theme.c();
        Ui.round(g, x - 1, y - 1, w + 2, h + 2, 2, Ui.fade(t.border, 0.6f));
        BgImage.Tex tex = s(o, "i").isEmpty() ? null : RemoteImage.get(s(o, "i"));
        if (tex != null) {
            BgImage.cover(g, tex, x, y, w, h);
        } else {
            g.fill(x, y, x + w, y + h, 0xFF16283C);
            Ui.center(g, this.font, "§b✎", x + w / 2, y + h / 2 - 4, 0xFF9CC4E8);
        }
    }

    @Override
    protected void renderBody(GuiGraphics g, int mx, int my, float pt) {
        Theme t = Theme.c();
        JsonObject c = open == 0 ? null : current();
        if (c != null) {
            renderDetail(g, c, t);
            return;
        }
        if (shown.isEmpty()) {
            Ui.center(g, this.font, Theme.adapt("§7" + Lang.tr("citybuildmenu.plans.empty." + (tab == 3 ? "owned" : tab == 4 ? "own" : "all"))), bodyLeft() + bodyWidth() / 2, gridTop() + 60, t.muted);
            return;
        }
        int cw = cardW(), ih = imgH(), hover = cardAt(mx, my);
        for (int i = scroll * COLS; i < shown.size() && i < (scroll + visibleRows()) * COLS; i++) {
            JsonObject o = shown.get(i);
            int x = bodyLeft() + i % COLS * (cw + GAP_X), y = gridTop() + (i / COLS - scroll) * rowH();
            if (i == hover) {
                Ui.round(g, x - 3, y - 3, cw + 6, rowH() - 2, 3, Ui.rgba(accent(), 0.25f));
            }
            image(g, o, x, y, cw, ih);
            Ui.draw(g, this.font, WinView.fit(this.font, Theme.adapt("§f" + s(o, "t")), cw), x, y + ih + 4, t.text, false);
            String right = Theme.adapt(b(o, "own") ? "§b" + Lang.tr("citybuildmenu.plans.mine") : b(o, "have") ? "§a✔" : "§6" + price(o));
            int rw = this.font.width(right);
            Ui.draw(g, this.font, WinView.fit(this.font, Theme.adapt("§7" + s(o, "s")), cw - rw - 4), x, y + ih + 15, t.muted, false);
            Ui.draw(g, this.font, right, x + cw - rw, y + ih + 15, t.text, false);
        }
        if (maxScroll() > 0) {
            int h = bodyBottom() - gridTop(), all = maxScroll() + visibleRows(), bar = Math.max(16, h * visibleRows() / all), by = gridTop() + (h - bar) * scroll / maxScroll();
            Ui.round(g, bodyLeft() + bodyWidth() + 4, gridTop(), 3, h, 1, Ui.fade(t.border, 0.4f));
            Ui.round(g, bodyLeft() + bodyWidth() + 4, by, 3, bar, 1, t.border | 0xFF000000);
        }
    }

    private void renderDetail(GuiGraphics g, JsonObject c, Theme t) {
        int x = bodyLeft(), y = bodyTop() + 2, h = Math.min(bodyBottom() - y - 4, bodyWidth() * 55 / 100 * IMG_RATIO_H / IMG_RATIO_W), w = h * IMG_RATIO_W / IMG_RATIO_H;
        image(g, c, x, y, w, h);
        int tx = x + w + 12, tw = bodyLeft() + bodyWidth() - tx;
        String[] lines = {"§6" + price(c), "§7" + Lang.tr("citybuildmenu.plans.by") + " §f" + s(c, "s"), "§7" + Lang.tr("citybuildmenu.plans.size") + " §f" + s(c, "z"),
                "§7" + Lang.tr("citybuildmenu.plans.blocks") + " §f" + n(c, "b"), "§7" + Lang.tr("citybuildmenu.plans.sold") + " §f" + n(c, "n")};
        for (String l : lines) {
            Ui.draw(g, this.font, WinView.fit(this.font, Theme.adapt(l), tw), tx, y, t.text, false);
            y += 13;
        }
        y += 4;
        String text = s(c, "d").isEmpty() ? "§8" + Lang.tr("citybuildmenu.plans.notext") : "§f" + s(c, "d");
        for (var l : this.font.split(Component.literal(Theme.adapt(text)), tw)) {
            if (y > bodyBottom() - 10) {
                break;
            }
            Ui.draw(g, this.font, l, tx, y, t.text, false);
            y += 11;
        }
    }
}
