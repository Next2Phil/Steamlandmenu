package de.citybuild.menu;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Team: Bild für Neuigkeiten hochladen. Bilder liegen in config/steamland/news-bilder,
 * werden auf höchstens 960 Pixel Breite verkleinert, als PNG in Stücken zum Server geschickt.
 * Den Code (steamland:…) gibt es danach in der Zwischenablage.
 */
public class UploadScreen extends Screen {
    private final Screen parent;
    private List<String> files;
    private int left, top, pw, ph;
    private final long openedAt = System.currentTimeMillis();
    private static String status = "";
    private static int progress = -1;
    private static final int TW = 104, TH = 58;

    public UploadScreen(Screen parent) {
        super(Component.literal(Lang.tr("citybuildmenu.upload.title")));
        this.parent = parent;
    }

    @Override
    protected void init() {
        files = BgImage.files(BgImage.newsFolder());
        pw = Math.min(4 * (TW + 8) + 24, this.width - 16);
        ph = Math.min(this.height - 16, 260);
        left = (this.width - pw) / 2;
        top = (this.height - ph) / 2;
        int acc = Theme.accent(0xE0A54A);
        int cols = Math.max(1, (pw - 16) / (TW + 8));
        int y0 = top + 60;
        for (int i = 0; i < files.size() && i < cols * 3; i++) {
            String f = files.get(i);
            int x = left + 12 + (i % cols) * (TW + 8), y = y0 + (i / cols) * (TH + 18);
            addRenderableWidget(new FlatButton(x, y + TH + 1, TW, 14, Component.literal("§f" + WinView.fit(this.font, f, TW - 6)), ItemStack.EMPTY,
                    FlatButton.Style.ACTION, acc, () -> upload(f)));
        }
        int by = top + ph - 26;
        addRenderableWidget(new FlatButton(left + 12, by, 120, 18, Component.literal(Lang.tr("citybuildmenu.upload.folder")),
                new ItemStack(Items.CHEST), FlatButton.Style.ACTION, acc, () -> Util.getPlatform().openFile(BgImage.newsFolder().toFile())));
        addRenderableWidget(new FlatButton(left + pw - 12 - 100, by, 100, 18, Component.literal("§a" + Lang.tr("citybuildmenu.version.ok")),
                new ItemStack(Items.EMERALD), FlatButton.Style.ACTION, acc, this::onClose));
    }

    private void upload(String file) {
        if (progress >= 0) {
            return;
        }
        progress = 0;
        status = Lang.tr("citybuildmenu.upload.busy", 0);
        Path src = BgImage.newsFolder().resolve(file);
        CompletableFuture.runAsync(() -> {
            try {
                NativeImage img = BgImage.load(Files.readAllBytes(src), 960);
                if (img == null) {
                    throw new IllegalStateException("kein Bild");
                }
                Path tmp = Files.createTempFile("steamland-upload", ".png");
                img.writeToFile(tmp);
                img.close();
                byte[] all = Files.readAllBytes(tmp);
                Files.deleteIfExists(tmp);
                int chunk = 30_000, total = (all.length + chunk - 1) / chunk;
                if (total > 70) {
                    throw new IllegalStateException("zu groß");
                }
                String id = UUID.randomUUID().toString().substring(0, 8);
                for (int i = 0; i < total; i++) {
                    int from = i * chunk, to = Math.min(all.length, from + chunk);
                    byte[] part = java.util.Arrays.copyOfRange(all, from, to);
                    int nr = i;
                    Minecraft.getInstance().execute(() -> PacketDistributor.sendToServer(new ImgUpPayload(id, nr, total, part)));
                    progress = (i + 1) * 100 / total;
                    status = Lang.tr("citybuildmenu.upload.busy", progress);
                    Thread.sleep(40); // nicht alles auf einmal
                }
            } catch (Exception e) {
                status = "§c" + e.getMessage();
                progress = -1;
            }
        });
    }

    /** Antwort vom Server: Code in die Zwischenablage. */
    static void uploaded(String ref, String msg) {
        progress = -1;
        if (ref != null && !ref.isEmpty()) {
            Minecraft.getInstance().keyboardHandler.setClipboard(ref);
            status = Lang.tr("citybuildmenu.upload.done", ref.substring(0, Math.min(18, ref.length())) + "…");
        } else {
            status = msg;
        }
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        // in render()
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.renderBackground(g, mx, my, pt);
        Theme t = Theme.c();
        int acc = Theme.accent(0xE0A54A);
        Ui.begin(g, openedAt, this.width / 2, this.height / 2);
        Ui.panel(g, left, top, pw, ph, 26, 0, t, acc);
        g.drawString(this.font, "✎ " + this.title.getString(), left + 10, top + 9, t.tabSelected, !t.light);
        int y = top + 32;
        for (var l : this.font.split(Component.literal(Lang.tr("citybuildmenu.upload.hint")), pw - 24)) {
            g.drawString(this.font, l, left + 12, y, t.muted, false);
            y += 10;
        }
        int cols = Math.max(1, (pw - 16) / (TW + 8));
        int y0 = top + 60;
        for (int i = 0; i < files.size() && i < cols * 3; i++) {
            int x = left + 12 + (i % cols) * (TW + 8), yy = y0 + (i / cols) * (TH + 18);
            Ui.round(g, x, yy, TW, TH, 3, t.btn);
            BgImage.Tex tex = BgImage.get(BgImage.newsFolder(), files.get(i), 220);
            if (tex != null) {
                BgImage.cover(g, tex, x + 1, yy + 1, TW - 2, TH - 2);
            }
        }
        if (files.isEmpty()) {
            g.drawCenteredString(this.font, Lang.tr("citybuildmenu.upload.empty"), left + pw / 2, top + ph / 2 - 4, t.muted);
        }
        super.render(g, mx, my, pt);
        if (!status.isEmpty()) {
            g.drawString(this.font, status, left + 140, top + ph - 21, t.text, false);
        }
        Ui.end(g);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
