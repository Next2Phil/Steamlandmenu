package de.citybuild.menu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Eigene Klänge für Geld, Aufstieg, Quest, Post und Ankunft. Jeder lässt sich einzeln abschalten. */
final class Sounds {
    private Sounds() {
    }

    /** Alle Klänge mit dem Symbol für das Einstellungs-Fenster. */
    static final List<String[]> ALL = List.of(new String[]{"money", "numismatics:cog"}, new String[]{"level", "minecraft:experience_bottle"},
            new String[]{"quest", "ftbquests:book"}, new String[]{"post", "minecraft:chest"}, new String[]{"arrive", "minecraft:compass"},
            new String[]{"voice", "minecraft:villager_spawn_egg"});

    private static final Map<String, Long> LAST = new HashMap<>();

    static boolean on(String id) {
        return !Theme.settings().soundsOff.contains(id);
    }

    /** Vom Spiel ausgelöst: beachtet die Schalter und spielt denselben Klang nicht mehrmals kurz hintereinander. */
    static void play(String id) {
        String group = id.startsWith("voice_") ? "voice" : id; // alle Figuren teilen sich einen Schalter
        if (!on(group) || ALL.stream().noneMatch(s -> s[0].equals(group))) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - LAST.getOrDefault(id, 0L) < 900) {
            return;
        }
        LAST.put(id, now);
        preview(id);
    }

    /** Anhören im Einstellungs-Fenster: auch wenn der Klang ausgeschaltet ist. */
    static void preview(String name) {
        String id = name.equals("voice") ? "voice_ada" : name;
        float vol = Math.max(0, Math.min(100, Theme.settings().soundVolume)) / 100f;
        if (vol > 0) {
            Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(ResourceLocation.fromNamespaceAndPath(CityBuildMenu.MODID, id),
                    SoundSource.MASTER, vol, 1f, SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true));
        }
    }
}
