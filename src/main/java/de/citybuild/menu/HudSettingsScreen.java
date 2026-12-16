package de.citybuild.menu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * Einstellungen für das Steamland-HUD. Das Fenster sitzt auf der anderen Seite als das HUD,
 * damit man jede Änderung sofort am echten Panel sieht.
 */
public class HudSettingsScreen extends Screen {
    private final Screen parent;
    private int left, top, panelW, panelH;

    private static final String[][] GROUPS = {
            {"money", "citybuildmenu.hudset.g.money", "numismatics:cog"},
            {"job", "citybuildmenu.hudset.g.job", "minecraft:iron_pickaxe"},
            {"world", "citybuildmenu.hudset.g.world", "minecraft:filled_map"},
            {"tasks", "citybuildmenu.hudset.g.tasks", "minecraft:writable_book"},
            {"calendar", "citybuildmenu.hudset.g.calendar", "minecraft:clock"},
            {"project", "citybuildmenu.hudset.g.project", "minecraft:bell"},
            {"info", "citybuildmenu.hudset.g.info", "minecraft:name_tag"},
            {"foot", "citybuildmenu.hudset.g.foot", "minecraft:paper"}};

    public HudSettingsScreen(Screen parent) {
        super(Component.literal(Lang.tr("citybuildmenu.hudset.title")));
        this.parent = parent;
    }

    private static ItemStack item(String id) {
        var rl = net.minecraft.resources.ResourceLocation.tryParse(id);
        if (rl == null || !net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(rl)) {
            return new ItemStack(Items.PAPER);
        }
        return new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(rl));
    }

    private static String onOff(boolean b) {
        return b ? "§a" + Lang.tr("citybuildmenu.hudset.on") : "§c" + Lang.tr("citybuildmenu.hudset.off");
    }

    @Override
    protected void init() {
        Theme.Settings st = Theme.settings();
        panelW = 236;
        panelH = Math.min(this.height - 16, 252);
        // gegenüber dem HUD, damit man es sieht
        left = st.hudLeft ? this.width - panelW - 10 : 10;
        top = (this.height - panelH) / 2;
        int accent = 0xE0A54A;
        int x = left + 8, y = top + 26, bw = panelW - 16, half = (bw - 4) / 2, bh = 16, gap = 3;

        add(x, y, bw, bh, Lang.tr("citybuildmenu.hudset.show") + ": " + onOff(st.hud), Items.SPYGLASS, accent, () -> st.hud = !st.hud);
        y += bh + gap;
        add(x, y, half, bh, Lang.tr("citybuildmenu.hudset.side") + ": §f" + Lang.tr(st.hudLeft ? "citybuildmenu.hudset.left" : "citybuildmenu.hudset.right"),
                Items.COMPASS, accent, () -> st.hudLeft = !st.hudLeft);
        add(x + half + 4, y, half, bh, Lang.tr("citybuildmenu.hudset.height") + ": §f" + Lang.tr("citybuildmenu.hudset.v" + st.hudVertical),
                Items.LADDER, accent, () -> st.hudVertical = (st.hudVertical + 1) % 3);
        y += bh + gap;
        int third = (bw - 8) / 3;
        add(x, y, third, bh, "§f−", ItemStack.EMPTY, accent, () -> st.hudScale = Math.max(0.5f, Math.round((st.hudScale - 0.1f) * 10) / 10f));
        add(x + third + 4, y, third, bh, Lang.tr("citybuildmenu.hudset.size") + " §f" + Math.round(st.hudScale * 100) + "%", Items.ITEM_FRAME, accent,
                () -> st.hudScale = 1f);
        add(x + 2 * (third + 4), y, third, bh, "§f+", ItemStack.EMPTY, accent, () -> st.hudScale = Math.min(1.5f, Math.round((st.hudScale + 0.1f) * 10) / 10f));
        y += bh + gap;
        add(x, y, third, bh, "§f−", ItemStack.EMPTY, accent, () -> st.hudOpacity = Math.max(20, st.hudOpacity - 10));
        add(x + third + 4, y, third, bh, Lang.tr("citybuildmenu.hudset.opacity") + " §f" + st.hudOpacity + "%", Items.GLASS_PANE, accent,
                () -> st.hudOpacity = 100);
        add(x + 2 * (third + 4), y, third, bh, "§f+", ItemStack.EMPTY, accent, () -> st.hudOpacity = Math.min(100, st.hudOpacity + 10));
        y += bh + gap;
        add(x, y, bw, bh, Lang.tr("citybuildmenu.hudset.anim") + ": " + onOff(st.hudAnim), Items.FIREWORK_ROCKET, accent, () -> st.hudAnim = !st.hudAnim);
        y += bh + gap + 12;

        // Bereiche ein-/ausblenden
        for (int i = 0; i < GROUPS.length; i++) {
            String[] gr = GROUPS[i];
            boolean shown = !st.hudHidden.contains(gr[0]);
            int gx = x + (i % 2) * (half + 4);
            int gy = y + (i / 2) * (bh + gap);
            add(gx, gy, half, bh, (shown ? "§a✔ §f" : "§8✘ §7") + Lang.tr(gr[1]), item(gr[2]), accent, () -> {
                if (st.hudHidden.contains(gr[0])) {
                    st.hudHidden.remove(gr[0]);
                } else {
                    st.hudHidden.add(gr[0]);
                }
            });
        }
        y += ((GROUPS.length + 1) / 2) * (bh + gap) + 4;

        FlatButton reset = new FlatButton(x, y, half, bh, Component.literal(Lang.tr("citybuildmenu.hudset.reset")), new ItemStack(Items.BARRIER),
                FlatButton.Style.ACTION, accent, () -> {
                    st.hud = true;
                    st.hudLeft = false;
                    st.hudVertical = 1;
                    st.hudScale = 1f;
                    st.hudOpacity = 100;
                    st.hudAnim = true;
                    st.hudHidden.clear();
                    Theme.save();
                    rebuildWidgets();
                });
        reset.setTooltip(Tooltip.create(Component.literal(Lang.tr("citybuildmenu.hudset.reset.tip"))));
        addRenderableWidget(reset);
        addRenderableWidget(new FlatButton(x + half + 4, y, half, bh, Component.literal("§a" + Lang.tr("citybuildmenu.hudset.done")),
                new ItemStack(Items.LIME_DYE), FlatButton.Style.ACTION, accent, this::onClose));
        panelH = y + bh + 8 - top;
    }

    private void add(int x, int y, int w, int h, String label, Object icon, int accent, Runnable change) {
        ItemStack st = icon instanceof ItemStack s ? s : icon instanceof net.minecraft.world.item.Item it ? new ItemStack(it) : ItemStack.EMPTY;
        addRenderableWidget(new FlatButton(x, y, w, h, Component.literal(label), st, FlatButton.Style.ACTION, accent, () -> {
            change.run();
            Theme.save();
            rebuildWidgets();
        }));
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // Kein Abdunkeln: das HUD soll live sichtbar bleiben
        Theme t = Theme.c();
        g.fill(left + 3, top + 3, left + panelW + 3, top + panelH + 3, 0x50000000);
        g.fill(left, top, left + panelW, top + panelH, t.panel);
        g.fill(left, top, left + panelW, top + 20, t.header);
        g.renderOutline(left, top, panelW, panelH, t.btnLine | 0xFF000000);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        Theme t = Theme.c();
        g.drawString(this.font, "⚙ " + this.title.getString(), left + 8, top + 6, t.tabSelected, !t.light);
        int gy = top + 26 + 5 * (16 + 3) + 1;
        g.drawString(this.font, Theme.adapt("§7" + Lang.tr("citybuildmenu.hudset.rows")), left + 8, gy, t.muted, false);
        if (!HudOverlay.hasData()) {
            List<net.minecraft.util.FormattedCharSequence> l = this.font.split(Component.literal(Lang.tr("citybuildmenu.hudset.nodata")), panelW - 16);
            int yy = top + panelH + 6;
            for (var line : l) {
                g.drawString(this.font, line, left + 8, yy, 0xFFFFC65A, true);
                yy += 10;
            }
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(parent);
    }
}
