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

    // Bilder, die das Team im Spiel hochgeladen hat ("steamland:<hash>") – kommen in Stücken vom Server
    private static final Map<String, java.io.ByteArrayOutputStream> PARTS = new ConcurrentHashMap<>();

    static void receive(String hash, int part, int total, byte[] data) {
        String url = "steamland:" + hash;
        if (total <= 0) {
            FAILED.put(url, true);
            BUSY.remove(url);
            return;
        }
        java.io.ByteArrayOutputStream buf = part == 0 ? new java.io.ByteArrayOutputStream() : PARTS.get(hash);
        if (buf == null) {
            return;
        }
        buf.write(data, 0, data.length);
        if (part + 1 < total) {
            PARTS.put(hash, buf);
            return;
        }
        PARTS.remove(hash);
        byte[] all = buf.toByteArray();
        CompletableFuture.runAsync(() -> decode(url, all));
    }

    private static void decode(String url, byte[] data) {
        try {
            NativeImage img = BgImage.load(data, 1024);
            if (img == null) {
                throw new IllegalStateException("kein Bild");
            }
            Minecraft.getInstance().execute(() -> {
                ResourceLocation id = ResourceLocation.fromNamespaceAndPath("citybuildmenu", "news_img_" + (counter++));
                Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(img));
                DONE.put(url, new BgImage.Tex(id, img.getWidth(), img.getHeight(), 0));
                BUSY.remove(url);
            });
        } catch (Exception e) {
            FAILED.put(url, true);
            BUSY.remove(url);
        }
    }

    public static BgImage.Tex get(String url) {
        if (url != null && url.matches("steamland:[0-9a-f]{40}")) {
            BgImage.Tex t = DONE.get(url);
            if (t == null && !FAILED.containsKey(url) && BUSY.putIfAbsent(url, true) == null) {
                var conn = Minecraft.getInstance().getConnection();
                if (conn != null && conn.hasChannel(ImgReqPayload.TYPE)) {
                    net.neoforged.neoforge.network.PacketDistributor.sendToServer(new ImgReqPayload(url.substring(10)));
                } else {
                    FAILED.put(url, true);
                }
            }
            return t;
        }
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
