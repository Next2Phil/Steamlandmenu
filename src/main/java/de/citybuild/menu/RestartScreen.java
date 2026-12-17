package de.citybuild.menu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

/** Die letzten 30 Sekunden vor einem Neustart: großer Countdown, lässt sich nicht wegklicken. */
public class RestartScreen extends Screen {
    private final long deadline;
    private final long total;
    private long lastBeep = -1;

    public RestartScreen(long millisLeft) {
        super(Component.literal("Neustart"));
        this.deadline = System.currentTimeMillis() + millisLeft;
        this.total = Math.max(1000, millisLeft);
    }

    /** Server sagt: Neustart abgebrochen. */
    public static void cancel() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof RestartScreen) {
            mc.setScreen(null);
        }
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        Theme t = Theme.c();
        long left = Math.max(0, deadline - System.currentTimeMillis());
        long secs = (left + 999) / 1000;
        int w = Math.min(320, this.width - 20), h = 120;
        int x = (this.width - w) / 2, y = (this.height - h) / 2;
        g.fill(x + 3, y + 3, x + w + 3, y + h + 3, 0x60000000);
        g.fill(x, y, x + w, y + h, t.panel);
        g.fill(x, y, x + w, y + 24, t.header);
        ThemeFx.render(g, x, y, w, h, t, System.currentTimeMillis());
        g.renderOutline(x, y, w, h, 0xFFE0A54A);
        g.drawCenteredString(this.font, "§e§l⟳ " + Lang.tr("citybuildmenu.restart.title"), x + w / 2, y + 8, 0xFFFFFFFF);

        // große Zahl, pulsiert jede Sekunde
        float pulse = 1f + 0.15f * (1f - (left % 1000) / 1000f);
        g.pose().pushPose();
        g.pose().translate(x + w / 2f, y + 52, 0);
        g.pose().scale(3f * pulse, 3f * pulse, 1f);
        String num = String.valueOf(secs);
        int color = secs <= 5 ? 0xFFFF5555 : secs <= 10 ? 0xFFFFAA00 : 0xFFFFFFFF;
        g.drawString(this.font, num, -this.font.width(num) / 2, -4, color, true);
        g.pose().popPose();

        g.drawCenteredString(this.font, Theme.adapt("§7" + Lang.tr("citybuildmenu.restart.text")), x + w / 2, y + 78, t.text);
        // Fortschrittsbalken
        int bx = x + 16, bw = w - 32, by = y + h - 20;
        float f = Mth.clamp(left / (float) total, 0f, 1f);
        g.fill(bx, by, bx + bw, by + 6, 0x40000000);
        g.fill(bx, by, bx + (int) (bw * f), by + 6, 0xFF000000 | (secs <= 10 ? 0xE05A4A : 0xE0A54A));

        if (secs != lastBeep && secs <= 10 && secs > 0) {
            lastBeep = secs;
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_HAT.value(), 1.2f, 0.6f));
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
