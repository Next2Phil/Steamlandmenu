package de.citybuild.menu;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.loading.FMLPaths;

import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Eigener Menü-Hintergrund (für Unterstützer): Bilder aus config/steamland/hintergruende (PNG oder JPG).
 * Geladen wird über stb_image (kann auch JPG), große Fotos werden verkleinert.
 */
public final class BgImage {
    private BgImage() {
    }

    record Tex(ResourceLocation id, int w, int h, long mtime) {
    }

    private static final Map<String, Tex> CACHE = new HashMap<>();
    private static int counter;

    public static Path folder() {
        Path p = FMLPaths.CONFIGDIR.get().resolve("steamland").resolve("hintergruende");
        try {
            Files.createDirectories(p);
        } catch (Exception ignored) {
            // dann eben nicht
        }
        return p;
    }

    public static List<String> files() {
        List<String> l = new ArrayList<>();
        try (Stream<Path> s = Files.list(folder())) {
            s.filter(Files::isRegularFile).map(p -> p.getFileName().toString())
                    .filter(n -> n.toLowerCase(Locale.ROOT).matches(".*\\.(png|jpe?g)$")).sorted().forEach(l::add);
        } catch (Exception ignored) {
            // leer
        }
        return l;
    }

    /** Darf der Spieler einen eigenen Hintergrund nutzen? (Unterstützer, Ordensschwestern, Team) */
    public static boolean allowed() {
        return Theme.hasPerk("supporter") || Theme.hasPerk("team");
    }

    /** Textur für eine Datei (maxW = Verkleinerung, z. B. 1600 fürs Menü, 160 für Vorschauen). */
    static Tex get(String file, int maxW) {
        return get(folder(), file, maxW);
    }

    /** Ordner für Bilder, die das Team für Neuigkeiten hochlädt. */
    public static Path newsFolder() {
        Path p = FMLPaths.CONFIGDIR.get().resolve("steamland").resolve("news-bilder");
        try {
            Files.createDirectories(p);
        } catch (Exception ignored) {
            // dann eben nicht
        }
        return p;
    }

    static List<String> files(Path dir) {
        List<String> l = new ArrayList<>();
        try (Stream<Path> s = Files.list(dir)) {
            s.filter(Files::isRegularFile).map(x -> x.getFileName().toString())
                    .filter(n -> n.toLowerCase(Locale.ROOT).matches(".*\\.(png|jpe?g)$")).sorted().forEach(l::add);
        } catch (Exception ignored) {
            // leer
        }
        return l;
    }

    static Tex get(Path dir, String file, int maxW) {
        if (file == null || file.isBlank()) {
            return null;
        }
        Path p = dir.resolve(file);
        String key = dir.getFileName() + "/" + file + "@" + maxW;
        long mt;
        try {
            mt = Files.getLastModifiedTime(p).toMillis();
        } catch (Exception e) {
            return null;
        }
        Tex t = CACHE.get(key);
        if (t != null && t.mtime() == mt) {
            return t;
        }
        if (t != null) {
            Minecraft.getInstance().getTextureManager().release(t.id());
            CACHE.remove(key);
        }
        try {
            NativeImage img = load(Files.readAllBytes(p), maxW);
            if (img == null) {
                return null;
            }
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath("citybuildmenu", "custom_bg_" + (counter++));
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(img));
            Tex nt = new Tex(id, img.getWidth(), img.getHeight(), mt);
            CACHE.put(key, nt);
            return nt;
        } catch (Exception e) {
            CityBuildMenu.LOGGER.warn("Hintergrund {} nicht lesbar: {}", file, e.toString());
            return null;
        }
    }

    /** PNG/JPG dekodieren (stb_image per Reflection) und auf höchstens maxW Breite verkleinern. */
    static NativeImage load(byte[] data, int maxW) throws Exception {
        Class<?> stb = Class.forName("org.lwjgl.stb.STBImage");
        Method loadM = stb.getMethod("stbi_load_from_memory", ByteBuffer.class, IntBuffer.class, IntBuffer.class, IntBuffer.class, int.class);
        Method free = stb.getMethod("stbi_image_free", ByteBuffer.class);
        ByteBuffer in = ByteBuffer.allocateDirect(data.length).put(data);
        in.flip();
        IntBuffer w = ByteBuffer.allocateDirect(4).order(ByteOrder.nativeOrder()).asIntBuffer();
        IntBuffer h = ByteBuffer.allocateDirect(4).order(ByteOrder.nativeOrder()).asIntBuffer();
        IntBuffer c = ByteBuffer.allocateDirect(4).order(ByteOrder.nativeOrder()).asIntBuffer();
        // Schutz vor "Bild-Bomben": riesige Maße erst gar nicht entpacken (max. 8192 × 8192)
        Method info = stb.getMethod("stbi_info_from_memory", ByteBuffer.class, IntBuffer.class, IntBuffer.class, IntBuffer.class);
        Object ok = info.invoke(null, in, w, h, c);
        if (!Boolean.TRUE.equals(ok) || w.get(0) <= 0 || h.get(0) <= 0 || w.get(0) > 8192 || h.get(0) > 8192) {
            return null;
        }
        ByteBuffer px = (ByteBuffer) loadM.invoke(null, in, w, h, c, 4);
        if (px == null) {
            return null;
        }
        try {
            int sw = w.get(0), sh = h.get(0);
            int step = 1;
            while (sw / step > maxW) {
                step++;
            }
            int dw = Math.max(1, sw / step), dh = Math.max(1, sh / step);
            NativeImage out = new NativeImage(dw, dh, false);
            for (int y = 0; y < dh; y++) {
                for (int x = 0; x < dw; x++) {
                    // Mittelwert über step×step Pixel, damit Verkleinern nicht flimmert
                    int r = 0, g = 0, b = 0, n = 0;
                    for (int yy = y * step; yy < (y + 1) * step && yy < sh; yy++) {
                        for (int xx = x * step; xx < (x + 1) * step && xx < sw; xx++) {
                            int i = (yy * sw + xx) * 4;
                            r += px.get(i) & 255;
                            g += px.get(i + 1) & 255;
                            b += px.get(i + 2) & 255;
                            n++;
                        }
                    }
                    r /= n;
                    g /= n;
                    b /= n;
                    out.setPixelRGBA(x, y, 0xFF000000 | (b << 16) | (g << 8) | r); // ABGR
                }
            }
            return out;
        } finally {
            free.invoke(null, px);
        }
    }

    /** Bild so zeichnen, dass es den Bereich füllt (Mitte bleibt, Ränder werden abgeschnitten). */
    static void cover(GuiGraphics g, Tex t, int x, int y, int w, int h) {
        float scale = Math.max(w / (float) t.w(), h / (float) t.h());
        int uw = Math.round(w / scale), uh = Math.round(h / scale);
        int u = (t.w() - uw) / 2, v = (t.h() - uh) / 2;
        g.blit(t.id(), x, y, w, h, u, v, uw, uh, t.w(), t.h());
    }

    /** Für Ui.panel: eigener Hintergrund im Fenster, abgedunkelt nach Einstellung. */
    static void drawPanelBg(GuiGraphics g, int x, int y, int w, int h, Theme t) {
        Theme.Settings st = Theme.settings();
        if (st.bgImage == null || st.bgImage.isBlank() || !allowed()) {
            return;
        }
        Tex tex = get(st.bgImage, 1600);
        if (tex == null) {
            return;
        }
        cover(g, tex, x + 1, y + 1, w - 2, h - 2);
        int dim = Math.max(0, Math.min(95, st.bgDim));
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, ((dim * 255 / 100) << 24) | (t.panel & 0xFFFFFF));
    }
}
