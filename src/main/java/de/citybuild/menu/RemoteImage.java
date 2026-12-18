package de.citybuild.menu;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Bilder aus den Neuigkeiten (https, PNG/JPG). Lädt im Hintergrund, hält sie bis zum Spielende im Speicher.
 * Bis das Bild da ist, liefert get() null – der Aufrufer zeigt solange einen Platzhalter.
 */
public final class RemoteImage {
    private RemoteImage() {
    }

    private static final int MAX_BYTES = 6 * 1024 * 1024;
    private static final Map<String, BgImage.Tex> DONE = new ConcurrentHashMap<>();
    private static final Map<String, Boolean> BUSY = new ConcurrentHashMap<>();
    private static final Map<String, Boolean> FAILED = new ConcurrentHashMap<>();
    private static HttpClient client;
    private static int counter;

    public static boolean failed(String url) {
        return FAILED.containsKey(url);
    }

    public static BgImage.Tex get(String url) {
        if (url == null || !url.startsWith("https://")) {
            return null;
        }
        BgImage.Tex t = DONE.get(url);
        if (t != null || FAILED.containsKey(url) || BUSY.putIfAbsent(url, true) != null) {
            return t;
        }
        CompletableFuture.runAsync(() -> {
            try {
                if (client == null) {
                    client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).followRedirects(HttpClient.Redirect.NORMAL).build();
                }
                HttpRequest req = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(15))
                        .header("User-Agent", "Steamland-Menu").GET().build();
                HttpResponse<InputStream> res = client.send(req, HttpResponse.BodyHandlers.ofInputStream());
                if (res.statusCode() != 200) {
                    throw new IllegalStateException("HTTP " + res.statusCode());
                }
                byte[] data;
                try (InputStream in = res.body()) {
                    ByteArrayOutputStream out = new ByteArrayOutputStream();
                    byte[] buf = new byte[16384];
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        out.write(buf, 0, n);
                        if (out.size() > MAX_BYTES) {
                            throw new IllegalStateException("Bild zu groß");
                        }
                    }
                    data = out.toByteArray();
                }
                NativeImage img = BgImage.load(data, 1024);
                if (img == null) {
                    throw new IllegalStateException("kein PNG/JPG");
                }
                Minecraft.getInstance().execute(() -> {
                    ResourceLocation id = ResourceLocation.fromNamespaceAndPath("citybuildmenu", "news_img_" + (counter++));
                    Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(img));
                    DONE.put(url, new BgImage.Tex(id, img.getWidth(), img.getHeight(), 0));
                    BUSY.remove(url);
                });
            } catch (Exception e) {
                CityBuildMenu.LOGGER.warn("News-Bild {} nicht geladen: {}", url, e.toString());
                FAILED.put(url, true);
                BUSY.remove(url);
            }
        });
        return null;
    }
}
