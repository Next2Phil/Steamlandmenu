package de.citybuild.menu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Flacher, moderner Button im Stil des CityBuild-Menüs (Tabs, Aktionen, Icon-Buttons). */
public class FlatButton extends AbstractButton {
    public enum Style { TAB, ACTION, ICON }

    private final Runnable action;
    private final ItemStack icon;
    /** Eigenes Bild statt Item (32×32, wird verkleinert gezeichnet). */
    private ResourceLocation tex;
    /** Farbe des Bereichs: schmaler Streifen links am Knopf (0 = keiner). */
    private int tint;
    private final Style style;
    private final int accent;
    private boolean selected;
    private PlayerSkin face;
    private boolean folder;
    /** Zweite Zeile (Aktions-Knopf): kleiner, gedämpft – z. B. Erklärung oder Live-Wert. */
    private String sub = "";
    private String detail = "";
    /** Seitenleiste: kleine Markierung rechts (Zahl oder "!"). */
    private String badge = "";
    /** Seitenleiste: Pfeil rechts (0 = keiner, 1 = zu, 2 = offen). */
    private int chevron;
    /** Seitenleiste zeichnet den Auswahl-Balken selbst (gleitet zwischen den Tabs). */
    private boolean externalBar;
    // Animation
    private float hoverT;
    private long lastFrame;
    private long born = System.currentTimeMillis();
    private int delay = -1;
    private long pressedAt;
    private double pressX, pressY;

    public FlatButton(int x, int y, int width, int height, Component label, ItemStack icon, Style style, int accent, Runnable action) {
        super(x, y, width, height, label);
        this.action = action;
        this.icon = icon == null ? ItemStack.EMPTY : icon;
        this.style = style;
        this.accent = accent;
    }

    public FlatButton selected(boolean selected) {
        this.selected = selected;
        return this;
    }

    public FlatButton folder(boolean folder) {
        this.folder = folder;
        return this;
    }

    public FlatButton sub(String text) {
        this.sub = text == null ? "" : text;
        return this;
    }

    /** Zweite, kleinere Angabe unter {@link #sub} (nur, wenn der Knopf hoch genug ist). */
    public FlatButton detail(String text) {
        this.detail = text == null ? "" : text;
        return this;
    }

    public FlatButton badge(String text) {
        this.badge = text == null ? "" : text;
        return this;
    }

    public FlatButton texture(ResourceLocation texture) {
        this.tex = texture;
        return this;
    }

    public FlatButton tint(int rgb) {
        this.tint = rgb;
        return this;
    }

    private void drawTex(GuiGraphics g, ResourceLocation tex, int x, int y, int size, float alpha) {
        if (Icons.glow()) {
            // Icon-Stil "Leuchtend": sanft pulsierender Schein hinter dem Symbol
            double t = (System.currentTimeMillis() % 2400L) / 2400.0 * Math.PI * 2;
            float a = (float) (0.22 + 0.16 * Math.sin(t + (x + y) * 0.05));
            int c = tint != 0 ? tint : accent;
            Ui.round(g, x - 2, y - 2, size + 4, size + 4, 5, Ui.rgba(c, a * alpha));
            Ui.round(g, x - 1, y - 1, size + 2, size + 2, 4, Ui.rgba(c, a * 0.8f * alpha));
        }
        Icons.smooth(tex);
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1f, 1f, 1f, alpha);
        g.blit(tex, x, y, size, size, 0, 0, 64, 64, 64, 64);
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
    }

    public FlatButton chevron(boolean open) {
        this.chevron = open ? 2 : 1;
        return this;
    }

    public FlatButton face(PlayerSkin skin) {
        this.face = skin;
        return this;
    }

    private String tipText, tipRest;
    private boolean subComplete;

    /** Tooltip-Text (wird vom Menü im eigenen Design gezeichnet). */
    public FlatButton tip(String text) {
        this.tipText = text;
        return this;
    }

    /** Hinweis mit Beschreibung: Steht die schon vollständig auf dem Knopf, wird sie nicht wiederholt. */
    public FlatButton tip(String description, String rest) {
        this.tipText = description.isBlank() ? rest : rest.isBlank() ? description : description + "\n" + rest;
        this.tipRest = rest;
        return this;
    }

    public String tipText() {
        return subComplete && tipRest != null ? tipRest : tipText;
    }

    public FlatButton externalBar() {
        this.externalBar = true;
        return this;
    }

    /** Nach delay ms von unten hereingleiten (gestaffelt für ganze Knopf-Reihen). */
    public FlatButton appear(int delayMs) {
        this.delay = Math.max(0, delayMs);
        this.born = System.currentTimeMillis();
        return this;
    }

    @Override
    public void onClick(double mouseX, double mouseY) {
        pressedAt = System.currentTimeMillis();
        pressX = mouseX;
        pressY = mouseY;
        super.onClick(mouseX, mouseY);
    }

    @Override
    public void onPress() {
        action.run();
    }

    /** Hereingleiten: 0 = unsichtbar, 1 = fertig. */
    private float appearT() {
        if (delay < 0) {
            return 1f;
        }
        return Ui.since(born + delay, 200);
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        long now = System.currentTimeMillis();
        float dt = lastFrame == 0 ? 0f : Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;
        float in = appearT();
        if (in <= 0.01f) {
            return;
        }
        boolean hover = isHoveredOrFocused() && this.active;
        hoverT = Ui.approach(hoverT, hover ? 1f : 0f, 14f, dt);
        boolean moved = in < 1f;
        if (moved) {
            g.pose().pushPose();
            g.pose().translate(0, (1 - in) * 7f, 0);
        }
        draw(g, Minecraft.getInstance().font, hover, in);
        if (moved) {
            g.pose().popPose();
        }
    }

    private void draw(GuiGraphics g, Font font, boolean hover, float in) {
        int x = getX();
        int y = getY();
        int w = getWidth();
        int h = getHeight();
        float ht = hoverT;

        switch (style) {
            case TAB -> {
                Theme t = Theme.c();
                if (selected && !externalBar) {
                    Ui.round(g, x, y, w, h, 2, Ui.fade(t.highlight, in));
                    Ui.round(g, x, y + 1, 3, h - 2, 1, 0xFF000000 | accent);
                } else if (ht > 0.01f) {
                    Ui.round(g, x, y, w, h, 2, Ui.fade(t.hoverBg, ht * in));
                    g.fill(x, y + h / 2 - (int) (ht * (h / 2 - 2)), x + 2, y + h / 2 + (int) (ht * (h / 2 - 2)), Ui.rgba(accent, 0.6f * ht));
                }
                if (ht > 0.01f && !selected) {
                    g.pose().pushPose();
                    g.pose().translate(ht * 2f, 0, 0);
                }
                int textX = x + 8;
                if (tex != null && h >= 10) {
                    int sz = Math.min(16, h - 2);
                    drawTex(g, tex, x + 6, y + (h - sz) / 2, sz, in);
                    textX = x + 10 + sz;
                } else if (!icon.isEmpty() && h >= 16) {
                    g.renderItem(icon, x + 7, y + (h - 16) / 2);
                    textX = x + 28;
                } else if (!icon.isEmpty() && h >= 10) {
                    // viele Tabs: Symbol verkleinert zeichnen statt weglassen
                    float scale = Math.min(0.75f, (h - 1) / 16f);
                    g.pose().pushPose();
                    g.pose().translate(x + 7, y + (h - 16 * scale) / 2f, 0);
                    g.pose().scale(scale, scale, 1f);
                    g.renderItem(icon, 0, 0);
                    g.pose().popPose();
                    textX = x + 24;
                }
                int color = selected ? t.tabSelected : Ui.mix(t.tabText, t.btnText, ht);
                String label = getMessage().getString();
                int right = x + w - 4;
                if (chevron > 0) {
                    right -= 7;
                    int ac = Ui.fade(chevron == 2 ? (0xFF000000 | accent) : Ui.mix(t.muted | 0xFF000000, t.btnText | 0xFF000000, hoverT), in);
                    int cy = y + h / 2;
                    for (int i = 0; i < 4; i++) { // eigener Pfeil: das Zeichen aus der Schrift ist winzig
                        if (chevron == 2) {
                            g.fill(right + i, cy - 2 + i, right + 7 - i, cy - 1 + i, ac);
                        } else {
                            g.fill(right + 2 + i, cy - 3 + i, right + 3 + i, cy + 4 - i, ac);
                        }
                    }
                    right -= 3;
                }
                if (!badge.isEmpty()) {
                    int bw = Math.max(9, font.width(badge) + 6);
                    right -= bw;
                    Ui.pill(g, right, y + (h - 10) / 2, bw, 10, Ui.rgba(0xE0453A, in));
                    Ui.draw(g, font, badge, right + (bw - font.width(badge)) / 2, y + (h - 8) / 2 + 1, 0xFFFFFFFF, false);
                    right -= 3;
                }
                int maxW = right - textX;
                // passt es auch klein nicht, fallen ganze Wörter hinten weg (die Seite selbst nennt den vollen Namen)
                for (int cut = label.lastIndexOf(' '); cut > 0 && font.width(label) * 0.8f > maxW; cut = label.lastIndexOf(' ')) {
                    label = label.substring(0, cut).replaceAll("[ &–-]+$", "");
                }
                if (font.width(label) > maxW && font.width(label) * 0.8f <= maxW) {
                    g.pose().pushPose();
                    g.pose().translate(textX, y + (h - 7) / 2f, 0);
                    g.pose().scale(0.8f, 0.8f, 1f);
                    Ui.draw(g, font, label, 0, 0, color, false);
                    g.pose().popPose();
                } else {
                    drawFitted(g, font, label, textX, y + (h - 8) / 2, maxW, color);
                }
                if (ht > 0.01f && !selected) {
                    g.pose().popPose();
                }
            }
            case ACTION -> {
                Theme t = Theme.c();
                int bg = !this.active ? t.btnDisabled : Ui.mix(t.btn, t.btnHover, ht);
                if (ht > 0.01f && this.active) {
                    // leichter Schein unter dem Knopf beim Drüberfahren
                    Ui.round(g, x - 1, y + 1, w + 2, h + 1, 3, Ui.rgba(accent, 0.18f * ht * in));
                }
                Ui.round(g, x, y, w, h, 2, Ui.fade(bg, in));
                // feine Lichtkante oben
                g.fill(x + 2, y, x + w - 2, y + 1, t.light ? Ui.rgba(0xFFFFFF, 0.5f * in) : Ui.rgba(0xFFFFFF, (0.05f + 0.06f * ht) * in));
                g.fill(x + 1, y + h - 2, x + w - 1, y + h, Ui.fade(t.btnLine, in));
                if (ht > 0.01f) {
                    // Akzentlinie wächst von der Mitte aus
                    int half = (int) ((w - 2) / 2f * ht);
                    g.fill(x + w / 2 - half, y + h - 2, x + w / 2 + half, y + h, 0xFF000000 | accent);
                }
                if (selected) {
                    Ui.round(g, x, y, w, h, 2, (t.light ? 0x30000000 : 0x40000000) | (accent & 0xFFFFFF));
                    Ui.outline(g, x, y, w, h, 2, 0xFF000000 | accent);
                }
                Ui.ripple(g, x, y, w, h, pressX, pressY, pressedAt, accent);
                if (tint != 0) {
                    Ui.round(g, x, y + 2, 2, h - 4, 1, Ui.rgba(tint, (this.active ? 0.95f : 0.4f) * in));
                }
                int textX = x + 7;
                if (tex != null) {
                    drawTex(g, tex, x + 4, y + (h - 16) / 2 - 1, 16, in);
                    textX = x + 24;
                } else if (face != null) {
                    PlayerFaceRenderer.draw(g, face, x + 4, y + (h - 12) / 2 - 1, 12);
                    textX = x + 21;
                } else if (!icon.isEmpty()) {
                    g.renderItem(icon, x + 4, y + (h - 16) / 2 - 1);
                    textX = x + 24;
                }
                String msg = this.active ? getMessage().getString() : getMessage().getString().replaceAll("§.", "");
                int color = Ui.textAlpha(this.active ? t.btnText : t.btnDisabledText, in);
                int right = x + w - 5;
                if (folder) {
                    // Ordner-Pfeil rechts
                    Ui.draw(g, font, "»", right - font.width("»") + (int) (ht * 2), y + (h - 9) / 2, Ui.mix(t.muted, 0xFF000000 | accent, ht), false);
                    right -= font.width("»") + 3;
                }
                if (!sub.isEmpty() && h >= 24) {
                    // Name, darunter klein die Beschreibung: je höher der Knopf, desto mehr Zeilen
                    int rows = Math.max(1, (h - 14) / 9), subW = (int) ((right - textX) / 0.8f);
                    java.util.List<String> small = new java.util.ArrayList<>(WinView.wrap(font, Theme.adapt(sub), subW, detail.isEmpty() ? rows : 1));
                    if (!detail.isEmpty() && small.size() < rows) {
                        small.addAll(WinView.wrap(font, Theme.adapt(detail), subW, rows - small.size()));
                    }
                    subComplete = !small.isEmpty() && !small.get(small.size() - 1).endsWith("…");
                    int ty = y + (h - 11 - small.size() * 9) / 2;
                    int nameW = font.width(msg), roomW = right - textX;
                    if (nameW > roomW && nameW * 0.8f <= roomW) {
                        g.pose().pushPose();
                        g.pose().translate(textX, ty + 1, 0);
                        g.pose().scale(0.8f, 0.8f, 1f);
                        Ui.draw(g, font, msg, 0, 0, color, false);
                        g.pose().popPose();
                    } else {
                        drawFitted(g, font, msg, textX, ty, roomW, color);
                    }
                    g.pose().pushPose();
                    g.pose().translate(textX, ty + 11, 0);
                    g.pose().scale(0.8f, 0.8f, 1f);
                    for (int i = 0; i < small.size(); i++) {
                        Ui.draw(g, font, small.get(i), 0, Math.round(i * 9 / 0.8f), Ui.textAlpha(t.muted, in), false);
                    }
                    g.pose().popPose();
                } else {
                    drawLabel(g, font, msg, textX, y, h, right - textX, color);
                }
            }
            case ICON -> {
                if (ht > 0.01f) {
                    Ui.round(g, x, y, w, h, 3, Ui.rgba(0xFF5555, 0.35f * ht));
                }
                Ui.center(g, font, getMessage(), x + w / 2, y + (h - 8) / 2, Ui.mix(Theme.c().tabText, 0xFFFFFFFF, ht));
            }
        }
    }

    /**
     * Beschriftung für Aktions-Knöpfe: passt sie nicht, wird sie erst verkleinert, dann auf zwei Zeilen umbrochen
     * und erst ganz zum Schluss mit "…" gekürzt – so bleiben Knopf-Namen lesbar.
     */
    private static void drawLabel(GuiGraphics g, Font font, String text, int x, int y, int h, int maxWidth, int color) {
        int full = font.width(text);
        if (full <= maxWidth) {
            Ui.draw(g, font, text, x, y + (h - 9) / 2, color, false);
            return;
        }
        float scale = 0.8f;
        if (full * scale <= maxWidth) {
            g.pose().pushPose();
            g.pose().translate(x, y + (h - 9 * scale) / 2f, 0);
            g.pose().scale(scale, scale, 1f);
            Ui.draw(g, font, text, 0, 0, color, false);
            g.pose().popPose();
            return;
        }
        // zwei Zeilen, verkleinert
        scale = 0.72f;
        int lineW = (int) (maxWidth / scale);
        String first = text;
        String second = "";
        String plain = text;
        int cut = -1;
        for (int i = plain.length() - 1; i > 0; i--) {
            if (plain.charAt(i) == ' ' && font.width(plain.substring(0, i)) <= lineW) {
                cut = i;
                break;
            }
        }
        if (cut > 0) {
            first = plain.substring(0, cut);
            String fmt = lastFormat(first);
            second = fmt + plain.substring(cut + 1);
        } else {
            first = font.plainSubstrByWidth(plain, lineW);
            second = lastFormat(first) + plain.substring(first.length());
        }
        if (font.width(second) > lineW) {
            second = font.plainSubstrByWidth(second, Math.max(0, lineW - font.width("…"))) + "…";
        }
        float lh = 9 * scale;
        float top = y + (h - lh * 2 - 1) / 2f;
        g.pose().pushPose();
        g.pose().translate(x, top, 0);
        g.pose().scale(scale, scale, 1f);
        Ui.draw(g, font, first, 0, 0, color, false);
        Ui.draw(g, font, second, 0, 10, color, false);
        g.pose().popPose();
    }

    /** Letzter Farbcode (§x) einer Zeile – damit die zweite Zeile gleich gefärbt bleibt. */
    private static String lastFormat(String s) {
        String fmt = "";
        for (int i = 0; i < s.length() - 1; i++) {
            if (s.charAt(i) == '§') {
                char c = Character.toLowerCase(s.charAt(i + 1));
                fmt = (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f') || c == 'r' ? "§" + c : fmt + "§" + c;
            }
        }
        return fmt;
    }

    /** Zeichnet Text linksbündig und kürzt ihn mit "…", wenn er nicht passt. */
    private static void drawFitted(GuiGraphics g, Font font, String text, int x, int y, int maxWidth, int color) {
        if (font.width(text) > maxWidth) {
            text = font.plainSubstrByWidth(text, Math.max(0, maxWidth - font.width("…"))) + "…";
        }
        Ui.draw(g, font, text, x, y, color, false);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        this.defaultButtonNarrationText(output);
    }
}
