package de.citybuild.menu;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Arrays;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** Kamera fürs Bautagebuch: zählt kurz herunter, macht ein Bild ohne Anzeigen und schickt es an den Server. */
final class Camera {
    private Camera() {
    }

    private static final int CHUNK = 30_000, MAX_IMAGE = 1_400_000;
    /** Ticks bis zum Bild, -1 = keins. */
    private static int countdown = -1;
    /** Gezeichnete Bilder, seit Hand und Blockrahmen ausgeblendet sind. -1 = nicht ausgeblendet. */
    private static int frames = -1;
    private static boolean wasHidden;

    static void start() {
        Minecraft.getInstance().setScreen(null);
        countdown = 3 * 20 - 1;
    }

    static void clear() {
        if (frames >= 0) {
            Minecraft.getInstance().options.hideGui = wasHidden;
        }
        countdown = frames = -1;
    }

    static void tick(Minecraft mc) {
        if ((countdown >= 0 || frames >= 0) && mc.screen != null) {
            // Ein offenes Fenster wäre mit auf dem Bild
            clear();
            if (mc.player != null) {
                mc.player.displayClientMessage(Component.literal("§7" + Lang.tr("citybuildmenu.diary.cancelled")), false);
            }
            return;
        }
        if (countdown >= 0 && --countdown < 0) {
            wasHidden = mc.options.hideGui;
            mc.options.hideGui = true;
            frames = 0;
        }
    }

    /** Die Welt ist fertig gezeichnet, Hand und Anzeigen (auch die anderer Mods) kommen erst danach. */
    static void world(Minecraft mc) {
        if (frames >= 0 && ++frames >= 2) {
            frames = -1;
            shoot(mc);
            mc.options.hideGui = wasHidden;
        }
    }

    static void render(GuiGraphics g) {
        if (countdown < 0) {
            return;
        }
        var font = Minecraft.getInstance().font;
        String msg = Lang.tr("citybuildmenu.diary.countdown", countdown / 20 + 1);
        int w = font.width(msg) + 16, x = (g.guiWidth() - w) / 2;
        g.pose().pushPose();
        g.pose().translate(0, 0, 900);
        Ui.round(g, x, 6, w, 16, 4, 0xD0101018);
        Ui.outside(g, font, msg, x + 8, 10);
        g.pose().popPose();
    }

    private static void shoot(Minecraft mc) {
        NativeImage shot = Screenshot.takeScreenshot(mc.getMainRenderTarget());
        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.6f));
        CompletableFuture.supplyAsync(() -> {
            try (shot) {
                byte[] full = shot.asByteArray();
                for (int w : new int[]{640, 480, 360}) {
                    try (NativeImage small = BgImage.load(full, w)) {
                        if (small == null) {
                            return null;
                        }
                        // Feinste Farbstufen weglassen: sieht gleich aus, spart aber viel Platz
                        for (int y = 0; y < small.getHeight(); y++) {
                            for (int x = 0; x < small.getWidth(); x++) {
                                small.setPixelRGBA(x, y, small.getPixelRGBA(x, y) & 0xFFF8F8F8 | 0xFF000000);
                            }
                        }
                        byte[] png = small.asByteArray();
                        if (png.length <= MAX_IMAGE) {
                            return png;
                        }
                    }
                }
            } catch (Exception e) {
                CityBuildMenu.LOGGER.warn("Bild fürs Bautagebuch nicht erstellt", e);
            }
            return null;
        }).thenAccept(png -> {
            if (png == null) {
                mc.execute(() -> {
                    if (mc.player != null) {
                        mc.player.displayClientMessage(Component.literal("§c" + Lang.tr("citybuildmenu.diary.failed")), false);
                    }
                });
                return;
            }
            send(mc, png);
        });
    }

    private static void send(Minecraft mc, byte[] png) {
        String id = "tag-" + UUID.randomUUID().toString().substring(0, 8);
        int total = (png.length + CHUNK - 1) / CHUNK;
        try {
            for (int i = 0; i < total; i++) {
                ImgUpPayload part = new ImgUpPayload(id, i, total, Arrays.copyOfRange(png, i * CHUNK, Math.min(png.length, (i + 1) * CHUNK)));
                mc.execute(() -> {
                    if (mc.getConnection() != null && mc.getConnection().hasChannel(ImgUpPayload.TYPE)) {
                        PacketDistributor.sendToServer(part);
                    }
                });
                Thread.sleep(40); // nicht alles auf einmal
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
