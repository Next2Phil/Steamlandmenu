package de.citybuild.menu;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/**
 * Gemeinsame Zeichen- und Animationshilfen für alle Steamland-Fenster:
 * weiche Schatten, abgerundete Flächen, Öffnen-Animation, Farbübergänge, Klick-Wellen.
 * Mit "Animationen aus" (Einstellungen) springt alles sofort ans Ziel.
 */
public final class Ui {
    private Ui() {
    }

    public static boolean animated() {
        return Theme.settings().uiAnim;
    }

    public static float clamp(float v) {
        return v < 0 ? 0 : v > 1 ? 1 : v;
    }

    /** Weiches Abbremsen am Ende (easeOutCubic). */
    public static float ease(float t) {
        t = clamp(t);
        float u = 1 - t;
        return 1 - u * u * u;
    }

    /** Leichtes Überschwingen (easeOutBack) – für kleine Dinge wie Häkchen oder Knöpfe. */
    public static float back(float t) {
        t = clamp(t);
        float c1 = 1.4f, c3 = c1 + 1;
        float u = t - 1;
        return 1 + c3 * u * u * u + c1 * u * u;
    }

    /** Fortschritt 0..1 seit einem Zeitpunkt, schon "geglättet". */
    public static float since(long start, int ms) {
        if (!animated()) {
            return 1f;
        }
        return ease((System.currentTimeMillis() - start) / (float) ms);
    }

    /** Wert per Bildzeit in Richtung Ziel bewegen (unabhängig von den FPS). */
    public static float approach(float cur, float target, float speed, float dtSeconds) {
        if (!animated()) {
            return target;
        }
        float k = 1f - (float) Math.exp(-speed * dtSeconds);
        float v = cur + (target - cur) * k;
        return Math.abs(target - v) < 0.002f ? target : v;
    }

    // Farben
    public static int mix(int a, int b, float t) {
        t = clamp(t);
        int aa = a >>> 24, ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
        int ba = b >>> 24, br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
        return ((int) (aa + (ba - aa) * t) << 24) | ((int) (ar + (br - ar) * t) << 16) | ((int) (ag + (bg - ag) * t) << 8) | (int) (ab + (bb - ab) * t);
    }

    /** Deckkraft einer ARGB-Farbe mit f (0..1) multiplizieren. */
    public static int fade(int argb, float f) {
        int a = (int) ((argb >>> 24) * clamp(f));
        return (a << 24) | (argb & 0xFFFFFF);
    }

    public static int rgba(int rgb, float alpha) {
        return ((int) (clamp(alpha) * 255) << 24) | (rgb & 0xFFFFFF);
    }

    /** Text-Farbe: Minecraft zeichnet Alpha < 4 als volle Farbe – also nie ganz durchsichtig übergeben. */
    public static int textAlpha(int argb, float f) {
        int a = Math.max(4, (int) ((argb >>> 24 == 0 ? 255 : argb >>> 24) * clamp(f)));
        return (a << 24) | (argb & 0xFFFFFF);
    }

    // Formen
    /** Fläche mit abgerundeten Ecken (Radius 1–3 Pixel). */
    public static void round(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
        if (w <= 0 || h <= 0 || (color >>> 24) == 0) {
            return;
        }
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        if (r == 0) {
            g.fill(x, y, x + w, y + h, color);
            return;
        }
        g.fill(x, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; i++) {
            int inset = r - (int) Math.floor(Math.sqrt(r * r - (r - i) * (r - i)) + 0.35);
            g.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            g.fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, color);
        }
    }

    /** Ein Pixel breite Umrandung mit abgerundeten Ecken. */
    public static void outline(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
        if ((color >>> 24) == 0) {
            return;
        }
        r = Math.max(0, Math.min(r, 3));
        // passt zu round(): Radius 3 = Ecken 3/1/0 Pixel, Radius 2 = 2/0
        int edge = r >= 3 ? 3 : r;
        int side = r >= 3 ? 2 : Math.min(r, 1);
        g.fill(x + edge, y, x + w - edge, y + 1, color);
        g.fill(x + edge, y + h - 1, x + w - edge, y + h, color);
        g.fill(x, y + side, x + 1, y + h - side, color);
        g.fill(x + w - 1, y + side, x + w, y + h - side, color);
        if (r >= 3) {
            g.fill(x + 1, y + 1, x + 3, y + 2, color);
            g.fill(x + w - 3, y + 1, x + w - 1, y + 2, color);
            g.fill(x + 1, y + h - 2, x + 3, y + h - 1, color);
            g.fill(x + w - 3, y + h - 2, x + w - 1, y + h - 1, color);
        } else if (r == 2) {
            g.fill(x + 1, y, x + 2, y + 1, color);
            g.fill(x + w - 2, y, x + w - 1, y + 1, color);
        }
    }

    /** Weicher Schatten aus mehreren durchsichtigen Lagen. */
    public static void shadow(GuiGraphics g, int x, int y, int w, int h, float strength) {
        for (int i = 6; i >= 1; i--) {
            int a = (int) (strength * (10 + (6 - i) * 5));
            round(g, x - i + 2, y - i + 4, w + 2 * i - 4, h + 2 * i - 2, Math.min(4, i + 1), a << 24);
        }
    }

    /**
     * Fenster-Grundfläche: Schatten, abgerundete Platte, Kopfzeile mit Verlauf, optionale Seitenleiste,
     * Design-Animation, Akzentlinie mit wanderndem Glanz und feiner Rahmen.
     */
    public static void panel(GuiGraphics g, int x, int y, int w, int h, int headerH, int sidebarW, Theme t, int accent) {
        long now = System.currentTimeMillis();
        shadow(g, x, y, w, h, 1f);
        round(g, x, y, w, h, 3, t.panel);
        BgImage.drawPanelBg(g, x, y, w, h, t);
        if (headerH > 0) {
            int top = t.header, bottom = mix(t.header, t.panel, 0.55f);
            round(g, x, y, w, Math.min(h, 4), 3, top);
            g.fillGradient(x, y + 2, x + w, y + headerH, top, bottom);
        }
        if (sidebarW > 0) {
            g.fillGradient(x, y + headerH, x + sidebarW, y + h - 3, t.sidebar, mix(t.sidebar, t.panel, 0.4f));
            g.fill(x + 1, y + h - 3, x + sidebarW, y + h - 1, mix(t.sidebar, t.panel, 0.4f));
            g.fill(x + sidebarW, y + headerH, x + sidebarW + 1, y + h - 2, fade(t.border, 0.6f));
        }
        ThemeFx.render(g, x, y, w, h, t, animated() ? now : 600_000L);
        if (headerH > 0) {
            int line = 0xFF000000 | accent;
            g.fillGradient(x + 1, y + headerH - 1, x + w - 1, y + headerH, fade(line, 0.9f), fade(line, 0.9f));
            if (animated()) {
                // wandernder Glanz auf der Akzentlinie
                double ph = (now % 4200) / 4200.0;
                int gx = x + (int) (ph * (w + 120)) - 60;
                for (int i = 0; i < 60; i++) {
                    float k = 1f - Math.abs(i - 30) / 30f;
                    int px = gx + i;
                    if (px > x && px < x + w - 1) {
                        g.fill(px, y + headerH - 1, px + 1, y + headerH, rgba(0xFFFFFF, 0.55f * k));
                    }
                }
            }
        }
        outline(g, x, y, w, h, 3, t.border);
        // feine Lichtkante oben
        g.fill(x + 3, y + 1, x + w - 3, y + 2, t.light ? 0x30FFFFFF : 0x14FFFFFF);
    }

    /** Öffnen-Animation: leicht vergrößern und von unten hereingleiten. Immer mit {@link #end} schließen. */
    public static void begin(GuiGraphics g, long openedAt, int cx, int cy) {
        g.pose().pushPose();
        float p = since(openedAt, 220);
        if (p < 1f) {
            float s = 0.93f + 0.07f * p;
            g.pose().translate(cx, cy + (1 - p) * 10f, 0);
            g.pose().scale(s, s, 1f);
            g.pose().translate(-cx, -cy, 0);
        }
    }

    public static void end(GuiGraphics g) {
        g.pose().popPose();
    }

    /** Läuft die Öffnen-Animation noch? (Dann den Hintergrund außerhalb der Verschiebung zeichnen.) */
    public static boolean opening(long openedAt) {
        return animated() && System.currentTimeMillis() - openedAt < 220;
    }

    /** Klick-Welle: Kreis wächst vom Klickpunkt aus und verblasst – auf den Knopf begrenzt. */
    public static void ripple(GuiGraphics g, int x, int y, int w, int h, double cx, double cy, long at, int color) {
        if (!animated() || at == 0) {
            return;
        }
        long age = System.currentTimeMillis() - at;
        if (age > 450) {
            return;
        }
        float p = ease(age / 450f);
        int r = (int) (Math.max(w, h) * 1.1f * p) + 2;
        int col = rgba(color, 0.28f * (1 - p));
        g.enableScissor(x, y, x + w, y + h);
        int ix = (int) cx, iy = (int) cy;
        for (int dy = -r; dy <= r; dy++) {
            int yy = iy + dy;
            if (yy < y || yy >= y + h) {
                continue;
            }
            int half = (int) Math.sqrt((double) r * r - dy * dy);
            g.fill(Math.max(x, ix - half), yy, Math.min(x + w, ix + half), yy + 1, col);
        }
        g.disableScissor();
    }

    /** Pille (z. B. Online-Anzeige, Status-Schild). */
    public static void pill(GuiGraphics g, int x, int y, int w, int h, int color) {
        round(g, x, y, w, h, Math.min(3, h / 2), color);
    }

    /** Minecraft-Farben, die auf dunklen bzw. hellen Designs kaum zu lesen sind, und ihr lesbarer Ersatz. */
    private static final java.util.Map<Integer, net.minecraft.network.chat.TextColor> ON_DARK = new java.util.HashMap<>(), ON_LIGHT = new java.util.HashMap<>();

    static {
        ink(ON_DARK, net.minecraft.ChatFormatting.BLACK, 0x8E8898);
        ink(ON_DARK, net.minecraft.ChatFormatting.DARK_GRAY, 0x9A94A4);
        ink(ON_DARK, net.minecraft.ChatFormatting.DARK_BLUE, 0x6F86F0);
        ink(ON_DARK, net.minecraft.ChatFormatting.BLUE, 0x8A9BFF);
        ink(ON_DARK, net.minecraft.ChatFormatting.DARK_GREEN, 0x45C45A);
        ink(ON_DARK, net.minecraft.ChatFormatting.DARK_AQUA, 0x35C2C2);
        ink(ON_DARK, net.minecraft.ChatFormatting.DARK_RED, 0xE0463C);
        ink(ON_DARK, net.minecraft.ChatFormatting.RED, 0xFF7070);
        ink(ON_DARK, net.minecraft.ChatFormatting.DARK_PURPLE, 0xC467DA);

        ink(ON_LIGHT, net.minecraft.ChatFormatting.WHITE, 0x15151C);
        ink(ON_LIGHT, net.minecraft.ChatFormatting.GRAY, 0x5A5A66);
        ink(ON_LIGHT, net.minecraft.ChatFormatting.DARK_GRAY, 0x5A5A66);
        ink(ON_LIGHT, net.minecraft.ChatFormatting.YELLOW, 0x8F5F00);
        ink(ON_LIGHT, net.minecraft.ChatFormatting.GOLD, 0xA85400);
        ink(ON_LIGHT, net.minecraft.ChatFormatting.GREEN, 0x1C7A2C);
        ink(ON_LIGHT, net.minecraft.ChatFormatting.DARK_GREEN, 0x1C7A2C);
        ink(ON_LIGHT, net.minecraft.ChatFormatting.AQUA, 0x0B6F80);
        ink(ON_LIGHT, net.minecraft.ChatFormatting.DARK_AQUA, 0x0B6F80);
        ink(ON_LIGHT, net.minecraft.ChatFormatting.RED, 0xB3261E);
        ink(ON_LIGHT, net.minecraft.ChatFormatting.DARK_RED, 0xB3261E);
        ink(ON_LIGHT, net.minecraft.ChatFormatting.BLUE, 0x2F46C4);
        ink(ON_LIGHT, net.minecraft.ChatFormatting.DARK_BLUE, 0x2F46C4);
        ink(ON_LIGHT, net.minecraft.ChatFormatting.LIGHT_PURPLE, 0x9A2C9A);
        ink(ON_LIGHT, net.minecraft.ChatFormatting.DARK_PURPLE, 0x9A2C9A);
    }

    private static void ink(java.util.Map<Integer, net.minecraft.network.chat.TextColor> map, net.minecraft.ChatFormatting from, int to) {
        map.put(from.getColor(), net.minecraft.network.chat.TextColor.fromRgb(to));
    }

    /** Text mit §-Farben, für das aktuelle Design gut lesbar. */
    public static FormattedCharSequence text(String s) {
        return s == null ? FormattedCharSequence.EMPTY
                : readable(sink -> net.minecraft.util.StringDecomposer.iterateFormatted(s, net.minecraft.network.chat.Style.EMPTY, sink));
    }

    public static FormattedCharSequence readable(FormattedCharSequence s) {
        java.util.Map<Integer, net.minecraft.network.chat.TextColor> inks = Theme.c().light ? ON_LIGHT : ON_DARK;
        return sink -> s.accept((index, style, code) -> {
            boolean bar = code == '■' || code == '█'; // leere Balken sollen blass bleiben
            net.minecraft.network.chat.TextColor c = bar || style.getColor() == null ? null : inks.get(style.getColor().getValue());
            return sink.accept(index, c == null ? style : style.withColor(c), code);
        });
    }

    /** Alle Texte des Menüs laufen hier durch, damit jede Farbe auf jedem Design lesbar ist. */
    public static int draw(GuiGraphics g, Font font, String s, float x, float y, int color, boolean shadow) {
        return g.drawString(font, text(s), x, y, color, shadow);
    }

    public static int draw(GuiGraphics g, Font font, Component s, float x, float y, int color, boolean shadow) {
        return g.drawString(font, readable(s.getVisualOrderText()), x, y, color, shadow);
    }

    public static int draw(GuiGraphics g, Font font, FormattedCharSequence s, float x, float y, int color, boolean shadow) {
        return g.drawString(font, readable(s), x, y, color, shadow);
    }

    public static void center(GuiGraphics g, Font font, String s, int x, int y, int color) {
        g.drawString(font, text(s), x - font.width(s) / 2, y, color, !Theme.c().light);
    }

    public static void center(GuiGraphics g, Font font, Component s, int x, int y, int color) {
        g.drawString(font, readable(s.getVisualOrderText()), x - font.width(s) / 2, y, color, !Theme.c().light);
    }

    /** Text neben dem Fenster: dort liegt die Spielwelt dahinter, deshalb immer hell mit Schatten. */
    public static void outside(GuiGraphics g, Font font, String s, int x, int y) {
        g.drawString(font, s, x, y, 0xFFE8E4EE, true);
    }

    /** Feste Farbe (z. B. Rollenfarbe) auf hellen Designs so weit abdunkeln, bis man sie gut lesen kann. */
    public static int ink(int color) {
        if (!Theme.c().light) {
            return color;
        }
        double r = (color >> 16 & 255) / 255.0, gr = (color >> 8 & 255) / 255.0, b = (color & 255) / 255.0;
        while (0.2126 * r * r + 0.7152 * gr * gr + 0.0722 * b * b > 0.17) {
            r *= 0.93;
            gr *= 0.93;
            b *= 0.93;
        }
        return color & 0xFF000000 | (int) (r * 255) << 16 | (int) (gr * 255) << 8 | (int) (b * 255);
    }

    /** Tooltip im Menü-Design: abgerundet, Akzentlinie links, erste Zeile hervorgehoben, nie außerhalb des Bildschirms. */
    public static void tooltip(GuiGraphics g, Font font, List<Component> lines, int mx, int my, int accent) {
        if (lines == null || lines.isEmpty()) {
            return;
        }
        List<FormattedCharSequence> rows = new ArrayList<>();
        for (Component c : lines) {
            if (c.getString().isEmpty()) {
                rows.add(FormattedCharSequence.EMPTY);
            } else {
                rows.addAll(font.split(c, 220));
            }
        }
        tooltipLines(g, font, rows, mx, my, accent);
    }

    /** Wie {@link #tooltip}, aber mit bereits umgebrochenen Zeilen. */
    public static void tooltipLines(GuiGraphics g, Font font, List<FormattedCharSequence> rows, int mx, int my, int accent) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        int w = 0;
        for (FormattedCharSequence r : rows) {
            w = Math.max(w, font.width(r));
        }
        int h = rows.size() * 10 + (rows.size() > 1 ? 2 : 0);
        int sw = g.guiWidth(), sh = g.guiHeight();
        int x = mx + 12, y = my - 12;
        if (x + w + 14 > sw) {
            x = Math.max(4, mx - w - 18);
        }
        y = Math.max(4, Math.min(y, sh - h - 10));
        Theme t = Theme.c();
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        shadow(g, x - 6, y - 5, w + 14, h + 10, 0.7f);
        round(g, x - 6, y - 5, w + 14, h + 10, 3, mix(t.panel, 0xFF000000, 0.15f) | 0xF0000000);
        outline(g, x - 6, y - 5, w + 14, h + 10, 3, t.border);
        round(g, x - 6, y - 3, 2, h + 6, 1, 0xFF000000 | accent);
        int yy = y;
        for (int i = 0; i < rows.size(); i++) {
            g.drawString(font, readable(rows.get(i)), x + 1, yy, i == 0 ? t.btnText : t.text, false);
            yy += i == 0 && rows.size() > 1 ? 12 : 10;
        }
        g.pose().popPose();
    }

    /**
     * Platzhalter-Text in ein Eingabefeld setzen, ohne dass er über den Rand hinausläuft:
     * zu lange Hinweise werden mit „…“ gekürzt, der volle Text steht dann im Tooltip.
     */
    public static void hint(net.minecraft.client.gui.components.EditBox box, String color, String text) {
        Font font = net.minecraft.client.Minecraft.getInstance().font;
        int max = box.getInnerWidth() - 2;
        String shown = text;
        if (font.width(text) > max) {
            shown = font.plainSubstrByWidth(text, Math.max(0, max - font.width("…"))).replaceAll("[ .…]+$", "") + "…";
            box.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(text)));
        }
        box.setHint(Component.literal(color + shown));
    }
}
