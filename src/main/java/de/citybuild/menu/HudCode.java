package de.citybuild.menu;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.zip.CRC32;

/** Anzeige-Einstellungen als kurzer Code zum Weitergeben, z. B. „SL1-MSwwLDEs…~4F2A“. */
final class HudCode {
    private HudCode() {
    }

    private static final String HEAD = "SL1-";

    private static String check(String body) {
        CRC32 crc = new CRC32();
        crc.update(body.getBytes(StandardCharsets.UTF_8));
        return String.format("%04X", crc.getValue() & 0xFFFF);
    }

    static String write(Theme.Settings st) {
        String raw = String.join(",", st.hud ? "1" : "0", st.hudLeft ? "1" : "0", String.valueOf(st.hudVertical), String.valueOf(Math.round(st.hudScale * 100)),
                String.valueOf(st.hudOpacity), st.hudAnim ? "1" : "0", st.hudCompact ? "1" : "0", String.join(".", st.hudHidden));
        String body = Base64.getUrlEncoder().withoutPadding().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
        return HEAD + body + "~" + check(body);
    }

    /** Übernimmt einen Code. false = kein gültiger Code, dann bleibt alles, wie es war. */
    static boolean read(String text, Theme.Settings st) {
        String s = text == null ? "" : text.trim();
        int from = s.indexOf(HEAD), cut = s.indexOf('~', Math.max(0, from));
        if (from < 0 || cut < 0 || s.length() < cut + 5 || cut - from > 600) {
            return false;
        }
        String body = s.substring(from + HEAD.length(), cut);
        if (!check(body).equalsIgnoreCase(s.substring(cut + 1, cut + 5))) {
            return false;
        }
        try {
            String[] v = new String(Base64.getUrlDecoder().decode(body), StandardCharsets.UTF_8).split(",", -1);
            if (v.length != 8) {
                return false;
            }
            int vertical = Integer.parseInt(v[2]), scale = Integer.parseInt(v[3]), opacity = Integer.parseInt(v[4]);
            List<String> hidden = new ArrayList<>();
            for (String g : v[7].split("\\.")) {
                if (HudSettingsScreen.isGroup(g)) {
                    hidden.add(g);
                }
            }
            st.hud = v[0].equals("1");
            st.hudLeft = v[1].equals("1");
            st.hudVertical = Math.max(0, Math.min(2, vertical));
            st.hudScale = Math.max(50, Math.min(150, scale)) / 100f;
            st.hudOpacity = Math.max(20, Math.min(100, opacity));
            st.hudAnim = v[5].equals("1");
            st.hudCompact = v[6].equals("1");
            st.hudHidden.clear();
            st.hudHidden.addAll(hidden);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
