package de.citybuild.menu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Flacher, moderner Button im Stil des CityBuild-Menüs (Tabs, Aktionen, Icon-Buttons). */
public class FlatButton extends AbstractButton {
    public enum Style { TAB, ACTION, ICON }

    private final Runnable action;
    private final ItemStack icon;
    private final Style style;
    private final int accent;
    private boolean selected;
    private PlayerSkin face;
    private boolean folder;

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

    public FlatButton face(PlayerSkin skin) {
        this.face = skin;
        return this;
    }

    @Override
    public void onPress() {
        action.run();
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        Font font = Minecraft.getInstance().font;
        int x = getX();
        int y = getY();
        int w = getWidth();
        int h = getHeight();
        boolean hover = isHoveredOrFocused() && this.active;

        switch (style) {
            case TAB -> {
                Theme t = Theme.c();
                if (selected) {
                    g.fill(x, y, x + w, y + h, t.highlight);
                    g.fill(x, y, x + 3, y + h, 0xFF000000 | accent);
                } else if (hover) {
                    g.fill(x, y, x + w, y + h, t.hoverBg);
                }
                int textX = x + 8;
                if (!icon.isEmpty() && h >= 16) {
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
                int color = selected ? t.tabSelected : (hover ? t.btnText : t.tabText);
                String label = getMessage().getString();
                int maxW = x + w - 4 - textX;
                if (font.width(label) > maxW && font.width(label) * 0.8f <= maxW) {
                    g.pose().pushPose();
                    g.pose().translate(textX, y + (h - 7) / 2f, 0);
                    g.pose().scale(0.8f, 0.8f, 1f);
                    g.drawString(font, label, 0, 0, color, false);
                    g.pose().popPose();
                } else {
                    drawFitted(g, font, label, textX, y + (h - 8) / 2, maxW, color);
                }
            }
            case ACTION -> {
                Theme t = Theme.c();
                int bg = !this.active ? t.btnDisabled : (hover ? t.btnHover : t.btn);
                g.fill(x, y, x + w, y + h, bg);
                g.fill(x, y + h - 2, x + w, y + h, hover ? (0xFF000000 | accent) : t.btnLine);
                if (selected) {
                    g.fill(x, y, x + w, y + h, (t.light ? 0x30000000 : 0x40000000) | (accent & 0xFFFFFF));
                    g.renderOutline(x, y, w, h, 0xFF000000 | accent);
                }
                int textX = x + 7;
                if (face != null) {
                    PlayerFaceRenderer.draw(g, face, x + 4, y + (h - 12) / 2 - 1, 12);
                    textX = x + 21;
                } else if (!icon.isEmpty()) {
                    g.renderItem(icon, x + 4, y + (h - 16) / 2 - 1);
                    textX = x + 24;
                }
                String msg = this.active ? getMessage().getString() : getMessage().getString().replaceAll("§.", "");
                int color = this.active ? t.btnText : t.btnDisabledText;
                int right = x + w - 5;
                if (folder) {
                    // Ordner-Pfeil rechts
                    g.drawString(font, "»", right - font.width("»"), y + (h - 9) / 2, hover ? (0xFF000000 | accent) : t.muted, false);
                    right -= font.width("»") + 3;
                }
                drawLabel(g, font, msg, textX, y, h, right - textX, color);
            }
            case ICON -> {
                if (hover) {
                    g.fill(x, y, x + w, y + h, 0x40FF5555);
                }
                g.drawCenteredString(font, getMessage(), x + w / 2, y + (h - 8) / 2, hover ? 0xFFFFFFFF : Theme.c().tabText);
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
            g.drawString(font, text, x, y + (h - 9) / 2, color, false);
            return;
        }
        float scale = 0.8f;
        if (full * scale <= maxWidth) {
            g.pose().pushPose();
            g.pose().translate(x, y + (h - 9 * scale) / 2f, 0);
            g.pose().scale(scale, scale, 1f);
            g.drawString(font, text, 0, 0, color, false);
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
        g.drawString(font, first, 0, 0, color, false);
        g.drawString(font, second, 0, 10, color, false);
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
        g.drawString(font, text, x, y, color, false);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        this.defaultButtonNarrationText(output);
    }
}
