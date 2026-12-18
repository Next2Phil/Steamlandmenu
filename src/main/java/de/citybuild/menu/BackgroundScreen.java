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
public class BackgroundScreen extends Screen {
    private static final int HEADER = 24, THUMB_W = 112, THUMB_H = 63, GAP = 6;
    private final Screen parent;
    private final long openedAt = System.currentTimeMillis();
    private List<String> files;
    private int left, top, panelW, panelH, cols;

    public BackgroundScreen(Screen parent) {
        super(Component.literal(Lang.tr("citybuildmenu.bg.title")));
        this.parent = parent;
    }

    private int accent() {
        return Theme.accent(0xE0A54A);
    }

    @Override
    protected void init() {
        files = BgImage.files();
        panelW = Math.min(520, this.width - 20);
        panelH = Math.min(300, this.height - 20);
        left = (this.width - panelW) / 2;
        top = (this.height - panelH) / 2;
        cols = Math.max(1, (panelW - 16 + GAP) / (THUMB_W + GAP));
        int acc = accent();
        addRenderableWidget(new FlatButton(left + panelW - 24, top + 4, 18, 16, Component.literal("✕"), ItemStack.EMPTY,
                FlatButton.Style.ICON, acc, this::onClose));
        int by = top + panelH - 26;
        int bw = (panelW - 16 - 4 * 4) / 5;
        int x = left + 8;
        addRenderableWidget(new FlatButton(x, by, bw, 18, Component.literal(Lang.tr("citybuildmenu.bg.folder")), new ItemStack(Items.CHEST),
                FlatButton.Style.ACTION, acc, () -> Util.getPlatform().openFile(BgImage.folder().toFile())));
        x += bw + 4;
        addRenderableWidget(new FlatButton(x, by, bw, 18, Component.literal(Lang.tr("citybuildmenu.bg.none")), new ItemStack(Items.BARRIER),
                FlatButton.Style.ACTION, acc, () -> {
                    Theme.settings().bgImage = "";
                    Theme.save();
                }));
        x += bw + 4;
        addRenderableWidget(new FlatButton(x, by, bw, 18, Component.literal(Lang.tr("citybuildmenu.bg.darker")), new ItemStack(Items.BLACK_DYE),
                FlatButton.Style.ACTION, acc, () -> dim(10)));
        x += bw + 4;
        addRenderableWidget(new FlatButton(x, by, bw, 18, Component.literal(Lang.tr("citybuildmenu.bg.lighter")), new ItemStack(Items.WHITE_DYE),
                FlatButton.Style.ACTION, acc, () -> dim(-10)));
        x += bw + 4;
        addRenderableWidget(new FlatButton(x, by, bw, 18, Component.literal("§a" + Lang.tr("citybuildmenu.bg.done")), new ItemStack(Items.LIME_DYE),
                FlatButton.Style.ACTION, acc, this::onClose));
    }

    private void dim(int d) {
        Theme.settings().bgDim = Math.max(0, Math.min(95, Theme.settings().bgDim + d));
        Theme.save();
    }

    private int[] rect(int i) {
        int c = i % cols, r = i / cols;
        int totalW = cols * THUMB_W + (cols - 1) * GAP;
        int x0 = left + (panelW - totalW) / 2;
        return new int[]{x0 + c * (THUMB_W + GAP), top + HEADER + 22 + r * (THUMB_H + GAP + 10), THUMB_W, THUMB_H};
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
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // in render()
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        Ui.begin(g, openedAt, this.width / 2, this.height / 2);
        Theme t = Theme.c();
        Ui.panel(g, left, top, panelW, panelH, HEADER, 0, t, accent());
        super.render(g, mouseX, mouseY, partialTick);
        g.drawString(this.font, "✦ " + this.title.getString(), left + 8, top + 8, t.tabSelected, !t.light);
        g.drawString(this.font, Theme.adapt(Lang.tr("citybuildmenu.bg.hint", Theme.settings().bgDim)), left + 10, top + HEADER + 7, t.muted, false);
        if (files.isEmpty()) {
            g.drawCenteredString(this.font, Theme.adapt(Lang.tr("citybuildmenu.bg.empty")), left + panelW / 2, top + panelH / 2 - 10, t.muted);
        }
        int maxY = top + panelH - 32;
        for (int i = 0; i < files.size(); i++) {
            int[] r = rect(i);
            if (r[1] + r[3] > maxY) {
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
        Ui.end(g);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
