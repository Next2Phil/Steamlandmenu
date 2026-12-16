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
            openedAt = System.currentTimeMillis();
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

    private int[] rect(int index) {
        int r = index / cols - scroll, c = index % cols;
        if (r < 0 || r >= visRows) {
            return null;
        }
        return new int[]{left + 8 + c * (tileW + GAP), top + HEADER + 6 + r * (TILE_H + GAP), tileW, TILE_H};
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
                if (in(rect(i), mx, my)) {
                    hit = tiles.get(i);
                }
            }
            for (int i = 0; i < footer.size() && hit == null; i++) {
                if (in(footRect(i), mx, my)) {
                    hit = footer.get(i);
                }
            }
            if (hit != null) {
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
        scroll -= (int) Math.signum(sy);
        rebuildWidgets();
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
        super.renderBackground(g, mouseX, mouseY, partialTick);
        Theme t = Theme.c();
        g.fill(left + 3, top + 3, left + panelW + 3, top + panelH + 3, 0x50000000);
        g.fill(left, top, left + panelW, top + panelH, t.panel);
        g.fill(left, top, left + panelW, top + HEADER, t.header);
        g.fill(left, top + HEADER, left + panelW, top + HEADER + 1, t.border);
        ThemeFx.render(g, left, top, panelW, panelH, t, System.currentTimeMillis());
        g.renderOutline(left, top, panelW, panelH, t.btnLine | 0xFF000000);
        if (!footer.isEmpty()) {
            g.fill(left + 6, top + panelH - FOOT_H - 12, left + panelW - 6, top + panelH - FOOT_H - 11, t.border);
        }
    }

    private void drawTile(GuiGraphics g, Tile tile, int[] r, boolean hover, boolean compact, Theme t, float appear) {
        int x = r[0], y = r[1], w = r[2], h = r[3];
        int bg = tile.click ? (hover ? t.btnHover : t.btn) : t.hoverBg;
        g.fill(x, y, x + w, y + h, bg);
        if (tile.click) {
            g.fill(x, y + h - 2, x + w, y + h, hover ? (0xFF000000 | ACCENT) : t.btnLine);
        }
        if (tile.glow) {
            g.renderOutline(x, y, w, h, 0xFF000000 | ACCENT);
        }
        int iy = y + (h - 16) / 2 - (tile.click ? 1 : 0);
        g.pose().pushPose();
        float s = 0.6f + 0.4f * appear;
        g.pose().translate(x + 4 + 8, iy + 8, 0);
        g.pose().scale(s, s, 1f);
        g.renderItem(tile.stack, -8, -8);
        g.renderItemDecorations(this.font, tile.stack, -8, -8);
        g.pose().popPose();
        int tx = x + 24, maxW = w - 28;
        String name = fit(tile.name, maxW);
        int nameColor = tile.click ? t.btnText : t.text;
        if (compact || tile.sub.isEmpty()) {
            g.drawString(this.font, Theme.adapt(name), tx, y + (h - 8) / 2, nameColor, false);
        } else {
            g.drawString(this.font, Theme.adapt(name), tx, y + 5, nameColor, false);
            g.drawString(this.font, Theme.adapt(fit(tile.sub, maxW)), tx, y + 16, t.muted, false);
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
        super.render(g, mouseX, mouseY, partialTick);
        Theme t = Theme.c();
        String ti = winTitle.replaceAll("§[08]", "");
        g.drawString(this.font, fit("▣ " + ti, panelW - 40), left + 8, top + 8, t.tabSelected, !t.light);
        float appear = Math.min(1f, (System.currentTimeMillis() - openedAt) / 160f);
        Tile hover = null;
        for (int i = 0; i < tiles.size(); i++) {
            int[] r = rect(i);
            if (r == null) {
                continue;
            }
            boolean h = in(r, mouseX, mouseY);
            drawTile(g, tiles.get(i), r, h && tiles.get(i).click, false, t, appear);
            if (h) {
                hover = tiles.get(i);
            }
        }
        for (int i = 0; i < footer.size(); i++) {
            int[] r = footRect(i);
            boolean h = in(r, mouseX, mouseY);
            drawTile(g, footer.get(i), r, h && footer.get(i).click, true, t, appear);
            if (h) {
                hover = footer.get(i);
            }
        }
        int gridRows = (tiles.size() + cols - 1) / Math.max(1, cols);
        if (gridRows > visRows) {
            int trackTop = top + HEADER + 6, trackH = visRows * (TILE_H + GAP) - GAP;
            int barH = Math.max(12, trackH * visRows / gridRows);
            int barY = trackTop + (trackH - barH) * scroll / Math.max(1, gridRows - visRows);
            g.fill(left + panelW - 5, trackTop, left + panelW - 3, trackTop + trackH, t.hoverBg);
            g.fill(left + panelW - 5, barY, left + panelW - 3, barY + barH, 0xFF000000 | ACCENT);
        }
        if (tiles.isEmpty() && footer.isEmpty()) {
            g.drawCenteredString(this.font, Theme.adapt("§7…"), left + panelW / 2, top + panelH / 2, t.muted);
        }
        if (hover != null) {
            g.renderTooltip(this.font, hover.stack, mouseX, mouseY);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
