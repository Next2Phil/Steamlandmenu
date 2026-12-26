package de.citybuild.menu;

import net.minecraft.client.CloudStatus;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.ParticleStatus;
import net.minecraft.network.chat.Component;

import java.util.Map;

/**
 * Leistungs-Profile: stellt die Grafik mit einem Klick passend zum PC ein.
 * Die eigenen Werte von vorher werden gemerkt und lassen sich jederzeit zurückholen.
 */
final class Perf {
    static final String[] PROFILES = {"schwach", "mittel", "stark"};

    record Profile(int distance, int simulation, GraphicsStatus graphics, CloudStatus clouds, ParticleStatus particles,
                   boolean shadows, double entities, int blend, boolean animations) {
    }

    private Perf() {
    }

    static Profile of(String name) {
        return switch (name) {
            case "schwach" -> new Profile(6, 5, GraphicsStatus.FAST, CloudStatus.OFF, ParticleStatus.MINIMAL, false, 0.5, 0, false);
            case "mittel" -> new Profile(10, 6, GraphicsStatus.FAST, CloudStatus.FAST, ParticleStatus.DECREASED, false, 0.75, 1, true);
            default -> new Profile(16, 10, GraphicsStatus.FANCY, CloudStatus.FANCY, ParticleStatus.ALL, true, 1.0, 2, true);
        };
    }

    static void apply(String name) {
        Theme.Settings st = Theme.settings();
        if (st.perfBackup.isEmpty()) {
            backup(st.perfBackup);
        }
        Profile p = of(name);
        set(p.distance, p.simulation, p.graphics, p.clouds, p.particles, p.shadows, p.entities, p.blend);
        st.uiAnim = p.animations;
        st.hudAnim = p.animations;
        st.perfProfile = name;
        Theme.save();
        distantHorizons();
    }

    private static void backup(Map<String, String> m) {
        Options o = Minecraft.getInstance().options;
        m.put("distance", String.valueOf(o.renderDistance().get()));
        m.put("simulation", String.valueOf(o.simulationDistance().get()));
        m.put("graphics", o.graphicsMode().get().name());
        m.put("clouds", o.cloudStatus().get().name());
        m.put("particles", o.particles().get().name());
        m.put("shadows", String.valueOf(o.entityShadows().get()));
        m.put("entities", String.valueOf(o.entityDistanceScaling().get()));
        m.put("blend", String.valueOf(o.biomeBlendRadius().get()));
        m.put("uiAnim", String.valueOf(Theme.settings().uiAnim));
        m.put("hudAnim", String.valueOf(Theme.settings().hudAnim));
    }

    /** Eigene Werte von vor dem ersten Profil zurückholen. */
    static void restore() {
        Theme.Settings st = Theme.settings();
        Map<String, String> m = st.perfBackup;
        if (m.isEmpty()) {
            return;
        }
        try {
            set(Integer.parseInt(m.get("distance")), Integer.parseInt(m.get("simulation")), GraphicsStatus.valueOf(m.get("graphics")),
                    CloudStatus.valueOf(m.get("clouds")), ParticleStatus.valueOf(m.get("particles")), Boolean.parseBoolean(m.get("shadows")),
                    Double.parseDouble(m.get("entities")), Integer.parseInt(m.get("blend")));
            st.uiAnim = Boolean.parseBoolean(m.get("uiAnim"));
            st.hudAnim = Boolean.parseBoolean(m.get("hudAnim"));
        } catch (RuntimeException e) {
            CityBuildMenu.LOGGER.warn("Alte Grafikwerte unlesbar", e);
        }
        m.clear();
        st.perfProfile = "";
        Theme.save();
        distantHorizons();
    }

    private static void set(int distance, int simulation, GraphicsStatus graphics, CloudStatus clouds, ParticleStatus particles,
                            boolean shadows, double entities, int blend) {
        Minecraft mc = Minecraft.getInstance();
        Options o = mc.options;
        o.renderDistance().set(distance);
        o.simulationDistance().set(simulation);
        o.graphicsMode().set(graphics);
        o.cloudStatus().set(clouds);
        o.particles().set(particles);
        o.entityShadows().set(shadows);
        o.entityDistanceScaling().set(entities);
        o.biomeBlendRadius().set(blend);
        o.save();
        o.broadcastOptions();
        if (mc.level != null) {
            mc.levelRenderer.allChanged();
        }
    }

    static boolean hasDistantHorizons() {
        return net.neoforged.fml.ModList.get().isLoaded("distanthorizons");
    }

    /**
     * Distant Horizons (falls installiert) mitziehen: schwach = aus, mittel = 64 Chunks, stark = eigene Einstellung des Spielers.
     * Die Werte gelten nur bis zum Beenden des Spiels, deshalb wird das bei jedem Beitreten aufgerufen.
     */
    static void distantHorizons() {
        if (!hasDistantHorizons()) {
            return;
        }
        String profile = Theme.settings().perfProfile;
        try {
            Object configs = Class.forName("com.seibel.distanthorizons.api.DhApi$Delayed").getField("configs").get(null);
            if (configs == null) {
                return;
            }
            Object graphics = Class.forName("com.seibel.distanthorizons.api.interfaces.config.IDhApiConfig").getMethod("graphics").invoke(configs);
            Class<?> type = Class.forName("com.seibel.distanthorizons.api.interfaces.config.client.IDhApiGraphicsConfig");
            value(type.getMethod("renderingEnabled").invoke(graphics), "schwach".equals(profile) ? Boolean.FALSE : null);
            value(type.getMethod("chunkRenderDistance").invoke(graphics), "mittel".equals(profile) ? Integer.valueOf(64) : null);
        } catch (ReflectiveOperationException | LinkageError e) {
            CityBuildMenu.LOGGER.debug("Distant Horizons nicht angepasst", e);
        }
    }

    private static void value(Object config, Object v) throws ReflectiveOperationException {
        Class<?> type = Class.forName("com.seibel.distanthorizons.api.interfaces.config.IDhApiConfigValue");
        if (v == null) {
            type.getMethod("clearValue").invoke(config);
        } else {
            type.getMethod("setValue", Object.class).invoke(config, v);
        }
    }

    // ---- Tipp bei niedriger Bildrate ---------------------------------------------------------------

    private static int slow;

    /** Einmal pro Sekunde im Spiel: läuft es zwei Minuten lang unter 30 Bildern, gibt es einmalig einen Tipp. */
    static void second(Minecraft mc) {
        Theme.Settings st = Theme.settings();
        if (st.perfHint || !st.perfProfile.isEmpty() || mc.screen != null || !mc.isWindowActive()) {
            return;
        }
        int limit = mc.options.framerateLimit().get();
        slow = mc.getFps() < Math.min(30, limit - 5) ? slow + 1 : 0;
        if (slow >= 120) {
            st.perfHint = true;
            Theme.save();
            mc.gui.getChat().addMessage(Component.literal(Lang.tr("citybuildmenu.perf.hint", CityBuildMenu.keyName())));
        }
    }
}
