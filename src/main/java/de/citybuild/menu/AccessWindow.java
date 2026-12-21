package de.citybuild.menu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Barrierefreiheit & Anzeige: Kontrast, Farbenblind-Modus, Textgröße, Animationen einzeln, TAB-Liste. */
public class AccessWindow extends Window {
    private static final int BH = 18, ROW = 22;

    public AccessWindow(Screen parent) {
        super(parent, Component.literal(Lang.tr("citybuildmenu.access.title")));
    }

    @Override
    protected Size size() {
        return Size.S;
    }

    @Override
    protected int wantHeight() {
        return HEADER + 6 + 7 * ROW + 16 + FOOTER;
    }

    @Override
    protected String icon() {
        return "◐";
    }

    @Override
    protected String path() {
        return Lang.tr("citybuildmenu.win.settings");
    }

    private static String onOff(boolean b) {
        return b ? "§a" + Lang.tr("citybuildmenu.hudset.on") : "§c" + Lang.tr("citybuildmenu.hudset.off");
    }

    @Override
    protected void build() {
        Theme.Settings st = Theme.settings();
        int x = bodyLeft(), w = bodyWidth(), y = bodyTop();
        toggle(x, y, w, "citybuildmenu.access.contrast", st.highContrast, Items.BLACK_CONCRETE, () -> {
            st.highContrast = !st.highContrast;
            Theme.refresh();
        });
        y += ROW;
        toggle(x, y, w, "citybuildmenu.access.colorblind", st.colorBlind, Items.ENDER_EYE, () -> st.colorBlind = !st.colorBlind);
        y += ROW;
        Minecraft mc = Minecraft.getInstance();
        int gs = mc.options.guiScale().get();
        String size = gs == 0 ? Lang.tr("citybuildmenu.access.auto") : String.valueOf(gs);
        addRenderableWidget(new FlatButton(x, y, w, BH, Component.literal(Lang.tr("citybuildmenu.access.textsize") + ": §f" + size), new ItemStack(Items.SPYGLASS),
                FlatButton.Style.ACTION, accent(), () -> {
            int max = mc.getWindow().calculateScale(0, mc.isEnforceUnicode());
            int next = gs >= max ? 0 : gs + 1;
            mc.options.guiScale().set(next);
            mc.options.save();
            mc.resizeDisplay();
        }).tip(Lang.tr("citybuildmenu.access.textsize.tip")));
        y += ROW;
        toggle(x, y, w, "citybuildmenu.access.menuanim", st.uiAnim, Items.FIREWORK_ROCKET, () -> st.uiAnim = !st.uiAnim);
        y += ROW;
        toggle(x, y, w, "citybuildmenu.access.hudanim", st.hudAnim, Items.GLOWSTONE_DUST, () -> st.hudAnim = !st.hudAnim);
        y += ROW;
        toggle(x, y, w, "citybuildmenu.access.tablist", st.tabList, Items.PLAYER_HEAD, () -> st.tabList = !st.tabList);
        y += ROW;
        toggle(x, y, w, "citybuildmenu.hudset.compact", st.hudCompact, Items.PAPER, () -> st.hudCompact = !st.hudCompact);
        footMain(Lang.tr("citybuildmenu.hudset.done"), this::onClose);
    }

    private void toggle(int x, int y, int w, String key, boolean on, Item icon, Runnable change) {
        FlatButton b = addRenderableWidget(new FlatButton(x, y, w, BH, Component.literal(Lang.tr(key) + ": " + onOff(on)), new ItemStack(icon),
                FlatButton.Style.ACTION, accent(), () -> {
            change.run();
            Theme.save();
            rebuildWidgets();
        }));
        String tip = Lang.tr(key + ".tip");
        if (!tip.equals(key + ".tip")) {
            b.tip(tip);
        }
    }

    @Override
    protected void renderBody(GuiGraphics g, int mx, int my, float pt) {
        g.drawString(this.font, Theme.adapt("§7" + Lang.tr("citybuildmenu.access.note")), bodyLeft(), bodyBottom() - 10, Theme.c().muted, false);
    }

    @Override
    public void onClose() {
        // Menü mit den neuen Farben neu aufbauen
        if (parent instanceof MenuScreen ms) {
            Minecraft.getInstance().setScreen(ms);
            ms.rebuildAll();
        } else {
            super.onClose();
        }
    }
}
