package de.citybuild.menu;

import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/** Rückfrage im Steamland-Stil (statt des grauen Minecraft-Fensters). */
public class ConfirmWindow extends Window {
    private final String message;
    private final String yesLabel;
    private final BooleanConsumer result;
    private List<FormattedCharSequence> lines = new ArrayList<>();
    private boolean answered;

    public ConfirmWindow(Screen parent, String title, String message, String yesLabel, BooleanConsumer result) {
        super(parent, Component.literal(title));
        this.message = message;
        this.yesLabel = yesLabel == null || yesLabel.isEmpty() ? Lang.tr("citybuildmenu.win.yes") : yesLabel;
        this.result = result;
    }

    @Override
    protected Size size() {
        return Size.S;
    }

    @Override
    protected int wantHeight() {
        int w = Math.min(Size.S.w, Math.max(200, this.width - 16)) - 2 * PAD;
        List<FormattedCharSequence> l = new ArrayList<>();
        for (String part : message.split("\n")) {
            l.addAll(this.font.split(Component.literal(Theme.adapt(part)), w));
        }
        lines = l;
        return HEADER + 16 + lines.size() * 11 + FOOTER + 6;
    }

    @Override
    protected String icon() {
        return "?";
    }

    @Override
    protected void build() {
        footCancel(() -> answer(false));
        footMain(yesLabel, () -> answer(true));
    }

    private void answer(boolean yes) {
        if (answered) {
            return;
        }
        answered = true;
        result.accept(yes);
    }

    @Override
    public void onClose() {
        if (!answered) {
            answer(false);
        }
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == 257 || key == 335) {
            answer(true);
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    protected void renderBody(GuiGraphics g, int mx, int my, float pt) {
        Theme t = Theme.c();
        int y = bodyTop() + 4;
        for (FormattedCharSequence l : lines) {
            g.drawString(this.font, l, bodyLeft(), y, t.text, false);
            y += 11;
        }
    }
}
