package de.citybuild.menu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;

/** Sprachauswahl: Deutsch, wenn das Spiel auf eine deutsche Sprache gestellt ist, sonst Englisch. */
public final class Lang {
    private Lang() {
    }

    public static String code() {
        try {
            String c = Minecraft.getInstance().getLanguageManager().getSelected();
            return c == null ? "en_us" : c;
        } catch (Exception e) {
            return "en_us";
        }
    }

    public static boolean german() {
        String c = code().toLowerCase();
        return c.startsWith("de_") || c.equals("bar") || c.equals("ksh") || c.equals("nds_de");
    }

    public static String tr(String key, Object... args) {
        return I18n.get(key, args);
    }
}
