package de.citybuild.menu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Befehls-Palette (Strg + K): tippen, mit ↑/↓ wählen, Enter führt aus. */
public class PaletteWindow extends Window {
    private static final int ROW = 20, ROWS = 9;
    private final MenuScreen menu;
    /** Auswahl-Modus (Schnellrad): statt auszuführen wird der gewählte Knopf übergeben. */
    private final java.util.function.Consumer<MenuConfig.Btn> pick;
    private final List<Object[]> all;
    private List<Object[]> hits = new ArrayList<>();
    private EditBox box;
    private String query = "";
    private int sel;

    public PaletteWindow(MenuScreen menu) {
        this(menu, menu, null);
    }

    PaletteWindow(net.minecraft.client.gui.screens.Screen parent, MenuScreen menu, java.util.function.Consumer<MenuConfig.Btn> pick) {
        super(parent, Component.literal(Lang.tr(pick == null ? "citybuildmenu.palette.title" : "citybuildmenu.palette.pick")));
        this.menu = menu;
        this.pick = pick;
        this.all = menu.paletteEntries();
        if (pick != null) {
            all.removeIf(e -> e[4] == null);
        }
        filter();
    }

    @Override
    protected Size size() {
        return Size.M;
    }

    @Override
    protected int wantHeight() {
        return HEADER + 6 + 22 + ROWS * ROW + 10;
    }

    @Override
    protected boolean hasFooter() {
        return false;
    }

    @Override
    protected String icon() {
        return "⌕";
    }

    private void filter() {
        String q = query.toLowerCase(Locale.ROOT).trim();
        List<Object[]> starts = new ArrayList<>(), contains = new ArrayList<>();
        for (Object[] e : all) {
            String name = ((String) e[0]).toLowerCase(Locale.ROOT);
            String sub = ((String) e[1]).toLowerCase(Locale.ROOT);
            if (q.isEmpty() || name.startsWith(q)) {
                starts.add(e);
            } else if (name.contains(q) || sub.contains(q)) {
                contains.add(e);
            }
        }
        starts.addAll(contains);
        if (pick == null && !q.isEmpty()) {
            // ganze Fragen: passende Antworten zuerst, wenn es sonst wenig gibt
            List<Object[]> answers = menu.faqEntries(q, starts.isEmpty() ? 6 : 3);
            starts.addAll(starts.size() > 4 ? Math.min(4, starts.size()) : starts.isEmpty() ? 0 : starts.size(), answers);
        }
        hits = starts;
        sel = Math.max(0, Math.min(sel, hits.size() - 1));
    }

    @Override
    protected void build() {
        box = new EditBox(this.font, bodyLeft() + 1, bodyTop() + 1, bodyWidth() - 2, 16, Component.literal("palette"));
        Ui.hint(box, "§8", Lang.tr("citybuildmenu.palette.hint"));
        box.setValue(query);
        box.setResponder(v -> {
            query = v;
            sel = 0;
            filter();
        });
        addRenderableWidget(box);
        setInitialFocus(box);
    }

    private void run(int i) {
        if (i < 0 || i >= hits.size()) {
            return;
        }
        if (pick != null) {
            pick.accept((MenuConfig.Btn) hits.get(i)[4]);
            return;
        }
        Runnable r = (Runnable) hits.get(i)[3];
        Minecraft.getInstance().setScreen(menu);
        r.run();
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        switch (key) {
            case 264 -> { // ↓
                sel = Math.min(hits.size() - 1, sel + 1);
                return true;
            }
            case 265 -> { // ↑
                sel = Math.max(0, sel - 1);
                return true;
            }
            case 257, 335 -> {
                run(sel);
                return true;
            }
            default -> {
                return super.keyPressed(key, scan, mods);
            }
        }
    }

    private int first() {
        return Math.max(0, Math.min(sel - ROWS / 2, hits.size() - ROWS));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int y0 = bodyTop() + 22;
        if (mx >= bodyLeft() && mx < bodyLeft() + bodyWidth() && my >= y0 && my < y0 + ROWS * ROW) {
            run(first() + (int) ((my - y0) / ROW));
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        sel = Math.max(0, Math.min(hits.size() - 1, sel - (int) Math.signum(sy)));
        return true;
    }

    @Override
    protected void renderBody(GuiGraphics g, int mx, int my, float pt) {
        Theme t = Theme.c();
        int y = bodyTop() + 22, x = bodyLeft(), w = bodyWidth();
        if (hits.isEmpty()) {
            Ui.draw(g, this.font, Theme.adapt("§7" + Lang.tr("citybuildmenu.palette.none")), x + 4, y + 6, t.muted, false);
            return;
        }
        int f = first();
        for (int i = f; i < hits.size() && i < f + ROWS; i++) {
            Object[] e = hits.get(i);
            boolean hov = mx >= x && mx < x + w && my >= y && my < y + ROW;
            if (i == sel || hov) {
                Ui.round(g, x, y, w, ROW - 2, 2, i == sel ? t.highlight : t.btnHover);
            }
            if (e[2] instanceof ItemStack st && !st.isEmpty()) {
                g.renderItem(st, x + 2, y + 1);
            }
            boolean answer = e[4] == null && e.length > 5;
            String name = WinView.fit(this.font, (String) e[0], answer ? w - 30 : w / 2);
            Ui.draw(g, this.font, Theme.adapt("§f" + name), x + 22, y + 5, t.btnText, false);
            if (answer) {
                y += ROW;
                continue;
            }
            String sub = WinView.fit(this.font, (String) e[1], w - 30 - this.font.width(name) - 10);
            Ui.draw(g, this.font, Theme.adapt("§8" + sub), x + w - 4 - this.font.width(sub), y + 5, t.muted, false);
            y += ROW;
        }
        if (hits.size() > ROWS) {
            Ui.draw(g, this.font, "§8" + (sel + 1) + "/" + hits.size(), left + panelW - PAD - 30, top + 8, t.muted, false);
        }
    }
}
