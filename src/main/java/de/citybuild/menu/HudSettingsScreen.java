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
public class HudSettingsScreen extends Window {

    private static final String[][] GROUPS = {
            {"money", "citybuildmenu.hudset.g.money", "numismatics:cog"},
            {"job", "citybuildmenu.hudset.g.job", "minecraft:iron_pickaxe"},
            {"world", "citybuildmenu.hudset.g.world", "minecraft:filled_map"},
            {"tasks", "citybuildmenu.hudset.g.tasks", "minecraft:writable_book"},
            {"quest", "citybuildmenu.hudset.g.quest", "ftbquests:book"},
            {"calendar", "citybuildmenu.hudset.g.calendar", "minecraft:clock"},
            {"project", "citybuildmenu.hudset.g.project", "minecraft:bell"},
            {"event", "citybuildmenu.hudset.g.event", "minecraft:firework_rocket"},
            {"season", "citybuildmenu.hudset.g.season", "minecraft:sunflower"},
            {"bills", "citybuildmenu.hudset.g.bills", "minecraft:paper"},
            {"nav", "citybuildmenu.hudset.g.nav", "minecraft:compass"},
            {"info", "citybuildmenu.hudset.g.info", "minecraft:name_tag"},
            {"foot", "citybuildmenu.hudset.g.foot", "minecraft:paper"}};

    static boolean isGroup(String id) {
        for (String[] g : GROUPS) {
            if (g[0].equals(id)) {
                return true;
            }
        }
        return false;
    }

    /** Rückmeldung zum Code (kopiert, übernommen, ungültig) unter dem Fenster. */
    private String codeMsg = "";

    public HudSettingsScreen(Screen parent) {
        super(parent, Component.literal(Lang.tr("citybuildmenu.hudset.title")));
    }

    @Override
    protected Size size() {
        return Size.S;
    }

    @Override
    protected int wantHeight() {
        return HEADER + 6 + 5 * 19 + 12 + ((GROUPS.length + cols() - 1) / cols()) * 19 + 4 + 23 + FOOTER;
    }

    /** Auf niedrigen Bildschirmen drei schmale Spalten statt zwei, damit alles hineinpasst. */
    private int cols() {
        return this.height < 346 ? 3 : 2;
    }

    @Override
    protected String icon() {
        return "⚙";
    }

    @Override
    protected boolean dimBackground() {
        // Kein Abdunkeln: das HUD soll live sichtbar bleiben
        return false;
    }

    @Override
    protected void layout() {
        super.layout();
        // schmal und gegenüber dem HUD, damit man es sieht
        panelW = Math.min(260, this.width - 20);
        left = Theme.settings().hudLeft ? this.width - panelW - 10 : 10;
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
    protected void build() {
        Theme.Settings st = Theme.settings();
        int accent = accent();
        int x = bodyLeft(), y = bodyTop(), bw = bodyWidth(), half = (bw - 4) / 2, bh = 16, gap = 3;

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
        add(x, y, half, bh, Lang.tr("citybuildmenu.hudset.anim") + ": " + onOff(st.hudAnim), Items.FIREWORK_ROCKET, accent, () -> st.hudAnim = !st.hudAnim);
        add(x + half + 4, y, half, bh, Lang.tr("citybuildmenu.hudset.compact") + ": " + onOff(st.hudCompact), Items.PAPER, accent, () -> st.hudCompact = !st.hudCompact);
        y += bh + gap + 12;

        // Bereiche ein-/ausblenden
        for (int i = 0; i < GROUPS.length; i++) {
            String[] gr = GROUPS[i];
            boolean shown = !st.hudHidden.contains(gr[0]);
            int cw = (bw - (cols() - 1) * 4) / cols();
            int gx = x + (i % cols()) * (cw + 4);
            int gy = y + (i / cols()) * (bh + gap);
            add(gx, gy, cw, bh, (shown ? "§a✔ §f" : "§8✘ §7") + Lang.tr(gr[1]), item(gr[2]), accent, () -> {
                if (st.hudHidden.contains(gr[0])) {
                    st.hudHidden.remove(gr[0]);
                } else {
                    st.hudHidden.add(gr[0]);
                }
            });
        }
        y += ((GROUPS.length + cols() - 1) / cols()) * (bh + gap) + 4;

        // Einstellungen als Code weitergeben und übernehmen
        var clip = net.minecraft.client.Minecraft.getInstance().keyboardHandler;
        addRenderableWidget(new FlatButton(x, y + 2, half, bh, Component.literal(Lang.tr("citybuildmenu.hudset.code.copy")), new ItemStack(Items.WRITABLE_BOOK),
                FlatButton.Style.ACTION, accent, () -> {
            clip.setClipboard(HudCode.write(st));
            codeMsg = "§a" + Lang.tr("citybuildmenu.hudset.code.copied");
        }).tip(Lang.tr("citybuildmenu.hudset.code.copy.tip")));
        addRenderableWidget(new FlatButton(x + half + 4, y + 2, half, bh, Component.literal(Lang.tr("citybuildmenu.hudset.code.paste")), new ItemStack(Items.PAPER),
                FlatButton.Style.ACTION, accent, () -> {
            boolean ok = HudCode.read(clip.getClipboard(), st);
            codeMsg = ok ? "§a" + Lang.tr("citybuildmenu.hudset.code.done") : "§c" + Lang.tr("citybuildmenu.hudset.code.bad");
            if (ok) {
                Theme.save();
                rebuildWidgets();
            }
        }).tip(Lang.tr("citybuildmenu.hudset.code.paste.tip")));

        FlatButton reset = footButton(Lang.tr("citybuildmenu.hudset.reset"), new ItemStack(Items.BARRIER), () -> {
            st.hud = true;
            st.hudLeft = false;
            st.hudVertical = 1;
            st.hudScale = 1f;
            st.hudOpacity = 100;
            st.hudAnim = true;
            st.hudCompact = false;
            st.hudHidden.clear();
            Theme.save();
            rebuildWidgets();
        });
        reset.tip(Lang.tr("citybuildmenu.hudset.reset.tip"));
        footMain(Lang.tr("citybuildmenu.hudset.done"), this::onClose);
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
    protected void renderBody(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        Theme t = Theme.c();
        int gy = bodyTop() + 5 * (16 + 3) + 1;
        Ui.draw(g, this.font, Theme.adapt("§7" + Lang.tr("citybuildmenu.hudset.rows")), bodyLeft(), gy, t.muted, false);
    }

    @Override
    protected void renderOver(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (!codeMsg.isEmpty()) {
            Ui.outside(g, this.font, codeMsg, left + 8, top + panelH + 4);
            return;
        }
        if (!HudOverlay.hasData()) {
            List<net.minecraft.util.FormattedCharSequence> l = this.font.split(Component.literal(Lang.tr("citybuildmenu.hudset.nodata")), panelW - 16);
            int yy = top + panelH + 6;
            for (var line : l) {
                Ui.draw(g, this.font, line, left + 8, yy, 0xFFFFC65A, true);
                yy += 10;
            }
        }
    }
}
