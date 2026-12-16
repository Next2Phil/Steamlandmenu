package de.citybuild.menu;

import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** Animierte Hintergründe der Premium-Designs (Dampf, Sternenkuppel, Zahnwerk, Stadtrat). */
public final class ThemeFx {
    private ThemeFx() {
    }

    private static double hash(int i, int salt) {
        long x = i * 374761393L + salt * 668265263L;
        x = (x ^ (x >>> 13)) * 1274126177L;
        x ^= x >>> 16;
        return (x & 0xFFFFFF) / (double) 0xFFFFFF;
    }

    private static int a(int rgb, double alpha) {
        int al = (int) Math.max(0, Math.min(255, alpha * 255));
        return (al << 24) | (rgb & 0xFFFFFF);
    }

    /** Zeichnet den Effekt in den Bereich (absolute Bildschirmkoordinaten). */
    public static void render(GuiGraphics g, int x, int y, int w, int h, Theme t, long now) {
        if (t.fx == null || t.fx.isEmpty()) {
            return;
        }
        g.enableScissor(x, y, x + w, y + h);
        switch (t.fx) {
            case "steam" -> steam(g, x, y, w, h, t, now);
            case "stars" -> stars(g, x, y, w, h, t, now);
            case "gears" -> gears(g, x, y, w, h, t, now);
            case "royal" -> royal(g, x, y, w, h, t, now);
            default -> {
            }
        }
        g.disableScissor();
    }

    private static void blob(GuiGraphics g, int cx, int cy, int r, int color) {
        for (int dy = -r; dy <= r; dy++) {
            int half = (int) Math.sqrt(r * r - dy * dy);
            g.fill(cx - half, cy + dy, cx + half, cy + dy + 1, color);
        }
    }

    private static void steam(GuiGraphics g, int x, int y, int w, int h, Theme t, long now) {
        // Aufsteigende Dampfwolken
        for (int i = 0; i < 14; i++) {
            double period = 7 + hash(i, 1) * 5;
            double phase = ((now / 1000.0 + hash(i, 2) * period) % period) / period;
            int cx = x + (int) (hash(i, 3) * w) + (int) (Math.sin(now / 900.0 + i) * 8);
            int cy = y + h + 12 - (int) (phase * (h + 40));
            int r = 5 + (int) (phase * 14);
            double alpha = 0.09 * Math.sin(Math.PI * phase);
            blob(g, cx, cy, r, a(0xE8E4DC, alpha));
            blob(g, cx + r / 2, cy - r / 3, Math.max(2, r * 2 / 3), a(0xFFFFFF, alpha * 0.7));
        }
        // Glimmender Kessel-Streifen unten
        double glow = 0.12 + 0.08 * Math.sin(now / 500.0);
        g.fillGradient(x, y + h - 14, x + w, y + h, a(t.tabSelected, 0), a(t.tabSelected, glow));
    }

    private static void stars(GuiGraphics g, int x, int y, int w, int h, Theme t, long now) {
        // Polarlicht
        for (int px = 0; px < w; px += 3) {
            double off = Math.sin((px + now / 25.0) / 45.0) * 8 + Math.sin((px - now / 40.0) / 23.0) * 4;
            double mixf = 0.5 + 0.5 * Math.sin(px / 70.0 + now / 3000.0);
            int col = mixf > 0.5 ? 0x5CF0D8 : 0x9D7CFF;
            int top = y + 18 + (int) off;
            g.fillGradient(x + px, top, x + px + 3, top + 34, a(col, 0), a(col, 0.10));
            g.fillGradient(x + px, top + 34, x + px + 3, top + 52, a(col, 0.10), a(col, 0));
        }
        // Funkelnde Sterne
        for (int i = 0; i < 70; i++) {
            int sx = x + (int) (hash(i, 7) * w);
            int sy = y + (int) (hash(i, 8) * h);
            double tw = Math.max(0, Math.sin(now / (500.0 + hash(i, 9) * 900) + i));
            int size = hash(i, 10) > 0.85 ? 2 : 1;
            g.fill(sx, sy, sx + size, sy + size, a(0xFFFFFF, 0.15 + 0.65 * tw));
        }
        // Sternschnuppe alle ~9 s
        long cycle = 9000;
        double ph = (now % cycle) / 1200.0;
        if (ph < 1) {
            int sx = x + (int) (w * (0.2 + 0.7 * ph));
            int sy = y + 10 + (int) (h * 0.35 * ph);
            for (int k = 0; k < 14; k++) {
                g.fill(sx - k * 2, sy - k, sx - k * 2 + 2, sy - k + 1, a(0xFFFFFF, 0.8 * (1 - k / 14.0) * (1 - ph)));
            }
        }
    }

    private static void gear(GuiGraphics g, Font font, float cx, float cy, float scale, float angle, int color) {
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(angle));
        g.pose().scale(scale, scale, 1);
        g.drawString(font, "⚙", -font.width("⚙") / 2f, -4.5f, color, false);
        g.pose().popPose();
    }

    private static void gears(GuiGraphics g, int x, int y, int w, int h, Theme t, long now) {
        Font font = Minecraft.getInstance().font;
        float ang = (now % 36000) / 100f;
        int c1 = a(t.tabSelected, 0.10), c2 = a(t.btnLine, 0.16);
        // Großes Zahnrad unten rechts, zwei kleine greifen ein
        gear(g, font, x + w - 30, y + h - 26, 9f, ang, c1);
        gear(g, font, x + w - 92, y + h - 8, 5f, -ang * 1.8f + 10, c2);
        gear(g, font, x + w - 18, y + h - 98, 4f, -ang * 2.2f, c2);
        // Oben links
        gear(g, font, x + 40, y + 52, 6f, -ang * 1.3f, c1);
        // Laufender Messing-Streifen am Kopf
        int sx = (int) ((now / 8) % (w + 80)) - 40;
        g.fillGradient(x + sx, y, x + sx + 40, y + 2, a(t.tabSelected, 0), a(t.tabSelected, 0.6));
    }

    private static void royal(GuiGraphics g, int x, int y, int w, int h, Theme t, long now) {
        // Diagonaler Goldglanz alle 6 s
        double ph = (now % 6000) / 6000.0;
        int band = (int) (ph * (w + h + 120)) - 60;
        for (int row = 0; row < h; row += 2) {
            int bx = x + band - row;
            g.fill(bx, y + row, bx + 26, y + row + 2, a(0xFFE08A, 0.05));
            g.fill(bx + 8, y + row, bx + 16, y + row + 2, a(0xFFF4C8, 0.06));
        }
        // Pulsierender Goldrahmen
        double pulse = 0.35 + 0.25 * Math.sin(now / 600.0);
        int c = a(0xFFD27A, pulse);
        g.fill(x, y, x + w, y + 1, c);
        g.fill(x, y + h - 1, x + w, y + h, c);
        g.fill(x, y, x + 1, y + h, c);
        g.fill(x + w - 1, y, x + w, y + h, c);
        // Aufsteigende Funken
        for (int i = 0; i < 18; i++) {
            double period = 4 + hash(i, 4) * 4;
            double p = ((now / 1000.0 + hash(i, 5) * period) % period) / period;
            int sx = x + (int) (hash(i, 6) * w) + (int) (Math.sin(now / 400.0 + i) * 3);
            int sy = y + h - (int) (p * h * 0.8);
            g.fill(sx, sy, sx + 1, sy + 1, a(0xFFE08A, 0.7 * Math.sin(Math.PI * p)));
        }
    }
}
