package de.citybuild.menu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/** Einstellungen › Schnellrad: die acht Felder selbst belegen. Die Nummern laufen im Uhrzeigersinn, 1 ist oben. */
public class WheelWindow extends Window {
    private final MenuScreen menu;

    public WheelWindow(Screen parent) {
        super(parent, Component.literal(Lang.tr("citybuildmenu.wheel.title")));
        this.menu = parent instanceof MenuScreen m ? m : new MenuScreen(CityBuildMenu.config(), null);
    }

    @Override
    protected Size size() {
        return Size.M;
    }

    @Override
    protected int wantHeight() {
        return HEADER + 6 + 26 + 4 * 28 + 4 + FOOTER;
    }

    @Override
    protected String icon() {
        return "✺";
    }

    @Override
    protected String path() {
        return Lang.tr("citybuildmenu.settings");
    }

    @Override
    protected void build() {
        List<MenuConfig.Btn> slots = WheelScreen.slots(menu);
        int x = bodyLeft(), y = bodyTop() + 26, cw = (bodyWidth() - GAP * 2) / 2;
        for (int i = 0; i < WheelScreen.SLOTS; i++) {
            int slot = i;
            MenuConfig.Btn b = slots.get(i);
            int bx = x + (i / 4) * (cw + GAP * 2), by = y + (i % 4) * 28;
            addRenderableWidget(new FlatButton(bx, by, cw - 22, 24, Component.literal("§7" + (i + 1) + "  §f"
                    + (b == null ? "§8" + Lang.tr("citybuildmenu.wheel.empty") : MenuScreen.plain(b.label))), b == null ? ItemStack.EMPTY : HudOverlay.icon(b.icon),
                    FlatButton.Style.ACTION, accent(), () -> Minecraft.getInstance().setScreen(new PaletteWindow(this, menu, pick -> {
                WheelScreen.set(slot, pick);
                Minecraft.getInstance().setScreen(this);
            }))).texture(b == null ? null : Icons.action(b)).tip(Lang.tr("citybuildmenu.wheel.change")));
            FlatButton del = addRenderableWidget(new FlatButton(bx + cw - 18, by + 3, 18, 18, Component.literal("✕"), ItemStack.EMPTY,
                    FlatButton.Style.ICON, accent(), () -> {
                WheelScreen.set(slot, null);
                rebuildWidgets();
            }).tip(Lang.tr("citybuildmenu.wheel.remove")));
            del.active = b != null;
        }
        footButton(Lang.tr("citybuildmenu.hudset.reset"), new ItemStack(Items.BARRIER), () -> {
            Theme.settings().wheel = new java.util.ArrayList<>(List.of(WheelScreen.DEFAULT));
            Theme.save();
            rebuildWidgets();
        });
        footButton(Lang.tr("citybuildmenu.wheel.try"), new ItemStack(Items.COMPASS), () -> Minecraft.getInstance().setScreen(new WheelScreen().sticky()));
        footMain(Lang.tr("citybuildmenu.hudset.done"), this::onClose);
    }

    @Override
    protected void renderBody(GuiGraphics g, int mx, int my, float pt) {
        int y = bodyTop();
        String key = CityBuildMenu.WHEEL_KEY.getTranslatedKeyMessage().getString();
        String text = CityBuildMenu.WHEEL_KEY.isUnbound() ? Lang.tr("citybuildmenu.wheel.nokey") : Lang.tr("citybuildmenu.wheel.info", key);
        for (var l : this.font.split(Component.literal(Theme.adapt("§7" + text)), bodyWidth())) {
            Ui.draw(g, this.font, l, bodyLeft(), y, Theme.c().muted, false);
            y += 10;
        }
    }
}
