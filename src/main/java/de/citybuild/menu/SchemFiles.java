package de.citybuild.menu;

import net.neoforged.fml.loading.FMLPaths;

import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Legt Baupläne vom Server unter .minecraft/schematics/ ab. Create braucht die Datei dort,
 * damit man den Bauplan beim Platzieren als Vorschau sieht.
 */
final class SchemFiles {
    private SchemFiles() {
    }

    private static final int MAX = 16 * 1024 * 1024;
    private static String name = "";
    private static int next;
    private static ByteArrayOutputStream buf;

    static void receive(String n, int part, int total, byte[] data) {
        // nur unsere eigenen Dateinamen – nichts anderes darf geschrieben werden
        if (n == null || !n.matches("steamland_(bauplan|boerse)_[0-9]{1,12}\\.nbt") || total <= 0 || total > 80 || data == null) {
            return;
        }
        if (part == 0) {
            name = n;
            next = 0;
            buf = new ByteArrayOutputStream();
        }
        if (buf == null || !n.equals(name) || part != next) {
            buf = null;
            return;
        }
        buf.write(data, 0, data.length);
        if (buf.size() > MAX) {
            buf = null;
            return;
        }
        next++;
        if (next < total) {
            return;
        }
        try {
            Path dir = FMLPaths.GAMEDIR.get().resolve("schematics");
            Files.createDirectories(dir);
            Files.write(dir.resolve(n), buf.toByteArray());
        } catch (Exception e) {
            CityBuildMenu.LOGGER.warn("Bauplan konnte nicht gespeichert werden", e);
        }
        buf = null;
    }
}
