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
public class UploadScreen extends Window {
    private List<String> files;
    private static String status = "";
    private static int progress = -1;
    private static final int TW = 104, TH = 58;

    public UploadScreen(Screen parent) {
        super(parent, Component.literal(Lang.tr("citybuildmenu.upload.title")));
    }

    @Override
    protected Size size() {
        return Size.M;
    }

    @Override
    protected int wantHeight() {
        return 300;
    }

    @Override
    protected String icon() {
        return "✎";
    }

    @Override
    protected String path() {
        return Lang.tr("citybuildmenu.news.title");
    }

    private int cols() {
        return Math.max(1, (bodyWidth() + 8) / (TW + 8));
    }

    private int gridX(int i) {
        int c = cols(), total = c * TW + (c - 1) * 8;
        return bodyLeft() + (bodyWidth() - total) / 2 + (i % c) * (TW + 8);
    }

    private int gridY(int i) {
        return bodyTop() + 26 + (i / cols()) * (TH + 18);
    }

    @Override
    protected void build() {
        files = BgImage.files(BgImage.newsFolder());
        int acc = accent();
        int rows = Math.max(1, (bodyBottom() - bodyTop() - 26) / (TH + 18));
        for (int i = 0; i < files.size() && i < cols() * rows; i++) {
            String f = files.get(i);
            addRenderableWidget(new FlatButton(gridX(i), gridY(i) + TH + 1, TW, 14, Component.literal("§f" + WinView.fit(this.font, f, TW - 6)), ItemStack.EMPTY,
                    FlatButton.Style.ACTION, acc, () -> upload(f)));
        }
        footButton(Lang.tr("citybuildmenu.upload.folder"), new ItemStack(Items.CHEST), () -> Util.getPlatform().openFile(BgImage.newsFolder().toFile()));
        footMain(Lang.tr("citybuildmenu.version.ok"), this::onClose);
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
    protected void renderBody(GuiGraphics g, int mx, int my, float pt) {
        Theme t = Theme.c();
        int y = bodyTop();
        for (var l : this.font.split(Component.literal(Lang.tr("citybuildmenu.upload.hint")), bodyWidth())) {
            g.drawString(this.font, l, bodyLeft(), y, t.muted, false);
            y += 10;
        }
        int rows = Math.max(1, (bodyBottom() - bodyTop() - 26) / (TH + 18));
        for (int i = 0; i < files.size() && i < cols() * rows; i++) {
            int x = gridX(i), yy = gridY(i);
            Ui.round(g, x, yy, TW, TH, 3, t.btn);
            BgImage.Tex tex = BgImage.get(BgImage.newsFolder(), files.get(i), 220);
            if (tex != null) {
                BgImage.cover(g, tex, x + 1, yy + 1, TW - 2, TH - 2);
            }
        }
        if (files.isEmpty()) {
            g.drawCenteredString(this.font, Lang.tr("citybuildmenu.upload.empty"), left + panelW / 2, top + panelH / 2 - 4, t.muted);
        }
    }

    @Override
    protected void renderOver(GuiGraphics g, int mx, int my, float pt) {
        if (!status.isEmpty()) {
            g.drawString(this.font, Theme.adapt(status), left + 8, top + panelH + 4, Theme.c().text, true);
        }
    }
}
