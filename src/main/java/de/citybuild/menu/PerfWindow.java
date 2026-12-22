package de.citybuild.menu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Leistungs-Profile: schwacher, mittlerer oder starker PC, mit aktueller Bildrate und Weg zurück. */
public class PerfWindow extends Window {
    private static final int ROW = 34;

    public PerfWindow(Screen parent) {
        super(parent, Component.literal(Lang.tr("citybuildmenu.perf.title")));
    }

    @Override
    protected Size size() {
        return Size.S;
    }

    @Override
    protected int wantHeight() {
        return HEADER + 6 + 16 + 3 * ROW + 26 + FOOTER;
    }

    @Override
    protected String icon() {
        return "⚡";
    }

    @Override
    protected String path() {
        return Lang.tr("citybuildmenu.win.settings");
    }

    @Override
    protected void build() {
        int y = bodyTop() + 16;
        String now = Theme.settings().perfProfile;
        ItemStack[] icons = {new ItemStack(Items.WOODEN_PICKAXE), new ItemStack(Items.IRON_PICKAXE), new ItemStack(Items.DIAMOND_PICKAXE)};
        for (int i = 0; i < Perf.PROFILES.length; i++) {
            String id = Perf.PROFILES[i];
            Perf.Profile p = Perf.of(id);
            addRenderableWidget(new FlatButton(bodyLeft(), y, bodyWidth(), 30, Component.literal(Lang.tr("citybuildmenu.perf." + id)), icons[i],
                    FlatButton.Style.ACTION, accent(), () -> {
                Perf.apply(id);
                rebuildWidgets();
            }).sub(Lang.tr("citybuildmenu.perf." + id + ".sub", p.distance())).selected(id.equals(now))
                    .tip(Lang.tr("citybuildmenu.perf." + id + ".tip")
                            + (Perf.hasDistantHorizons() ? "\n" + Lang.tr("citybuildmenu.perf." + id + ".dh") : "")));
            y += ROW;
        }
        if (!Theme.settings().perfBackup.isEmpty()) {
            footButton(Lang.tr("citybuildmenu.perf.restore"), new ItemStack(Items.CLOCK), () -> {
                Perf.restore();
                rebuildWidgets();
            }).tip(Lang.tr("citybuildmenu.perf.restore.tip"));
        }
        footMain(Lang.tr("citybuildmenu.hudset.done"), this::onClose);
    }

    @Override
    protected void renderBody(GuiGraphics g, int mx, int my, float pt) {
        int fps = Minecraft.getInstance().getFps();
        String color = fps >= 50 ? "§a" : fps >= 30 ? "§e" : "§c";
        g.drawString(this.font, Theme.adapt(Lang.tr("citybuildmenu.perf.fps", color + fps)), bodyLeft(), bodyTop() + 2, Theme.c().text, false);
        g.drawString(this.font, WinView.fit(this.font, Theme.adapt("§7" + Lang.tr("citybuildmenu.perf.note")), bodyWidth()), bodyLeft(), bodyBottom() - 12, Theme.c().muted, false);
    }

    @Override
    public void onClose() {
        if (parent instanceof MenuScreen ms) {
            Minecraft.getInstance().setScreen(ms);
            ms.rebuildAll();
        } else {
            super.onClose();
        }
    }
}
