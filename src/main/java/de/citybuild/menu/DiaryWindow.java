package de.citybuild.menu;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** Bautagebuch: Bilder vom Grundstück nach Datum, ein Bild groß oder zwei im Vergleich mit einem Schieber in der Mitte. */
public class DiaryWindow extends Window {
    private static final int COLS = 4, GAP_X = 8;
    private static int scroll;
    /** Geöffnetes Bild (Nummer in der Liste), -1 = Übersicht. */
    private static int open = -1;
    private static boolean compare;
    /** Vergleich: links das ältere, rechts das neuere Bild. */
    private static int a, b;
    private static float split = 0.5f;

    private final JsonObject d;
    private final List<JsonObject> shots = new ArrayList<>();
    private boolean drag;

    private DiaryWindow(Screen parent, JsonObject d) {
        super(parent, Component.literal(title(d)));
        this.d = d;
        JsonArray items = d.has("items") ? d.getAsJsonArray("items") : new JsonArray();
        for (JsonElement e : items) {
            shots.add(e.getAsJsonObject());
        }
    }

    private static String title(JsonObject d) {
        return flag(d, "own") ? Lang.tr("citybuildmenu.diary.title") : Lang.tr("citybuildmenu.diary.of", s(d, "name"));
    }

    static void show(JsonObject o) {
        DiaryWindow w = new DiaryWindow(host(DiaryWindow.class), o);
        open = -1;
        compare = false;
        long id = n(o, "open");
        for (int i = 0; i < w.shots.size(); i++) {
            if (n(w.shots.get(i), "id") == id) {
                open = i;
            }
        }
        Minecraft.getInstance().setScreen(w);
    }

    private static String s(JsonObject o, String k) {
        return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : "";
    }

    private static boolean flag(JsonObject o, String k) {
        return o.has(k) && o.get(k).getAsBoolean();
    }

    private static long n(JsonObject o, String k) {
        return o.has(k) ? o.get(k).getAsLong() : 0;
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
        return open < 0 && !compare ? "" : title(d);
    }

    @Override
    protected String headerTitle() {
        return compare ? Lang.tr("citybuildmenu.diary.compare") : open >= 0 && open < shots.size() ? s(shots.get(open), "d") : super.headerTitle();
    }

    @Override
    protected boolean hasBack() {
        return open >= 0 || compare;
    }

    @Override
    protected void back() {
        if (compare) {
            compare = false;
        } else {
            open = -1;
        }
        rebuildWidgets();
    }

    // ---- Aufbau --------------------------------------------------------------------------------

    @Override
    protected void build() {
        boolean own = flag(d, "own");
        if (compare && shots.size() >= 2) {
            a = Math.max(0, Math.min(a, shots.size() - 1));
            b = Math.max(0, Math.min(b, shots.size() - 1));
            picker(true);
            picker(false);
            footMain(Lang.tr("citybuildmenu.diary.close"), this::onClose);
            return;
        }
        compare = false;
        if (open >= 0 && open < shots.size()) {
            long id = n(shots.get(open), "id");
            if (own) {
                footButton(Lang.tr("citybuildmenu.diary.note"), new ItemStack(Items.NAME_TAG), () -> command("bautagebuch notiz " + id));
                footButton(Lang.tr("citybuildmenu.diary.again"), new ItemStack(Items.SPYGLASS), () -> command("bautagebuch gleich " + id)).tip(Lang.tr("citybuildmenu.diary.again.tip"));
            }
            if (own || flag(d, "team")) {
                footButton(Lang.tr("citybuildmenu.diary.delete"), new ItemStack(Items.BARRIER), () -> {
                    Minecraft mc = Minecraft.getInstance();
                    mc.setScreen(new ConfirmWindow(this, Lang.tr("citybuildmenu.diary.delete"), Lang.tr("citybuildmenu.diary.delete.ask"), "", yes -> {
                        mc.setScreen(this);
                        if (yes) {
                            command("bautagebuch loeschen " + id + (own ? "" : " " + s(d, "name")));
                            if (!own) {
                                onClose();
                            }
                        }
                    }));
                });
            }
            footMain(Lang.tr("citybuildmenu.diary.compare"), () -> {
                a = open == shots.size() - 1 ? 0 : open;
                b = shots.size() - 1;
                compare = true;
                rebuildWidgets();
            }).tip(Lang.tr("citybuildmenu.diary.compare.tip")).active = shots.size() > 1;
            return;
        }
        open = -1;
        scroll = Math.max(0, Math.min(scroll, maxScroll()));
        if (own) {
            footButton(Lang.tr("citybuildmenu.diary.visible." + (flag(d, "public") ? "on" : "off")), new ItemStack(flag(d, "public") ? Items.ENDER_EYE : Items.ENDER_PEARL), () -> command("bautagebuch sichtbar"))
                    .tip(Lang.tr("citybuildmenu.diary.visible.tip"));
        }
        if (shots.size() > 1) {
            footButton(Lang.tr("citybuildmenu.diary.firstlast"), new ItemStack(Items.CLOCK), () -> {
                a = 0;
                b = shots.size() - 1;
                compare = true;
                rebuildWidgets();
            });
        }
        if (own) {
            footMain(Lang.tr("citybuildmenu.diary.shoot"), () -> command("bautagebuch foto")).tip(Lang.tr("citybuildmenu.diary.shoot.tip"));
        } else {
            footMain(Lang.tr("citybuildmenu.diary.close"), this::onClose);
        }
    }

    /** Pfeile zum Wechseln des linken oder rechten Bildes. */
    private void picker(boolean old) {
        int y = bodyBottom() - 17, x = old ? bodyLeft() : bodyLeft() + bodyWidth() - 132;
        for (int step : new int[]{-1, 1}) {
            FlatButton f = addRenderableWidget(new FlatButton(step < 0 ? x : x + 116, y, 16, 16, Component.literal(step < 0 ? "‹" : "›"), ItemStack.EMPTY, FlatButton.Style.ACTION, accent(), () -> {
                if (old) {
                    a += step;
                } else {
                    b += step;
                }
                rebuildWidgets();
            }));
            int to = (old ? a : b) + step;
            f.active = to >= 0 && to < shots.size();
        }
    }

    // ---- Bedienung -----------------------------------------------------------------------------

    private int cardW() {
        return (bodyWidth() - (COLS - 1) * GAP_X) / COLS;
    }

    private int imgH() {
        return cardW() * 9 / 16;
    }

    private int rowH() {
        return imgH() + 32;
    }

    private int gridTop() {
        return bodyTop() + 16;
    }

    private int visibleRows() {
        return Math.max(1, (bodyBottom() - gridTop() + 4) / rowH());
    }

    private int maxScroll() {
        return Math.max(0, (shots.size() + COLS - 1) / COLS - visibleRows());
    }

    /** Neueste zuerst: Karte an dieser Stelle → Nummer in der Liste. */
    private int cardAt(double mx, double my) {
        for (int i = scroll * COLS; i < shots.size() && i < (scroll + visibleRows()) * COLS; i++) {
            int x = bodyLeft() + i % COLS * (cardW() + GAP_X), y = gridTop() + (i / COLS - scroll) * rowH();
            if (mx >= x && mx < x + cardW() && my >= y && my < y + rowH() - 4) {
                return shots.size() - 1 - i;
            }
        }
        return -1;
    }

    /** {x, y, w, h} des großen Bildes. */
    private int[] big() {
        int h = bodyBottom() - bodyTop() - 24, w = Math.min(bodyWidth(), h * 16 / 9);
        h = w * 9 / 16;
        return new int[]{bodyLeft() + (bodyWidth() - w) / 2, bodyTop() + 2, w, h};
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (compare) {
            int[] r = big();
            if (button == 0 && mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3]) {
                drag = true;
                split = (float) (mx - r[0]) / r[2];
                return true;
            }
        } else if (open < 0 && button == 0) {
            int i = cardAt(mx, my);
            if (i >= 0) {
                open = i;
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1f));
                rebuildWidgets();
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (drag) {
            int[] r = big();
            split = Math.max(0, Math.min(1, (float) (mx - r[0]) / r[2]));
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        drag = false;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (open < 0 && !compare) {
            scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) Math.signum(sy)));
        }
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if ((key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_RIGHT) && (open >= 0 || compare)) {
            int step = key == GLFW.GLFW_KEY_LEFT ? -1 : 1;
            if (compare) {
                split = Math.max(0, Math.min(1, split + step * 0.05f));
            } else if (open + step >= 0 && open + step < shots.size()) {
                open += step;
                rebuildWidgets();
            }
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    // ---- Zeichnen ------------------------------------------------------------------------------

    private void image(GuiGraphics g, JsonObject o, int x, int y, int w, int h) {
        BgImage.Tex tex = RemoteImage.get(s(o, "i"));
        if (tex != null) {
            BgImage.cover(g, tex, x, y, w, h);
        } else {
            g.fill(x, y, x + w, y + h, 0xFF20242C);
            Ui.center(g, this.font, RemoteImage.failed(s(o, "i")) ? "§8✘" : "§8…", x + w / 2, y + h / 2 - 4, 0xFF9AA4B4);
        }
    }

    @Override
    protected void renderBody(GuiGraphics g, int mx, int my, float pt) {
        Theme t = Theme.c();
        if (compare && shots.size() >= 2) {
            renderCompare(g, t);
            return;
        }
        if (open >= 0 && open < shots.size()) {
            JsonObject o = shots.get(open);
            int[] r = big();
            Ui.round(g, r[0] - 1, r[1] - 1, r[2] + 2, r[3] + 2, 2, Ui.fade(t.border, 0.6f));
            image(g, o, r[0], r[1], r[2], r[3]);
            String note = s(o, "n").isEmpty() ? "§8" + Lang.tr("citybuildmenu.diary.nonote") : "§f" + s(o, "n");
            Ui.center(g, this.font, WinView.fit(this.font, Theme.adapt("§7" + (open + 1) + "/" + shots.size() + "  " + note), bodyWidth()), bodyLeft() + bodyWidth() / 2, r[1] + r[3] + 7, t.text);
            return;
        }
        Ui.draw(g, this.font, WinView.fit(this.font, Theme.adapt("§7" + Lang.tr("citybuildmenu.diary.count", shots.size(), n(d, "max"))), bodyWidth()), bodyLeft(), bodyTop(), t.muted, false);
        if (shots.isEmpty()) {
            int y = gridTop() + 50;
            for (var l : this.font.split(Component.literal(Theme.adapt("§7" + Lang.tr("citybuildmenu.diary.empty"))), Math.min(260, bodyWidth()))) {
                Ui.draw(g, this.font, l, bodyLeft() + (bodyWidth() - this.font.width(l)) / 2, y, t.muted, false);
                y += 11;
            }
            return;
        }
        int cw = cardW(), ih = imgH(), hover = cardAt(mx, my);
        for (int i = scroll * COLS; i < shots.size() && i < (scroll + visibleRows()) * COLS; i++) {
            int ix = shots.size() - 1 - i;
            JsonObject o = shots.get(ix);
            int x = bodyLeft() + i % COLS * (cw + GAP_X), y = gridTop() + (i / COLS - scroll) * rowH();
            if (ix == hover) {
                Ui.round(g, x - 3, y - 3, cw + 6, rowH() - 1, 3, Ui.rgba(accent(), 0.25f));
            }
            Ui.round(g, x - 1, y - 1, cw + 2, ih + 2, 2, Ui.fade(t.border, 0.6f));
            image(g, o, x, y, cw, ih);
            Ui.draw(g, this.font, Theme.adapt("§f" + s(o, "d")), x, y + ih + 4, t.text, false);
            Ui.draw(g, this.font, WinView.fit(this.font, Theme.adapt("§7" + s(o, "n")), cw), x, y + ih + 14, t.muted, false);
        }
        if (maxScroll() > 0) {
            int h = bodyBottom() - gridTop(), all = maxScroll() + visibleRows(), bar = Math.max(16, h * visibleRows() / all), by = gridTop() + (h - bar) * scroll / maxScroll();
            Ui.round(g, bodyLeft() + bodyWidth() + 4, gridTop(), 3, h, 1, Ui.fade(t.border, 0.4f));
            Ui.round(g, bodyLeft() + bodyWidth() + 4, by, 3, bar, 1, t.border | 0xFF000000);
        }
    }

    private void renderCompare(GuiGraphics g, Theme t) {
        int[] r = big();
        int cut = r[0] + Math.round(r[2] * split);
        Ui.round(g, r[0] - 1, r[1] - 1, r[2] + 2, r[3] + 2, 2, Ui.fade(t.border, 0.6f));
        image(g, shots.get(b), r[0], r[1], r[2], r[3]);
        g.enableScissor(r[0], r[1], cut, r[1] + r[3]);
        image(g, shots.get(a), r[0], r[1], r[2], r[3]);
        g.disableScissor();
        g.fill(cut - 1, r[1], cut + 1, r[1] + r[3], 0xFFFFFFFF);
        Ui.round(g, cut - 7, r[1] + r[3] / 2 - 7, 14, 14, 6, 0xFFFFFFFF);
        g.drawString(this.font, "‹›", cut - this.font.width("‹›") / 2, r[1] + r[3] / 2 - 4, 0xFF303030, false);
        tag(g, Lang.tr("citybuildmenu.diary.before"), r[0] + 4, r[1] + 4);
        String after = Lang.tr("citybuildmenu.diary.after");
        tag(g, after, r[0] + r[2] - this.font.width(after) - 12, r[1] + 4);
        int y = bodyBottom() - 13;
        Ui.center(g, this.font, Theme.adapt("§f" + s(shots.get(a), "d")), bodyLeft() + 66, y, t.text);
        Ui.center(g, this.font, Theme.adapt("§f" + s(shots.get(b), "d")), bodyLeft() + bodyWidth() - 66, y, t.text);
        Ui.center(g, this.font, Theme.adapt("§8" + Lang.tr("citybuildmenu.diary.drag")), bodyLeft() + bodyWidth() / 2, y, t.muted);
    }

    private void tag(GuiGraphics g, String text, int x, int y) {
        Ui.round(g, x, y, this.font.width(text) + 8, 12, 3, 0xB0101018);
        g.drawString(this.font, text, x + 4, y + 2, 0xFFFFFFFF, false);
    }
}
