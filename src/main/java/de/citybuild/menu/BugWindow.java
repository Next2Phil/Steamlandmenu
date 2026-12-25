package de.citybuild.menu;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.GlUtil;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Arrays;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Fehler melden: macht ein Bild vom Spiel und schickt es mit der Beschreibung, den Mod-Versionen und
 * ein paar Angaben zum Rechner ans Team. Das Bild ist vorher zu sehen und lässt sich weglassen oder neu machen.
 */
public class BugWindow extends Window {
    /** Diese Schlüssel sind zugleich die Texte im Ticket, deshalb deutsch. */
    private static final String[][] KINDS = {{"works", "Etwas geht nicht"}, {"look", "Grafik oder Text falsch"}, {"crash", "Spiel abgestürzt"},
            {"lost", "Etwas verloren"}, {"other", "Sonstiges"}};
    private static final int MAX_TEXT = 500, MAX_IMAGE = 1_400_000, CHUNK = 30_000;

    /** Ticks bis zum Bild (-1 = keins geplant). In den letzten Ticks steht kein Countdown mehr im Bild. */
    private static int countdown = -1;
    private static byte[] image;
    private static BgImage.Tex preview;
    private static int counter;
    private static boolean withImage = true, sending;
    private static int kind;
    private static String text = "";
    private String hint = "";
    private MultiLineEditBox box;

    private BugWindow() {
        super(null, Component.literal(Lang.tr("citybuildmenu.bug.title")));
    }

    /** Vom Server angestoßen: Fenster zu, Bild machen, dann das Formular öffnen. */
    static void start() {
        if (!sending) {
            Minecraft.getInstance().setScreen(null);
            countdown = 4;
        }
    }

    static void clear() {
        countdown = -1;
        image = null;
        sending = false;
        text = "";
    }

    /** Jeden Tick: herunterzählen und das Bild vom zuletzt gezeichneten Spielbild nehmen. */
    static void tick(Minecraft mc) {
        if (countdown < 0) {
            return;
        }
        if (countdown-- == 0) {
            shoot(mc);
        }
    }

    /** Sekunden bis zum neuen Bild, 0 = nichts anzeigen. */
    static int secondsLeft() {
        return countdown > 5 ? (countdown - 5 + 19) / 20 : 0;
    }

    static void renderCountdown(GuiGraphics g) {
        int s = secondsLeft();
        if (s > 0) {
            var font = Minecraft.getInstance().font;
            String msg = Lang.tr("citybuildmenu.bug.countdown", s);
            int w = font.width(msg) + 16, x = (g.guiWidth() - w) / 2;
            g.pose().pushPose();
            g.pose().translate(0, 0, 900);
            Ui.round(g, x, 6, w, 16, 4, 0xD0101018);
            Ui.outside(g, font, msg, x + 8, 10);
            g.pose().popPose();
        }
    }

    private static void shoot(Minecraft mc) {
        NativeImage shot = Screenshot.takeScreenshot(mc.getMainRenderTarget());
        CompletableFuture.supplyAsync(() -> {
            try (shot) {
                byte[] full = shot.asByteArray();
                for (int w : new int[]{960, 800, 640, 480}) {
                    try (NativeImage small = BgImage.load(full, w)) {
                        if (small == null) {
                            return null;
                        }
                        byte[] png = small.asByteArray();
                        if (png.length <= MAX_IMAGE) {
                            return png;
                        }
                    }
                }
            } catch (Exception e) {
                CityBuildMenu.LOGGER.warn("Bild für die Fehler-Meldung nicht erstellt", e);
            }
            return null;
        }).thenAccept(png -> mc.execute(() -> {
            setImage(png);
            if (mc.player != null) {
                mc.setScreen(new BugWindow());
            }
        }));
    }

    private static void setImage(byte[] png) {
        if (preview != null) {
            Minecraft.getInstance().getTextureManager().release(preview.id());
        }
        image = png;
        preview = null;
        if (png != null) {
            try {
                NativeImage img = NativeImage.read(new java.io.ByteArrayInputStream(png)); // nicht read(byte[]): das passt nur für winzige Bilder
                ResourceLocation id = ResourceLocation.fromNamespaceAndPath(CityBuildMenu.MODID, "bug_img_" + counter++);
                Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(img));
                preview = new BgImage.Tex(id, img.getWidth(), img.getHeight(), 0);
            } catch (Exception e) {
                CityBuildMenu.LOGGER.debug("Vorschau nicht lesbar", e);
            }
        }
    }

    @Override
    protected Size size() {
        return Size.M;
    }

    @Override
    protected int wantHeight() {
        return 290;
    }

    @Override
    protected String icon() {
        return "⚠";
    }

    @Override
    protected String path() {
        return Lang.tr("citybuildmenu.help");
    }

    private int imageW() {
        return Math.min(190, bodyWidth() * 2 / 5);
    }

    private int imageH() {
        return imageW() * 9 / 16;
    }

    @Override
    protected void build() {
        int acc = accent(), x = bodyLeft(), y = bodyTop(), w = bodyWidth();
        int bw = (w - 2 * GAP) / 3;
        for (int i = 0; i < KINDS.length; i++) {
            int idx = i;
            addRenderableWidget(new FlatButton(x + (i % 3) * (bw + GAP), y + 12 + (i / 3) * (BTN_H + 3), bw, BTN_H,
                    Component.literal(Lang.tr("citybuildmenu.bug.k." + KINDS[i][0])), ItemStack.EMPTY, FlatButton.Style.ACTION, acc, () -> {
                kind = idx;
                rebuildWidgets();
            }).selected(kind == i));
        }
        int boxTop = y + 12 + 2 * (BTN_H + 3) + 14;
        box = new MultiLineEditBox(this.font, x, boxTop, w - imageW() - 8, bodyBottom() - boxTop - 36,
                Component.literal(Lang.tr("citybuildmenu.bug.hint")), Component.literal("bug"));
        box.setValue(text);
        // Ohne setCharacterLimit: Das würde einen zweiten Zähler unter das Feld malen
        box.setValueListener(v -> {
            if (v.length() > MAX_TEXT) {
                box.setValue(v.substring(0, MAX_TEXT));
            } else {
                text = v;
            }
        });
        addRenderableWidget(box);
        int ix = x + w - imageW(), iy = boxTop + imageH() + 4;
        addRenderableWidget(new FlatButton(ix, iy, imageW(), 16, Component.literal((withImage && image != null ? "§a✔ §f" : "§8✘ §7") + Lang.tr("citybuildmenu.bug.with")),
                ItemStack.EMPTY, FlatButton.Style.ACTION, acc, () -> {
            withImage = !withImage;
            rebuildWidgets();
        }));
        addRenderableWidget(new FlatButton(ix, iy + 19, imageW(), 16, Component.literal(Lang.tr("citybuildmenu.bug.again")), ItemStack.EMPTY,
                FlatButton.Style.ACTION, acc, () -> {
            Minecraft.getInstance().setScreen(null);
            countdown = 5 + 5 * 20;
        }).tip(Lang.tr("citybuildmenu.bug.again.tip")));
        footCancel(this::onClose);
        FlatButton send = footMain(Lang.tr(sending ? "citybuildmenu.bug.sending" : "citybuildmenu.bug.send"), this::send);
        send.active = !sending;
        setInitialFocus(box);
    }

    private void send() {
        if (text.trim().length() < 5) {
            hint = "§c" + Lang.tr("citybuildmenu.bug.short");
            return;
        }
        var conn = Minecraft.getInstance().getConnection();
        if (sending || conn == null || !conn.hasChannel(BugPayload.TYPE)) {
            return;
        }
        sending = true;
        String data = report();
        byte[] png = withImage && conn.hasChannel(ImgUpPayload.TYPE) ? image : null;
        Minecraft mc = Minecraft.getInstance();
        CompletableFuture.runAsync(() -> {
            try {
                if (png != null) {
                    String id = "bug-" + UUID.randomUUID().toString().substring(0, 8);
                    int total = (png.length + CHUNK - 1) / CHUNK;
                    for (int i = 0; i < total; i++) {
                        ImgUpPayload part = new ImgUpPayload(id, i, total, Arrays.copyOfRange(png, i * CHUNK, Math.min(png.length, (i + 1) * CHUNK)));
                        mc.execute(() -> {
                            if (mc.getConnection() != null) {
                                PacketDistributor.sendToServer(part);
                            }
                        });
                        Thread.sleep(40); // nicht alles auf einmal
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                mc.execute(() -> {
                    if (mc.getConnection() != null) {
                        PacketDistributor.sendToServer(new BugPayload(data));
                        clear();
                        setImage(null);
                    }
                });
            }
        });
        onClose();
    }

    private static String report() {
        JsonObject o = new JsonObject();
        o.addProperty("text", text.trim());
        o.addProperty("what", KINDS[kind][1]);
        Minecraft mc = Minecraft.getInstance();
        String pc = System.getProperty("os.name", "?") + ", " + GlUtil.getRenderer() + ", " + Runtime.getRuntime().maxMemory() / 1_048_576L + " MB, "
                + mc.getWindow().getWidth() + "×" + mc.getWindow().getHeight() + ", GUI " + (int) mc.getWindow().getGuiScale() + ", " + mc.getFps() + " FPS";
        o.addProperty("pc", pc.length() > 160 ? pc.substring(0, 160) : pc);
        JsonObject mods = new JsonObject();
        ModList.get().getMods().forEach(i -> mods.addProperty(i.getModId(), CityBuildMenu.versionOf(i)));
        o.add("mods", mods);
        String s = o.toString();
        if (s.length() > BugPayload.MAX - 500) {
            o.remove("mods"); // lieber ohne Mod-Liste als gar nicht
            s = o.toString();
        }
        return s;
    }

    @Override
    protected void renderBody(GuiGraphics g, int mx, int my, float pt) {
        Theme t = Theme.c();
        int x = bodyLeft(), y = bodyTop(), w = bodyWidth();
        Ui.draw(g, this.font, Lang.tr("citybuildmenu.bug.what"), x, y, t.muted, false);
        int boxTop = y + 12 + 2 * (BTN_H + 3) + 14;
        Ui.draw(g, this.font, Lang.tr("citybuildmenu.bug.text"), x, boxTop - 11, t.muted, false);
        String count = text.length() + "/" + MAX_TEXT;
        Ui.draw(g, this.font, count, x + w - imageW() - 8 - this.font.width(count), boxTop - 11, t.muted, false);
        int ix = x + w - imageW();
        Ui.round(g, ix, boxTop, imageW(), imageH(), 2, t.btn);
        if (withImage && preview != null) {
            BgImage.cover(g, preview, ix + 1, boxTop + 1, imageW() - 2, imageH() - 2);
        } else {
            Ui.center(g, this.font, Lang.tr("citybuildmenu.bug.noimage"), ix + imageW() / 2, boxTop + imageH() / 2 - 4, t.muted);
        }
        int ly = bodyBottom() - 31;
        for (var l : this.font.split(Component.literal(Theme.adapt(hint.isEmpty() ? "§7" + Lang.tr("citybuildmenu.bug.info") : hint)), w - imageW() - 8)) {
            if (ly < bodyBottom()) {
                Ui.draw(g, this.font, l, x, ly, t.muted, false);
            }
            ly += 10;
        }
    }
}
