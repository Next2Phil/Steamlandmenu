package de.citybuild.menu;

import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;

/** Live-Werte vom Steamland-Server für die Übersichtsseiten (Kontostand, Grundstück, Beruf …). */
final class Live {
    private static final Map<String, String> VALUES = new HashMap<>();
    private static long requestedAt;

    private Live() {
    }

    static String get(String key) {
        return key == null || key.isBlank() ? "" : VALUES.getOrDefault(key, "");
    }

    /** Beim Öffnen des Menüs neu anfragen (höchstens alle 2 Sekunden). */
    static void request() {
        Minecraft mc = Minecraft.getInstance();
        long now = System.currentTimeMillis();
        if (mc.getConnection() == null || now - requestedAt < 2000 || !mc.getConnection().hasChannel(DashPayload.TYPE)) {
            return;
        }
        requestedAt = now;
        PacketDistributor.sendToServer(new DashPayload(""));
    }

    static void read(JsonObject o) {
        if (!o.has("values") || !o.get("values").isJsonObject()) {
            return;
        }
        VALUES.clear();
        for (var e : o.getAsJsonObject("values").entrySet()) {
            VALUES.put(e.getKey(), e.getValue().getAsString());
        }
        if (Minecraft.getInstance().screen instanceof MenuScreen m) {
            m.liveUpdated();
        }
    }

    static void clear() {
        VALUES.clear();
        requestedAt = 0;
    }
}
