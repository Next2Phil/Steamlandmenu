package de.citybuild.menu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.neoforged.fml.loading.FMLPaths;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Merkt sich, auf welchen Servern das Einführungs-Menü schon automatisch gezeigt wurde. */
public final class MenuState {
    private MenuState() {
    }

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve("citybuild-menu-state.properties");
    }

    public static String currentServerKey() {
        ServerData data = Minecraft.getInstance().getCurrentServer();
        return data != null && data.ip != null ? data.ip : "singleplayer";
    }

    private static Properties read() {
        Properties p = new Properties();
        Path f = file();
        if (Files.exists(f)) {
            try (Reader r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
                p.load(r);
            } catch (Exception e) {
                CityBuildMenu.LOGGER.warn("Konnte {} nicht lesen", f, e);
            }
        }
        return p;
    }

    public static boolean wasShown(String server) {
        return read().containsKey("shown." + server.replace(':', '_'));
    }

    public static void markShown(String server) {
        Properties p = read();
        p.setProperty("shown." + server.replace(':', '_'), "true");
        try (Writer w = Files.newBufferedWriter(file(), StandardCharsets.UTF_8)) {
            p.store(w, "CityBuild Menu - Einführung bereits gezeigt");
        } catch (Exception e) {
            CityBuildMenu.LOGGER.warn("Konnte {} nicht speichern", file(), e);
        }
    }
}
