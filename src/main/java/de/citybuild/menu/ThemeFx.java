package de.citybuild.menu;

import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** Animierte Hintergründe der Designs (Dampf, Sterne, Zahnräder, Gold, Schnee, Tiefsee, Glut, Neon, Blüten, Schaltkreis). */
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
            case "snow" -> snow(g, x, y, w, h, t, now);
            case "deep" -> deep(g, x, y, w, h, t, now);
            case "embers" -> embers(g, x, y, w, h, t, now);
            case "neon" -> neon(g, x, y, w, h, t, now);
            case "petals" -> petals(g, x, y, w, h, t, now);
            case "circuit" -> circuit(g, x, y, w, h, t, now);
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

    // Winternacht: Schneeflocken in drei Ebenen, Frost an den Ecken
    private static void snow(GuiGraphics g, int x, int y, int w, int h, Theme t, long now) {
        double sec = now / 1000.0;
        for (int i = 0; i < 90; i++) {
            int layer = i % 3;
            double speed = 9 + layer * 9 + hash(i, 1) * 6;
            double fy = (hash(i, 2) * (h + 20) + sec * speed) % (h + 20) - 10;
            double fx = hash(i, 3) * w + Math.sin(sec * (0.6 + hash(i, 4)) + i) * (4 + layer * 3);
            int size = layer == 2 ? 2 : 1;
            g.fill(x + (int) fx, y + (int) fy, x + (int) fx + size, y + (int) fy + size, a(0xFFFFFF, 0.25 + layer * 0.22));
        }
        // Frost-Verlauf unten und kalter Schimmer oben
        g.fillGradient(x, y + h - 18, x + w, y + h, a(0xDDEEFF, 0), a(0xDDEEFF, 0.14));
        double shimmer = 0.05 + 0.03 * Math.sin(now / 1400.0);
        g.fillGradient(x, y, x + w, y + 30, a(0x9FD3FF, shimmer), a(0x9FD3FF, 0));
    }

    // Tiefsee: wandernde Lichtstrahlen, aufsteigende Blasen, Wellenkante oben
    private static void deep(GuiGraphics g, int x, int y, int w, int h, Theme t, long now) {
        double sec = now / 1000.0;
        for (int r = 0; r < 6; r++) {
            double cx = (hash(r, 11) * w + Math.sin(sec * 0.25 + r) * 30);
            int bw = 10 + (int) (hash(r, 12) * 16);
            double alpha = 0.035 + 0.025 * Math.sin(sec * 0.7 + r * 1.7);
            for (int row = 0; row < h; row += 2) {
                int bx = x + (int) (cx + row * 0.35);
                g.fill(bx, y + row, bx + bw, y + row + 2, a(0x9FFFF0, alpha * (1 - row / (double) h)));
            }
        }
        for (int i = 0; i < 26; i++) {
            double period = 5 + hash(i, 13) * 6;
            double p = ((sec + hash(i, 14) * period) % period) / period;
            int bx = x + (int) (hash(i, 15) * w + Math.sin(sec * 2 + i) * 3);
            int by = y + h - (int) (p * (h + 10));
            int r = hash(i, 16) > 0.7 ? 2 : 1;
            g.renderOutline(bx, by, r * 2 + 1, r * 2 + 1, a(0xCFFFFA, 0.45 * (1 - p)));
        }
        for (int px = 0; px < w; px += 2) {
            int wy = (int) (Math.sin((px + now / 30.0) / 18.0) * 2 + Math.sin((px - now / 45.0) / 9.0));
            g.fill(x + px, y + 2 + wy, x + px + 2, y + 4 + wy, a(0x7CFFE9, 0.12));
        }
    }

    // Glut: flackernde Funken steigen auf, Hitze-Schimmer unten
    private static void embers(GuiGraphics g, int x, int y, int w, int h, Theme t, long now) {
        double sec = now / 1000.0;
        double heat = 0.16 + 0.06 * Math.sin(sec * 3.1) + 0.03 * Math.sin(sec * 7.3);
        g.fillGradient(x, y + h - 40, x + w, y + h, a(0xFF5A1E, 0), a(0xFF5A1E, heat));
        for (int i = 0; i < 40; i++) {
            double period = 2.5 + hash(i, 21) * 3.5;
            double p = ((sec + hash(i, 22) * period) % period) / period;
            int ex = x + (int) (hash(i, 23) * w + Math.sin(sec * 3 + i * 1.3) * (6 * p));
            int ey = y + h - (int) (p * h * (0.5 + hash(i, 24) * 0.5));
            double flicker = 0.6 + 0.4 * Math.sin(now / 60.0 + i * 2.1);
            int col = p < 0.4 ? 0xFFD27A : p < 0.75 ? 0xFF8A3A : 0xC03A1A;
            g.fill(ex, ey, ex + 1, ey + 2, a(col, (1 - p) * 0.85 * flicker));
        }
    }

    // Neonstadt: Synthwave-Gitter im Boden, Sonne mit Streifen, pulsierender Rahmen
    private static void neon(GuiGraphics g, int x, int y, int w, int h, Theme t, long now) {
        int horizon = y + h * 3 / 5;
        int cx = x + w / 2;
        // Sonne
        int sr = Math.min(36, h / 5);
        for (int dy = -sr; dy <= 0; dy++) {
            int half = (int) Math.sqrt(sr * sr - dy * dy);
            boolean stripe = dy > -sr / 2 && ((dy + now / 120) % 6 + 6) % 6 < 2;
            if (!stripe) {
                int col = dy < -sr / 2 ? 0xFFD35A : 0xFF3FD0;
                g.fill(cx - half, horizon + dy - 2, cx + half, horizon + dy - 1, a(col, 0.16));
            }
        }
        // Gitter: Längslinien laufen zum Fluchtpunkt, Querlinien kommen auf einen zu
        for (int k = -10; k <= 10; k++) {
            int bx = cx + k * w / 10;
            for (int s = 0; s < 24; s++) {
                double f = s / 24.0;
                int px = (int) (cx + (bx - cx) * f);
                int py = (int) (horizon + (y + h - horizon) * f);
                g.fill(px, py, px + 1, py + 1, a(0x00E5FF, 0.10 + 0.25 * f));
            }
        }
        double move = (now % 1600) / 1600.0;
        for (int l = 0; l < 8; l++) {
            double f = Math.pow((l + move) / 8.0, 2);
            int py = (int) (horizon + (y + h - horizon) * f);
            g.fill(x, py, x + w, py + 1, a(0xFF3FD0, 0.08 + 0.3 * f));
        }
        double pulse = 0.35 + 0.3 * Math.sin(now / 350.0);
        Ui.outline(g, x, y, w, h, 3, a(0xFF3FD0, pulse));
    }

    // Kirschblüte: drehende Blütenblätter fallen sanft, weiches Licht von oben
    private static void petals(GuiGraphics g, int x, int y, int w, int h, Theme t, long now) {
        double sec = now / 1000.0;
        g.fillGradient(x, y, x + w, y + 40, a(0xFFE3EF, 0.10), a(0xFFE3EF, 0));
        for (int i = 0; i < 34; i++) {
            double speed = 10 + hash(i, 31) * 12;
            double fy = (hash(i, 32) * (h + 20) + sec * speed) % (h + 20) - 10;
            double fx = hash(i, 33) * w + Math.sin(sec * 0.9 + i) * 12 + sec * 6 % w;
            fx = ((fx % w) + w) % w;
            double spin = Math.sin(sec * (1.5 + hash(i, 34) * 2) + i);
            int pw = Math.max(1, (int) Math.round(Math.abs(spin) * 3));
            int col = hash(i, 35) > 0.5 ? 0xFFB7D5 : 0xFFD9E8;
            g.fill(x + (int) fx, y + (int) fy, x + (int) fx + pw, y + (int) fy + 2, a(col, 0.55));
        }
    }

    // Schaltkreis: Leiterbahnen mit wandernden Redstone-Impulsen
    private static void circuit(GuiGraphics g, int x, int y, int w, int h, Theme t, long now) {
        int lines = 9;
        for (int i = 0; i < lines; i++) {
            // jede Bahn: waagerecht, dann ein Knick nach unten, dann wieder waagerecht
            int y1 = y + 14 + (int) (hash(i, 41) * (h - 40));
            int y2 = Math.min(y + h - 6, y1 + 10 + (int) (hash(i, 42) * 30));
            int kx = x + 20 + (int) (hash(i, 43) * (w - 40));
            int c = a(0xB52222, 0.18);
            g.fill(x, y1, kx, y1 + 1, c);
            g.fill(kx, y1, kx + 1, y2, c);
            g.fill(kx, y2, x + w, y2 + 1, c);
            g.fill(kx - 1, y1 - 1, kx + 2, y1 + 2, a(0xB52222, 0.3));
            // Impuls läuft die Bahn entlang
            double len = (kx - x) + (y2 - y1) + (x + w - kx);
            double p = ((now / 1000.0 * (60 + hash(i, 44) * 50) + hash(i, 45) * len) % len);
            for (int tail = 0; tail < 14; tail++) {
                double q = p - tail * 1.5;
                if (q < 0) {
                    continue;
                }
                int px, py;
                if (q < kx - x) {
                    px = x + (int) q;
                    py = y1;
                } else if (q < (kx - x) + (y2 - y1)) {
                    px = kx;
                    py = y1 + (int) (q - (kx - x));
                } else {
                    px = kx + (int) (q - (kx - x) - (y2 - y1));
                    py = y2;
                }
                g.fill(px, py, px + 1, py + 1, a(tail == 0 ? 0xFFB0B0 : 0xFF3B3B, 0.9 * (1 - tail / 14.0)));
            }
        }
    }
}
