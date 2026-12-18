package de.citybuild.menu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Inhalt eines Server-Fensters (Kacheln + Fußleiste), unabhängig davon, wo es gezeichnet wird:
 * im Steamland-Menü rechts neben der Seitenleiste oder – als Notlösung – im eigenen Fenster.
 * Besondere Items oben (CUSTOM_DATA steamland_ui = info | search) landen in der Kopfzeile statt als Kachel.
 */
public class WinView {
    record Tile(int slot, ItemStack stack, boolean click, String name, String sub, boolean glow) {
    }

    private static final Pattern NAV = Pattern.compile("(?i)zurück|schließen|seite|weiter|vorherige|nächste|abbrechen|back|close|page|next|previous|cancel|[◀▶«»←→]");
    static final int TILE_H = 30, GAP = 4, FOOT_H = 18;

    int id = -1;
    String title = "";
    private final List<Tile> tiles = new ArrayList<>();
    private final List<Tile> footer = new ArrayList<>();
    /** Kopfzeile: Info-Item (Tooltip) und Such-Befehl mit {q}. */
    ItemStack info = ItemStack.EMPTY;
    String searchCmd = "";
    String searchHint = "";

    private int x, y, w, h, cols, tileW, visRows;
    private int scroll;
    private float scrollAnim;
    long openedAt = System.currentTimeMillis();
    private final java.util.Map<Integer, Float> hover = new java.util.HashMap<>();
    private int pressedSlot = -1;
    private long pressedAt;
    private double pressX, pressY;
    private final int accentDefault;

    public WinView(int accentDefault) {
        this.accentDefault = accentDefault;
    }

    int accent() {
        return Theme.accent(accentDefault);
    }

    /** Neuer Inhalt; bei neuem Titel gleiten die Kacheln neu herein. */
    public void apply(WinPayload p) {
        boolean same = p.title().equals(title) && p.id() == id;
        boolean sameTitle = p.title().equals(title);
        id = p.id();
        title = p.title();
        int rows = Math.max(1, p.rows());
        tiles.clear();
        footer.clear();
        info = ItemStack.EMPTY;
        searchCmd = "";
        searchHint = "";
        List<ItemStack> items = p.items();
        int last = rows - 1;
        boolean footerRow = false;
        if (rows >= 2) {
            for (int s = last * 9; s < rows * 9 && s < items.size(); s++) {
                ItemStack st = items.get(s);
                if (st.isEmpty()) {
                    continue;
                }
                String n = st.getHoverName().getString();
                if (filler(st, n) || NAV.matcher(n.replaceAll("§.", "")).find()) {
                    footerRow = true;
                    break;
                }
            }
        }
        for (int s = 0; s < items.size(); s++) {
            ItemStack st = items.get(s);
            if (st.isEmpty()) {
                continue;
            }
            String n = st.getHoverName().getString();
            if (filler(st, n)) {
                continue;
            }
            CompoundTag ui = uiTag(st);
            if (ui != null && "info".equals(ui.getString("steamland_ui"))) {
                info = st;
                continue;
            }
            if (ui != null && "search".equals(ui.getString("steamland_ui"))) {
                searchCmd = ui.getString("steamland_cmd");
                searchHint = n.replaceAll("§.", "");
                continue;
            }
            String sub = "";
            ItemLore lore = st.get(DataComponents.LORE);
            if (lore != null) {
                for (Component l : lore.lines()) {
                    String ls = l.getString();
                    if (!ls.replaceAll("§.", "").isBlank()) {
                        sub = ls;
                        break;
                    }
                }
            }
            boolean glow = Boolean.TRUE.equals(st.get(DataComponents.ENCHANTMENT_GLINT_OVERRIDE));
            Tile t = new Tile(s, st, (p.clickable() & (1L << s)) != 0, n, sub, glow);
            (footerRow && s / 9 == last ? footer : tiles).add(t);
        }
        if (!sameTitle) {
            scroll = 0;
            scrollAnim = 0;
            openedAt = System.currentTimeMillis();
            hover.clear();
        } else if (!same) {
            hover.clear();
        }
    }

    private static CompoundTag uiTag(ItemStack st) {
        CustomData cd = st.get(DataComponents.CUSTOM_DATA);
        if (cd == null) {
            return null;
        }
        CompoundTag t = cd.copyTag();
        return t.contains("steamland_ui") ? t : null;
    }

    private static boolean filler(ItemStack st, String name) {
        String path = BuiltInRegistries.ITEM.getKey(st.getItem()).getPath();
        return path.endsWith("glass_pane") && name.replaceAll("§.", "").isBlank();
    }

    /** Wie hoch wäre das Fenster gerne (für das eigene Fenster)? */
    int wantedHeight(int width) {
        int c = Math.max(1, (width - 16 + GAP) / (170 + GAP));
        int gridRows = Math.max(1, (tiles.size() + c - 1) / c);
        return 6 + gridRows * (TILE_H + GAP) + (footer.isEmpty() ? 6 : FOOT_H + 12);
    }

    /** Bereich festlegen, in dem gezeichnet wird. */
    void layout(int x, int y, int w, int h, int minTile) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
        cols = Math.max(1, (w + GAP) / (minTile + GAP));
        tileW = (w - (cols - 1) * GAP) / cols;
        int foot = footer.isEmpty() ? 0 : FOOT_H + 10;
        visRows = Math.max(1, (h - foot + GAP) / (TILE_H + GAP));
        int gridRows = Math.max(1, (tiles.size() + cols - 1) / cols);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, gridRows - visRows)));
    }

    private int gridTop() {
        return y;
    }

    private int gridBottom() {
        return y + visRows * (TILE_H + GAP) - GAP;
    }

    private int[] rect(int index) {
        float r = index / cols - scrollAnim;
        int c = index % cols;
        if (r <= -1 || r >= visRows) {
            return null;
        }
        return new int[]{x + c * (tileW + GAP), y + Math.round(r * (TILE_H + GAP)), tileW, TILE_H};
    }

    private int[] footRect(int index) {
        int n = footer.size();
        int bw = Math.min(150, (w - (n - 1) * GAP) / Math.max(1, n));
        int total = n * bw + (n - 1) * GAP;
        int fx = x + (w - total) / 2 + index * (bw + GAP);
        return new int[]{fx, y + h - FOOT_H, bw, FOOT_H};
    }

    private static boolean in(int[] r, double mx, double my) {
        return r != null && mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3];
    }

    boolean contains(double mx, double my) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0 && button != 1) {
            return false;
        }
        Tile hit = null;
        for (int i = 0; i < tiles.size() && hit == null; i++) {
            if (my >= gridTop() && my < gridBottom() && in(rect(i), mx, my)) {
                hit = tiles.get(i);
            }
        }
        for (int i = 0; i < footer.size() && hit == null; i++) {
            if (in(footRect(i), mx, my)) {
                hit = footer.get(i);
            }
        }
        if (hit == null) {
            return false;
        }
        if (hit.click()) {
            pressedSlot = hit.slot();
            pressedAt = System.currentTimeMillis();
            pressX = mx;
            pressY = my;
            if (Minecraft.getInstance().getConnection() != null) {
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                PacketDistributor.sendToServer(new WinClickPayload(id, hit.slot(), (button == 1 ? 1 : 0) | (Screen.hasShiftDown() ? 2 : 0)));
            }
        }
        return true;
    }

    public boolean mouseScrolled(double sy) {
        int gridRows = Math.max(1, (tiles.size() + cols - 1) / Math.max(1, cols));
        scroll = Math.max(0, Math.min(scroll - (int) Math.signum(sy), Math.max(0, gridRows - visRows)));
        return true;
    }

    /** Server Bescheid geben, dass das Fenster zu ist. */
    void close() {
        if (id >= 0 && Minecraft.getInstance().getConnection() != null) {
            PacketDistributor.sendToServer(new WinClickPayload(id, -1, 0));
        }
        id = -1;
    }

    /** Suche aus der Kopfzeile an den Server schicken. */
    void search(String q) {
        if (searchCmd.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            // leere Suche = Filter zurücksetzen (Befehl ohne Begriff)
            String cmd = (searchCmd.contains("{q}") ? searchCmd.replace("{q}", q.trim()) : searchCmd + " " + q.trim()).trim();
            mc.player.connection.sendCommand(cmd.startsWith("/") ? cmd.substring(1) : cmd);
        }
    }

    /** Zeichnen; liefert das Item unter der Maus (für den Tooltip) oder EMPTY. */
    ItemStack render(GuiGraphics g, Font font, int mouseX, int mouseY, float dt) {
        scrollAnim = Ui.approach(scrollAnim, scroll, 16f, dt);
        Theme t = Theme.c();
        ItemStack hoverStack = ItemStack.EMPTY;
        g.enableScissor(x - 4, gridTop() - 2, x + w + 4, gridBottom() + 2);
        for (int i = 0; i < tiles.size(); i++) {
            int[] r = rect(i);
            if (r == null) {
                continue;
            }
            float appear = Ui.since(openedAt + Math.min(260, i * 14L), 220);
            boolean hv = mouseY >= gridTop() && mouseY < gridBottom() && in(r, mouseX, mouseY);
            drawTile(g, font, tiles.get(i), r, hv && tiles.get(i).click(), false, t, appear, dt);
            if (hv) {
                hoverStack = tiles.get(i).stack();
            }
        }
        g.disableScissor();
        if (!footer.isEmpty()) {
            g.fill(x, y + h - FOOT_H - 6, x + w, y + h - FOOT_H - 5, t.border);
        }
        for (int i = 0; i < footer.size(); i++) {
            int[] r = footRect(i);
            boolean hv = in(r, mouseX, mouseY);
            drawTile(g, font, footer.get(i), r, hv && footer.get(i).click(), true, t, Ui.since(openedAt + 80, 220), dt);
            if (hv) {
                hoverStack = footer.get(i).stack();
            }
        }
        int gridRows = (tiles.size() + cols - 1) / Math.max(1, cols);
        if (gridRows > visRows) {
            int trackH = gridBottom() - gridTop();
            int barH = Math.max(12, trackH * visRows / gridRows);
            int barY = gridTop() + (int) ((trackH - barH) * scrollAnim / Math.max(1, gridRows - visRows));
            Ui.round(g, x + w + 2, gridTop(), 2, trackH, 1, t.hoverBg);
            Ui.round(g, x + w + 2, barY, 2, barH, 1, 0xFF000000 | accent());
        }
        if (tiles.isEmpty() && footer.isEmpty()) {
            g.drawCenteredString(font, Theme.adapt("§7…"), x + w / 2, y + h / 2, t.muted);
        }
        return hoverStack;
    }

    private void drawTile(GuiGraphics g, Font font, Tile tile, int[] r, boolean hovered, boolean compact, Theme t, float appear, float dt) {
        float ht = Ui.approach(hover.getOrDefault(tile.slot(), 0f), hovered ? 1f : 0f, 14f, dt);
        hover.put(tile.slot(), ht);
        int acc = accent();
        int tx0 = r[0], ty = r[1] - Math.round(ht), tw = r[2], th = r[3];
        if (appear < 1f) {
            ty += Math.round((1 - appear) * 6);
        }
        if (tile.click() && ht > 0.01f) {
            Ui.round(g, tx0 - 1, ty + 2, tw + 2, th, 3, Ui.rgba(acc, 0.20f * ht * appear));
        }
        int bg = tile.click() ? Ui.mix(t.btn, t.btnHover, ht) : t.hoverBg;
        Ui.round(g, tx0, ty, tw, th, 3, Ui.fade(bg, appear));
        if (tile.click()) {
            g.fill(tx0 + 2, ty, tx0 + tw - 2, ty + 1, t.light ? Ui.rgba(0xFFFFFF, 0.5f * appear) : Ui.rgba(0xFFFFFF, (0.05f + 0.06f * ht) * appear));
            g.fill(tx0 + 1, ty + th - 2, tx0 + tw - 1, ty + th, Ui.fade(t.btnLine, appear));
            int half = (int) ((tw - 2) / 2f * ht);
            if (half > 0) {
                g.fill(tx0 + tw / 2 - half, ty + th - 2, tx0 + tw / 2 + half, ty + th, 0xFF000000 | acc);
            }
        }
        if (tile.glow()) {
            float pulse = Ui.animated() ? 0.55f + 0.45f * (float) Math.sin(System.currentTimeMillis() / 380.0 + tile.slot()) : 1f;
            Ui.outline(g, tx0, ty, tw, th, 3, Ui.rgba(acc, pulse));
        }
        if (tile.slot() == pressedSlot) {
            Ui.ripple(g, tx0, ty, tw, th, pressX, pressY, pressedAt, acc);
        }
        if (appear > 0.25f) {
            int iy = ty + (th - 16) / 2 - (tile.click() ? 1 : 0);
            g.pose().pushPose();
            float s = (0.6f + 0.4f * Ui.back(appear)) * (1f + 0.08f * ht);
            g.pose().translate(tx0 + 4 + 8, iy + 8, 0);
            g.pose().scale(s, s, 1f);
            g.renderItem(tile.stack(), -8, -8);
            g.renderItemDecorations(font, tile.stack(), -8, -8);
            g.pose().popPose();
        }
        int tx = tx0 + 24 + Math.round(ht * 2), maxW = tw - 28;
        String name = fit(font, tile.name(), maxW);
        int nameColor = Ui.textAlpha(tile.click() ? t.btnText : t.text, appear);
        if (compact || tile.sub().isEmpty()) {
            g.drawString(font, Theme.adapt(name), tx, ty + (th - 8) / 2, nameColor, false);
        } else {
            g.drawString(font, Theme.adapt(name), tx, ty + 5, nameColor, false);
            g.drawString(font, Theme.adapt(fit(font, tile.sub(), maxW)), tx, ty + 16, Ui.textAlpha(t.muted, appear), false);
        }
    }

    static String fit(Font font, String s, int maxW) {
        if (font.width(s) <= maxW) {
            return s;
        }
        return font.plainSubstrByWidth(s, Math.max(0, maxW - font.width("…"))) + "§r…";
    }
}
