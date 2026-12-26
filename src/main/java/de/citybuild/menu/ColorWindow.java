package de.citybuild.menu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Farbberater: zu einem Block passende Blöcke. Klick macht einen Block zum neuen Ausgangsblock, Rechtsklick setzt das Ziel für den Verlauf. */
public class ColorWindow extends Window {
    private static final String[] TABS = {"similar", "gradient", "accent", "sets"};
    private static final int COLS = 8, GAP_C = 6, CARD_H = 46, HEAD = 13;
    private static int tab, scroll;
    private static Block base, target;
    private static String query = "";

    /** Eine Zeile: Überschrift oder bis zu acht Blöcke. */
    private record Row(String title, List<BlockColors.Entry> items) {
        int height() {
            return title != null ? HEAD : CARD_H + 5;
        }
    }

    private final List<Row> rows = new ArrayList<>();
    private boolean ready;
    private BlockColors.Entry from, to;

    private ColorWindow(Screen parent) {
        super(parent, Component.literal(Lang.tr("citybuildmenu.colors.title")));
    }

    static void show() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.getMainHandItem().getItem() instanceof BlockItem bi) {
            base = bi.getBlock();
        } else if (base == null) {
            base = Blocks.BRICKS;
        }
        query = "";
        scroll = 0;
        mc.setScreen(new ColorWindow(host(ColorWindow.class)));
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
        return "◐";
    }

    // ---- Aufbau --------------------------------------------------------------------------------

    @Override
    protected void build() {
        EditBox box = new EditBox(this.font, bodyLeft() + bodyWidth() - 151, bodyTop() + 5, 150, 16, Component.literal("search"));
        Ui.hint(box, "§8", Lang.tr("citybuildmenu.colors.search"));
        box.setValue(query);
        box.setResponder(v -> {
            query = v;
            scroll = 0;
            fill();
        });
        addRenderableWidget(box);
        int w = (bodyWidth() - (TABS.length - 1) * GAP) / TABS.length;
        for (int i = 0; i < TABS.length; i++) {
            int t = i;
            addRenderableWidget(new FlatButton(bodyLeft() + i * (w + GAP), bodyTop() + 31, w, 16, Component.literal(Lang.tr("citybuildmenu.colors.tab." + TABS[i])), ItemStack.EMPTY,
                    FlatButton.Style.ACTION, accent(), () -> {
                tab = t;
                scroll = 0;
                query = "";
                rebuildWidgets();
            }).tip(Lang.tr("citybuildmenu.colors.tab." + TABS[i] + ".tip")).selected(tab == i && query.isBlank()));
        }
        footButton(Lang.tr("citybuildmenu.colors.hand"), new ItemStack(Items.BRICKS), () -> {
            if (this.minecraft.player != null && this.minecraft.player.getMainHandItem().getItem() instanceof BlockItem bi) {
                pick(bi.getBlock());
            }
        }).tip(Lang.tr("citybuildmenu.colors.hand.tip"));
        footButton(Lang.tr("citybuildmenu.colors.shops"), new ItemStack(Items.EMERALD), () -> command("schaufenster " + new ItemStack(base).getHoverName().getString()))
                .tip(Lang.tr("citybuildmenu.colors.shops.tip"));
        footMain(Lang.tr("citybuildmenu.colors.close"), this::onClose);
        ready = BlockColors.work(0);
        fill();
    }

    private void pick(Block b) {
        base = b;
        query = "";
        scroll = 0;
        rebuildWidgets();
    }

    private void line(String key, List<BlockColors.Entry> l) {
        if (l.isEmpty()) {
            return;
        }
        rows.add(new Row(Lang.tr("citybuildmenu.colors." + key), null));
        for (int i = 0; i < l.size(); i += COLS) {
            rows.add(new Row(null, l.subList(i, Math.min(l.size(), i + COLS))));
        }
    }

    private void fill() {
        rows.clear();
        from = BlockColors.read(base);
        to = target == null ? null : BlockColors.read(target);
        if (!ready) {
            return;
        }
        String q = query.toLowerCase(Locale.ROOT).trim();
        if (!q.isEmpty()) {
            line("found", BlockColors.ALL.stream().filter(e -> e.name().toLowerCase(Locale.ROOT).contains(q)).limit(48).toList());
            return;
        }
        if (from == null) {
            return;
        }
        double l = from.l(), a = from.a(), b = from.b(), r = from.rough();
        double c = Math.max(from.chroma(), 24), hue = Math.atan2(b, a);
        switch (tab) {
            case 0 -> line("similar", BlockColors.near(l, a, b, r, 48, BlockColors.without(from)));
            case 1 -> {
                if (to != null && to != from) {
                    line("to", ends(BlockColors.blend(lab(from), lab(to), Math.max(r, to.rough()), COLS, BlockColors.without(from, to)), to));
                }
                line("dark", chain(new double[]{Math.max(4, l - 45), a * 0.6, b * 0.6}));
                line("light", chain(new double[]{Math.min(96, l + 45), a * 0.6, b * 0.6}));
                line("grey", chain(new double[]{l, 0, 0}));
            }
            case 2 -> {
                line("opposite", at(l, hue + Math.PI, c));
                line("neighbour", mix(at(l, hue + 0.55, c), at(l, hue - 0.55, c)));
                line("triad", mix(at(l, hue + 2.09, c), at(l, hue - 2.09, c)));
                line("bright", BlockColors.near(Math.min(95, Math.max(l + 30, 82)), a * 0.15, b * 0.15, r, COLS, BlockColors.without(from)));
                line("deep", BlockColors.near(Math.max(8, Math.min(l - 30, 24)), a * 0.15, b * 0.15, r, COLS, BlockColors.without(from)));
            }
            default -> {
                set("calm", new double[][]{{l + 14, a, b}, {l - 14, a, b}, {88, a * 0.1, b * 0.1}, {30, a * 0.1, b * 0.1}, {l, a * 0.4, b * 0.4}});
                set("strong", new double[][]{polar(l, hue + Math.PI, c * 1.2), {90, 0, 2}, {18, 0, 0}, polar(l - 15, hue, c), polar(l + 10, hue + Math.PI, c * 0.7)});
                line("set.wood", wood());
                set("steam", new double[][]{{62, 26, 24}, {68, 6, 40}, {28, 6, 10}, {22, 0, -2}, {55, -14, 6}});
                set("winter", new double[][]{{94, 0, -2}, {80, -4, -12}, {46, -4, -10}, {30, 4, 8}, {62, 0, -2}});
            }
        }
    }

    private static double[] lab(BlockColors.Entry e) {
        return new double[]{e.l(), e.a(), e.b()};
    }

    private static double[] polar(double l, double hue, double c) {
        return new double[]{Math.max(8, Math.min(94, l)), Math.cos(hue) * c, Math.sin(hue) * c};
    }

    private List<BlockColors.Entry> at(double l, double hue, double c) {
        double[] p = polar(l, hue, c);
        return BlockColors.near(p[0], p[1], p[2], from.rough(), COLS, BlockColors.without(from));
    }

    /** Je die Hälfte aus zwei Listen, ohne Doppelte. */
    private static List<BlockColors.Entry> mix(List<BlockColors.Entry> x, List<BlockColors.Entry> y) {
        List<BlockColors.Entry> out = new ArrayList<>(x.subList(0, Math.min(COLS / 2, x.size())));
        y.stream().filter(e -> !out.contains(e)).limit(COLS / 2).forEach(out::add);
        return out;
    }

    /** Verlauf vom Ausgangsblock weg: vorn steht immer der Block selbst. */
    private List<BlockColors.Entry> chain(double[] end) {
        List<BlockColors.Entry> l = BlockColors.blend(lab(from), end, from.rough(), COLS, BlockColors.without(from));
        return ends(l, null);
    }

    private List<BlockColors.Entry> ends(List<BlockColors.Entry> l, BlockColors.Entry last) {
        List<BlockColors.Entry> out = new ArrayList<>(l);
        if (!out.isEmpty()) {
            out.set(0, from);
            if (last != null) {
                out.set(out.size() - 1, last);
            }
        }
        return out;
    }

    /** Drei Hölzer von dunkel bis hell, dazu ein heller Putz und dunkler Stein. */
    private List<BlockColors.Entry> wood() {
        var used = BlockColors.without(from);
        List<BlockColors.Entry> out = new ArrayList<>(List.of(from));
        for (double light : new double[]{32, 50, 70}) {
            BlockColors.ALL.stream().filter(e -> e.suggest() && e.block().defaultBlockState().is(BlockTags.PLANKS) && !used.contains(e.sprite()))
                    .min(Comparator.comparingDouble(e -> e.dist(light, 10, 24))).ifPresent(e -> {
                used.add(e.sprite());
                out.add(e);
            });
        }
        out.addAll(BlockColors.near(88, 0, 4, from.rough(), 1, used));
        out.addAll(BlockColors.near(36, 0, 0, from.rough(), 1, used));
        return out;
    }

    private void set(String key, double[][] want) {
        var used = BlockColors.without(from);
        List<BlockColors.Entry> out = new ArrayList<>(List.of(from));
        for (double[] w : want) {
            out.addAll(BlockColors.near(Math.max(6, Math.min(95, w[0])), w[1], w[2], from.rough(), 1, used));
        }
        line("set." + key, out);
    }

    @Override
    public void tick() {
        super.tick();
        if (!ready) {
            ready = BlockColors.work(25);
            if (ready) {
                fill();
            }
        }
    }

    // ---- Bedienung -----------------------------------------------------------------------------

    private int gridTop() {
        return bodyTop() + 54;
    }

    private int cardW() {
        return (bodyWidth() - (COLS - 1) * GAP_C) / COLS;
    }

    private int maxScroll() {
        int need = 0, i = rows.size();
        while (i > 0 && need + rows.get(i - 1).height() <= bodyBottom() - gridTop() + 5) {
            need += rows.get(--i).height();
        }
        return i;
    }

    private BlockColors.Entry cardAt(double mx, double my) {
        int y = gridTop();
        for (int i = scroll; i < rows.size() && y + rows.get(i).height() <= bodyBottom() + 5; i++) {
            Row r = rows.get(i);
            if (r.items() != null && my >= y && my < y + CARD_H) {
                int c = (int) Math.floor((mx - bodyLeft()) / (cardW() + GAP_C));
                return c >= 0 && c < r.items().size() && mx < bodyLeft() + c * (cardW() + GAP_C) + cardW() ? r.items().get(c) : null;
            }
            y += r.height();
        }
        return null;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        BlockColors.Entry e = button <= 1 ? cardAt(mx, my) : null;
        if (e != null) {
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1f));
            if (button == 0) {
                pick(e.block());
            } else {
                target = e.block();
                tab = 1;
                query = "";
                scroll = 0;
                rebuildWidgets();
            }
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) Math.signum(sy)));
        return true;
    }

    // ---- Zeichnen ------------------------------------------------------------------------------

    private void item(GuiGraphics g, ItemStack s, int x, int y, float scale) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, scale);
        g.renderItem(s, 0, 0);
        g.pose().popPose();
    }

    @Override
    protected void renderBody(GuiGraphics g, int mx, int my, float pt) {
        Theme t = Theme.c();
        ItemStack b = new ItemStack(base);
        item(g, b, bodyLeft(), bodyTop() + 1, 1.5f);
        if (from != null) {
            Ui.round(g, bodyLeft() + 29, bodyTop() + 3, 6, 21, 2, from.rgb());
        }
        int tx = bodyLeft() + 41, tw = bodyWidth() - 151 - 49;
        Ui.draw(g, this.font, WinView.fit(this.font, Theme.adapt("§f" + b.getHoverName().getString()), tw), tx, bodyTop() + 4, t.text, false);
        Ui.draw(g, this.font, WinView.fit(this.font, Theme.adapt("§7" + Lang.tr("citybuildmenu.colors.how")), tw), tx, bodyTop() + 15, t.muted, false);
        if (!ready || rows.isEmpty()) {
            Ui.center(g, this.font, Theme.adapt("§7" + Lang.tr(!ready ? "citybuildmenu.colors.loading" : "citybuildmenu.colors.none")), bodyLeft() + bodyWidth() / 2, gridTop() + 60, t.muted);
            return;
        }
        BlockColors.Entry hover = cardAt(mx, my);
        int y = gridTop(), cw = cardW();
        scroll = Math.max(0, Math.min(scroll, maxScroll()));
        for (int i = scroll; i < rows.size() && y + rows.get(i).height() <= bodyBottom() + 5; i++) {
            Row r = rows.get(i);
            if (r.items() == null) {
                if (y + r.height() + CARD_H > bodyBottom() + 5) {
                    break; // Überschrift ohne Blöcke darunter
                }
                Ui.draw(g, this.font, WinView.fit(this.font, Theme.adapt("§7" + r.title()), bodyWidth()), bodyLeft(), y + 2, t.muted, false);
            } else {
                for (int c = 0; c < r.items().size(); c++) {
                    BlockColors.Entry e = r.items().get(c);
                    int x = bodyLeft() + c * (cw + GAP_C);
                    Ui.round(g, x, y, cw, CARD_H, 3, e == hover ? Ui.rgba(accent(), 0.35f) : Ui.fade(t.border, 0.35f));
                    Ui.round(g, x + 3, y + CARD_H - 6, cw - 6, 3, 1, e.rgb());
                    item(g, e.stack(), x + (cw - 32) / 2, y + 4, 2f);
                }
            }
            y += r.height();
        }
        if (maxScroll() > 0) {
            int h = bodyBottom() - gridTop(), bar = Math.max(16, h * (rows.size() - maxScroll()) / rows.size()), by = gridTop() + (h - bar) * scroll / maxScroll();
            Ui.round(g, bodyLeft() + bodyWidth() + 4, gridTop(), 3, h, 1, Ui.fade(t.border, 0.4f));
            Ui.round(g, bodyLeft() + bodyWidth() + 4, by, 3, bar, 1, t.border | 0xFF000000);
        }
    }

    @Override
    protected void renderOver(GuiGraphics g, int mx, int my, float pt) {
        BlockColors.Entry e = ready ? cardAt(mx, my) : null;
        if (e != null) {
            Ui.tooltip(g, this.font, List.of(Component.literal("§f" + e.name()), Component.literal("§7" + Lang.tr("citybuildmenu.colors.click")), Component.literal("§7" + Lang.tr("citybuildmenu.colors.rclick"))), mx, my, accent());
        }
    }
}
