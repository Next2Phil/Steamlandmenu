package de.citybuild.menu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Server-Menüs (Shop, Berufe, Häuser, Regeln …) im Stil des Steamland-Menüs statt als Truhe.
 * Der Steamland Core schickt den Inhalt; Klicks gehen an den Server zurück – die Logik bleibt komplett serverseitig.
 */
public class WinScreen extends Screen {
    private record Tile(int slot, ItemStack stack, boolean click, String name, String sub, boolean glow) {
    }

    private static final Pattern NAV = Pattern.compile("(?i)zurück|schließen|seite|weiter|vorherige|nächste|abbrechen|back|close|page|next|previous|cancel|[◀▶«»←→]");
    private static final int HEADER = 24, TILE_H = 30, GAP = 4, FOOT_H = 18;
    private static final int ACCENT = 0xE0A54A;

    private int id, rows;
    private String winTitle = "";
    private final List<Tile> tiles = new ArrayList<>();
    private final List<Tile> footer = new ArrayList<>();
    private int scroll;
    private int left, top, panelW, panelH, cols, tileW, visRows;
    private long openedAt = System.currentTimeMillis();
    private final long panelAt = System.currentTimeMillis();
    private final java.util.Map<Integer, Float> hover = new java.util.HashMap<>();
    private float scrollAnim;
    private long lastFrame;
    private int pressedSlot = -1;
    private long pressedAt;
    private double pressX, pressY;

    public WinScreen(WinPayload p) {
        super(Component.literal("Steamland"));
        apply(p);
    }

    /** Neuer Inhalt vom Server (z. B. nach einem Klick oder Seitenwechsel). */
    public void update(WinPayload p) {
        boolean same = p.title().equals(winTitle);
        apply(p);
        if (!same) {
            scroll = 0;
            scrollAnim = 0;
            openedAt = System.currentTimeMillis();
            hover.clear();
        }
        rebuildWidgets();
    }

    private static boolean filler(ItemStack st, String name) {
        String path = BuiltInRegistries.ITEM.getKey(st.getItem()).getPath();
        return path.endsWith("glass_pane") && name.replaceAll("§.", "").isBlank();
    }

    private void apply(WinPayload p) {
        id = p.id();
        rows = Math.max(1, p.rows());
        winTitle = p.title();
        tiles.clear();
        footer.clear();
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
    }

    @Override
    protected void init() {
        panelW = Math.min(600, this.width - 16);
        cols = Math.max(1, (panelW - 16 + GAP) / (170 + GAP));
        tileW = (panelW - 16 - (cols - 1) * GAP) / cols;
        int gridRows = Math.max(1, (tiles.size() + cols - 1) / cols);
        int foot = footer.isEmpty() ? 6 : FOOT_H + 12;
        int want = HEADER + 6 + gridRows * (TILE_H + GAP) + foot;
        panelH = Math.max(90, Math.min(this.height - 16, want));
        visRows = Math.max(1, (panelH - HEADER - 6 - foot) / (TILE_H + GAP));
        scroll = Math.max(0, Math.min(scroll, Math.max(0, gridRows - visRows)));
        left = (this.width - panelW) / 2;
        top = (this.height - panelH) / 2;
        addRenderableWidget(new FlatButton(left + panelW - 24, top + 4, 18, 16, Component.literal("✕"), ItemStack.EMPTY,
                FlatButton.Style.ICON, ACCENT, this::onClose));
    }

    /** Kachel-Rechteck mit weichem Scrollen; null = gerade nicht sichtbar. */
    private int[] rect(int index) {
        float r = index / cols - scrollAnim;
        int c = index % cols;
        if (r <= -1 || r >= visRows) {
            return null;
        }
        return new int[]{left + 8 + c * (tileW + GAP), top + HEADER + 6 + Math.round(r * (TILE_H + GAP)), tileW, TILE_H};
    }

    private int gridTop() {
        return top + HEADER + 6;
    }

    private int gridBottom() {
        return gridTop() + visRows * (TILE_H + GAP) - GAP;
    }

    private int[] footRect(int index) {
        int n = footer.size();
        int w = Math.min(150, (panelW - 16 - (n - 1) * GAP) / Math.max(1, n));
        int total = n * w + (n - 1) * GAP;
        int x = left + (panelW - total) / 2 + index * (w + GAP);
        return new int[]{x, top + panelH - FOOT_H - 6, w, FOOT_H};
    }

    private static boolean in(int[] r, double mx, double my) {
        return r != null && mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3];
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0 || button == 1) {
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
            if (hit != null) {
                if (hit.click) {
                    pressedSlot = hit.slot;
                    pressedAt = System.currentTimeMillis();
                    pressX = mx;
                    pressY = my;
                }
                if (hit.click && Minecraft.getInstance().getConnection() != null) {
                    Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                    PacketDistributor.sendToServer(new WinClickPayload(id, hit.slot, (button == 1 ? 1 : 0) | (hasShiftDown() ? 2 : 0)));
                }
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        int gridRows = Math.max(1, (tiles.size() + cols - 1) / Math.max(1, cols));
        scroll = Math.max(0, Math.min(scroll - (int) Math.signum(sy), Math.max(0, gridRows - visRows)));
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (this.minecraft != null && this.minecraft.options.keyInventory.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void removed() {
        if (Minecraft.getInstance().getConnection() != null) {
            PacketDistributor.sendToServer(new WinClickPayload(id, -1, 0));
        }
        super.removed();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // gezeichnet in render() (wegen der Öffnen-Animation)
    }

    private int accent() {
        return Theme.accent(ACCENT);
    }

    private void drawTile(GuiGraphics g, Tile tile, int[] r, boolean hovered, boolean compact, Theme t, float appear, float dt) {
        float ht = Ui.approach(hover.getOrDefault(tile.slot, 0f), hovered ? 1f : 0f, 14f, dt);
        hover.put(tile.slot, ht);
        int acc = accent();
        int x = r[0], y = r[1] - Math.round(ht), w = r[2], h = r[3];
        if (appear < 1f) {
            y += Math.round((1 - appear) * 6);
        }
        if (tile.click && ht > 0.01f) {
            Ui.round(g, x - 1, y + 2, w + 2, h, 3, Ui.rgba(acc, 0.20f * ht * appear));
        }
        int bg = tile.click ? Ui.mix(t.btn, t.btnHover, ht) : t.hoverBg;
        Ui.round(g, x, y, w, h, 3, Ui.fade(bg, appear));
        if (tile.click) {
            g.fill(x + 2, y, x + w - 2, y + 1, t.light ? Ui.rgba(0xFFFFFF, 0.5f * appear) : Ui.rgba(0xFFFFFF, (0.05f + 0.06f * ht) * appear));
            g.fill(x + 1, y + h - 2, x + w - 1, y + h, Ui.fade(t.btnLine, appear));
            int half = (int) ((w - 2) / 2f * ht);
            if (half > 0) {
                g.fill(x + w / 2 - half, y + h - 2, x + w / 2 + half, y + h, 0xFF000000 | acc);
            }
        }
        if (tile.glow) {
            float pulse = Ui.animated() ? 0.55f + 0.45f * (float) Math.sin(System.currentTimeMillis() / 380.0 + tile.slot) : 1f;
            Ui.outline(g, x, y, w, h, 3, Ui.rgba(acc, pulse));
        }
        if (tile.slot == pressedSlot) {
            Ui.ripple(g, x, y, w, h, pressX, pressY, pressedAt, acc);
        }
        if (appear > 0.25f) {
            int iy = y + (h - 16) / 2 - (tile.click ? 1 : 0);
            g.pose().pushPose();
            float s = (0.6f + 0.4f * Ui.back(appear)) * (1f + 0.08f * ht);
            g.pose().translate(x + 4 + 8, iy + 8, 0);
            g.pose().scale(s, s, 1f);
            g.renderItem(tile.stack, -8, -8);
            g.renderItemDecorations(this.font, tile.stack, -8, -8);
            g.pose().popPose();
        }
        int tx = x + 24 + Math.round(ht * 2), maxW = w - 28;
        String name = fit(tile.name, maxW);
        int nameColor = Ui.textAlpha(tile.click ? t.btnText : t.text, appear);
        if (compact || tile.sub.isEmpty()) {
            g.drawString(this.font, Theme.adapt(name), tx, y + (h - 8) / 2, nameColor, false);
        } else {
            g.drawString(this.font, Theme.adapt(name), tx, y + 5, nameColor, false);
            g.drawString(this.font, Theme.adapt(fit(tile.sub, maxW)), tx, y + 16, Ui.textAlpha(t.muted, appear), false);
        }
    }

    private String fit(String s, int maxW) {
        if (this.font.width(s) <= maxW) {
            return s;
        }
        return this.font.plainSubstrByWidth(s, Math.max(0, maxW - this.font.width("…"))) + "§r…";
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        long now = System.currentTimeMillis();
        float dt = lastFrame == 0 ? 0f : Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;
        scrollAnim = Ui.approach(scrollAnim, scroll, 16f, dt);
        super.renderBackground(g, mouseX, mouseY, partialTick);
        Ui.begin(g, panelAt, this.width / 2, this.height / 2);
        Theme t = Theme.c();
        Ui.panel(g, left, top, panelW, panelH, HEADER, 0, t, accent());
        if (!footer.isEmpty()) {
            g.fill(left + 6, top + panelH - FOOT_H - 12, left + panelW - 6, top + panelH - FOOT_H - 11, t.border);
        }
        super.render(g, mouseX, mouseY, partialTick);
        String ti = winTitle.replaceAll("§[08]", "");
        float tin = Ui.since(openedAt, 240);
        g.drawString(this.font, fit("▣ " + ti, panelW - 40), left + 8 + Math.round((1 - tin) * 8), top + 8, Ui.textAlpha(t.tabSelected, tin), !t.light);
        Tile hoverTile = null;
        g.enableScissor(left + 4, gridTop() - 2, left + panelW - 4, gridBottom() + 2);
        for (int i = 0; i < tiles.size(); i++) {
            int[] r = rect(i);
            if (r == null) {
                continue;
            }
            float appear = Ui.since(openedAt + Math.min(260, i * 14L), 220);
            boolean h = mouseY >= gridTop() && mouseY < gridBottom() && in(r, mouseX, mouseY);
            drawTile(g, tiles.get(i), r, h && tiles.get(i).click, false, t, appear, dt);
            if (h) {
                hoverTile = tiles.get(i);
            }
        }
        g.disableScissor();
        for (int i = 0; i < footer.size(); i++) {
            int[] r = footRect(i);
            boolean h = in(r, mouseX, mouseY);
            drawTile(g, footer.get(i), r, h && footer.get(i).click, true, t, Ui.since(openedAt + 80, 220), dt);
            if (h) {
                hoverTile = footer.get(i);
            }
        }
        int gridRows = (tiles.size() + cols - 1) / Math.max(1, cols);
        if (gridRows > visRows) {
            int trackTop = gridTop(), trackH = visRows * (TILE_H + GAP) - GAP;
            int barH = Math.max(12, trackH * visRows / gridRows);
            int barY = trackTop + (int) ((trackH - barH) * scrollAnim / Math.max(1, gridRows - visRows));
            Ui.round(g, left + panelW - 5, trackTop, 2, trackH, 1, t.hoverBg);
            Ui.round(g, left + panelW - 5, barY, 2, barH, 1, 0xFF000000 | accent());
        }
        if (tiles.isEmpty() && footer.isEmpty()) {
            g.drawCenteredString(this.font, Theme.adapt("§7…"), left + panelW / 2, top + panelH / 2, t.muted);
        }
        Ui.end(g);
        if (hoverTile != null) {
            g.renderTooltip(this.font, hoverTile.stack, mouseX, mouseY);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
