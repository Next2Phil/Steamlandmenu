package de.citybuild.menu;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * Eigenen Menü-Hintergrund wählen (Unterstützer): Bilder aus config/steamland/hintergruende,
 * Vorschau-Kacheln, Abdunkeln in 5er-Schritten. Neue Bilder einfach in den Ordner legen.
 */
public class BackgroundScreen extends Window {
    private static final int THUMB_W = 112, THUMB_H = 63, GAP = 6;
    private List<String> files;
    private int cols;

    public BackgroundScreen(Screen parent) {
        super(parent, Component.literal(Lang.tr("citybuildmenu.bg.title")));
    }

    @Override
    protected Size size() {
        return Size.L;
    }

    @Override
    protected int wantHeight() {
        return 320;
    }

    @Override
    protected String path() {
        return Lang.tr("citybuildmenu.win.settings");
    }

    @Override
    protected void build() {
        files = BgImage.files();
        cols = Math.max(1, (panelW - 16 + GAP) / (THUMB_W + GAP));
        footButton(Lang.tr("citybuildmenu.bg.folder"), new ItemStack(Items.CHEST), () -> Util.getPlatform().openFile(BgImage.folder().toFile()));
        footButton(Lang.tr("citybuildmenu.bg.none"), new ItemStack(Items.BARRIER), () -> {
            Theme.settings().bgImage = "";
            Theme.save();
        });
        footButton(Lang.tr("citybuildmenu.bg.darker"), new ItemStack(Items.BLACK_DYE), () -> dim(10));
        footButton(Lang.tr("citybuildmenu.bg.lighter"), new ItemStack(Items.WHITE_DYE), () -> dim(-10));
        footMain(Lang.tr("citybuildmenu.bg.done"), this::onClose);
    }

    private void dim(int d) {
        Theme.settings().bgDim = Math.max(0, Math.min(95, Theme.settings().bgDim + d));
        Theme.save();
    }

    private int[] rect(int i) {
        int c = i % cols, r = i / cols;
        int totalW = cols * THUMB_W + (cols - 1) * GAP;
        int x0 = left + (panelW - totalW) / 2;
        return new int[]{x0 + c * (THUMB_W + GAP), bodyTop() + 16 + r * (THUMB_H + GAP + 10), THUMB_W, THUMB_H};
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (int i = 0; i < files.size(); i++) {
            int[] r = rect(i);
            if (mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3]) {
                Theme.settings().bgImage = files.get(i);
                Theme.save();
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    protected void renderBody(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        Theme t = Theme.c();
        g.drawString(this.font, Theme.adapt(Lang.tr("citybuildmenu.bg.hint", Theme.settings().bgDim)), bodyLeft(), bodyTop() + 1, t.muted, false);
        if (files.isEmpty()) {
            g.drawCenteredString(this.font, Theme.adapt(Lang.tr("citybuildmenu.bg.empty")), left + panelW / 2, top + panelH / 2 - 10, t.muted);
        }
        int maxY = bodyBottom();
        for (int i = 0; i < files.size(); i++) {
            int[] r = rect(i);
            if (r[1] + r[3] + 12 > maxY) {
                break;
            }
            boolean sel = files.get(i).equals(Theme.settings().bgImage);
            boolean hv = mouseX >= r[0] && mouseX < r[0] + r[2] && mouseY >= r[1] && mouseY < r[1] + r[3];
            Ui.round(g, r[0] - 2, r[1] - 2, r[2] + 4, r[3] + 4, 3, sel ? 0xFF000000 | accent() : hv ? t.btnHover : t.btn);
            BgImage.Tex tex = BgImage.get(files.get(i), 224);
            if (tex != null) {
                BgImage.cover(g, tex, r[0], r[1], r[2], r[3]);
            }
            g.drawString(this.font, WinView.fit(this.font, files.get(i), r[2]), r[0], r[1] + r[3] + 3, sel ? t.tabSelected : t.text, false);
        }
    }
}
