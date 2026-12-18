package de.citybuild.menu;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/**
 * Antwort eines Befehls im Menü: Was der Server nach einem Klick in den Chat schreiben würde
 * (z. B. "Niemand wird gesucht."), steht hier – mit klickbaren Knöpfen und Hover-Texten wie im Chat.
 */
public class ReplyView {
    final String cmd;
    final long createdAt = System.currentTimeMillis();
    private final List<Component> lines = new ArrayList<>();
    private final List<long[]> added = new ArrayList<>(); // Zeitpunkt je Nachricht (fürs Hereingleiten)
    private List<FormattedCharSequence> wrapped = new ArrayList<>();
    private List<Integer> owner = new ArrayList<>();
    private int x, y, w, h;
    private float scroll, scrollAnim;
    private Font font;
    private static final int LINE = 11;

    ReplyView(String cmd) {
        this.cmd = cmd;
    }

    void add(Component c) {
        lines.add(c);
        added.add(new long[]{System.currentTimeMillis()});
        rewrap();
        // neue Zeilen: ans Ende scrollen
        scroll = Math.max(0, wrapped.size() * LINE - h + 8);
    }

    List<Component> lines() {
        return lines;
    }

    boolean isEmpty() {
        return lines.isEmpty();
    }

    void layout(Font font, int x, int y, int w, int h) {
        this.font = font;
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
        rewrap();
    }

    private void rewrap() {
        if (font == null) {
            return;
        }
        wrapped = new ArrayList<>();
        owner = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            for (FormattedCharSequence s : font.split(lines.get(i), Math.max(40, w - 20))) {
                wrapped.add(s);
                owner.add(i);
            }
        }
    }

    private int maxScroll() {
        return Math.max(0, wrapped.size() * LINE + 8 - h);
    }

    boolean contains(double mx, double my) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    void mouseScrolled(double sy) {
        scroll = Math.max(0, Math.min(maxScroll(), scroll - (float) sy * 22));
    }

    /** Stil (Klick/Hover) unter der Maus – oder null. */
    Style styleAt(double mx, double my) {
        if (font == null || !contains(mx, my)) {
            return null;
        }
        int i = (int) ((my - (y + 6) + scrollAnim) / LINE);
        if (i < 0 || i >= wrapped.size()) {
            return null;
        }
        int rel = (int) mx - (x + 10);
        if (rel < 0) {
            return null;
        }
        return font.getSplitter().componentStyleAtWidth(wrapped.get(i), rel);
    }

    void render(GuiGraphics g, Theme t, int accent, float dt) {
        scrollAnim = Ui.approach(scrollAnim, scroll, 14f, dt);
        Ui.round(g, x, y, w, h, 4, t.btn);
        Ui.round(g, x, y + 3, 3, h - 6, 1, 0xFF000000 | accent);
        g.enableScissor(x + 1, y + 1, x + w - 1, y + h - 1);
        int ly = y + 6 - Math.round(scrollAnim);
        long now = System.currentTimeMillis();
        for (int i = 0; i < wrapped.size(); i++) {
            if (ly + LINE >= y && ly <= y + h) {
                float in = Ui.since(added.get(owner.get(i))[0], 220);
                g.drawString(font, wrapped.get(i), x + 10 + Math.round((1 - in) * 6), ly, Ui.textAlpha(t.text, in), false);
            }
            ly += LINE;
        }
        g.disableScissor();
        int maxS = maxScroll();
        if (maxS > 0) {
            int barH = Math.max(14, h * h / Math.max(1, wrapped.size() * LINE + 8));
            int barY = y + (int) ((h - barH) * Math.min(1f, scrollAnim / maxS));
            Ui.round(g, x + w - 4, barY, 2, barH, 1, 0xFF000000 | accent);
        }
        if (wrapped.isEmpty()) {
            float pulse = 0.4f + 0.3f * (float) Math.sin(now / 200.0);
            g.drawCenteredString(font, "…", x + w / 2, y + h / 2 - 4, Ui.textAlpha(t.muted, pulse));
        }
    }
}
