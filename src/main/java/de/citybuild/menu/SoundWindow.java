package de.citybuild.menu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/** Einstellungen › Klänge: jeden Klang einzeln an oder aus, anhören und Lautstärke wählen. */
public class SoundWindow extends Window {
    private static final int ROW = 26;

    public SoundWindow(Screen parent) {
        super(parent, Component.literal(Lang.tr("citybuildmenu.sounds.title")));
    }

    @Override
    protected Size size() {
        return Size.S;
    }

    @Override
    protected int wantHeight() {
        return HEADER + 6 + 24 + Sounds.ALL.size() * ROW + 6 + FOOTER;
    }

    @Override
    protected String icon() {
        return "♪";
    }

    @Override
    protected String path() {
        return Lang.tr("citybuildmenu.settings");
    }

    private void volume(int change) {
        Theme.Settings st = Theme.settings();
        st.soundVolume = Math.max(0, Math.min(100, st.soundVolume + change));
        Theme.save();
        Sounds.preview("money");
        rebuildWidgets();
    }

    @Override
    protected void build() {
        List<String> off = Theme.settings().soundsOff;
        int x = bodyLeft(), y = bodyTop(), w = bodyWidth(), acc = accent();
        int third = (w - 2 * GAP) / 4;
        addRenderableWidget(new FlatButton(x, y, third, BTN_H, Component.literal("§f−"), ItemStack.EMPTY, FlatButton.Style.ACTION, acc, () -> volume(-10)));
        addRenderableWidget(new FlatButton(x + w - third, y, third, BTN_H, Component.literal("§f+"), ItemStack.EMPTY, FlatButton.Style.ACTION, acc, () -> volume(10)));
        y += 24;
        for (String[] s : Sounds.ALL) {
            boolean on = !off.contains(s[0]);
            addRenderableWidget(new FlatButton(x + w - 78, y + 2, 22, BTN_H, Component.literal("▶"), ItemStack.EMPTY, FlatButton.Style.ACTION, acc,
                    () -> Sounds.preview(s[0])).tip(Lang.tr("citybuildmenu.sounds.test")));
            addRenderableWidget(new FlatButton(x + w - 52, y + 2, 52, BTN_H, Component.literal(on ? "§a" + Lang.tr("citybuildmenu.hudset.on")
                    : "§c" + Lang.tr("citybuildmenu.hudset.off")), ItemStack.EMPTY, FlatButton.Style.ACTION, acc, () -> {
                if (!off.remove(s[0])) {
                    off.add(s[0]);
                }
                Theme.save();
                rebuildWidgets();
            }));
            y += ROW;
        }
        boolean any = off.size() < Sounds.ALL.size();
        footButton(Lang.tr(any ? "citybuildmenu.sounds.alloff" : "citybuildmenu.sounds.allon"), new ItemStack(any ? Items.BARRIER : Items.NOTE_BLOCK), () -> {
            off.clear();
            if (any) {
                Sounds.ALL.forEach(s -> off.add(s[0]));
            }
            Theme.save();
            rebuildWidgets();
        });
        footMain(Lang.tr("citybuildmenu.hudset.done"), this::onClose);
    }

    @Override
    protected void renderBody(GuiGraphics g, int mx, int my, float pt) {
        Theme t = Theme.c();
        int x = bodyLeft(), y = bodyTop(), w = bodyWidth();
        Ui.center(g, this.font, Lang.tr("citybuildmenu.sounds.volume", Theme.settings().soundVolume), x + w / 2, y + 5, t.text);
        y += 24;
        for (String[] s : Sounds.ALL) {
            Ui.round(g, x, y, w, ROW - 4, 2, t.btn);
            g.renderItem(HudOverlay.icon(s[1]), x + 4, y + 3);
            Ui.draw(g, this.font, WinView.fit(this.font, Lang.tr("citybuildmenu.sound." + s[0]), w - 110), x + 26, y + 7, t.btnText, false);
            y += ROW;
        }
    }
}
