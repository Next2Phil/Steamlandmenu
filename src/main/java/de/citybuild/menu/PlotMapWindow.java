package de.citybuild.menu;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Grundstücks-Karte: eigene, fremde und freie Chunks mit Claim-Preis. Daten kommen als Info "plotmap" vom Server. */
public class PlotMapWindow extends Window {
    // Codes wie im Server (PlotMap.java)
    static final int WILD = 0, OWN = 1, CITY = 2, LOT_FREE = 3, LOT = 4, SALE = 5, ALLY = 6, OUTSIDE = 7, NOLAND = 8, CORRIDOR = 9, FOREIGN = 10, ROAD = -1;
    private static final int[] FOREIGN_COLORS = {0xC0453A, 0xB5533C, 0xC94A6B, 0xA83E52, 0xD0603A, 0xB0405E, 0xC25A48, 0x9E3A3A};
    private static final int PAN = 8;
    private static final int SIDE_W = 150;

    private final JsonObject d;
    private final int r, size, cx, cz;
    private final int[] cells;
    private final long[] prices;
    private final List<String> owners = new ArrayList<>();
    private int gx, gy, cell, hover = -1;

    private PlotMapWindow(Screen parent, JsonObject d) {
        super(parent, Component.literal(Lang.tr("citybuildmenu.plotmap.title")));
        this.d = d;
        this.r = d.get("r").getAsInt();
        this.size = 2 * r + 1;
        this.cx = d.get("cx").getAsInt();
        this.cz = d.get("cz").getAsInt();
        JsonArray c = d.getAsJsonArray("cells"), p = d.getAsJsonArray("prices");
        cells = new int[c.size()];
        prices = new long[c.size()];
        for (int i = 0; i < cells.length; i++) {
            cells[i] = c.get(i).getAsInt();
            prices[i] = i < p.size() ? p.get(i).getAsLong() : 0;
        }
        for (var e : d.getAsJsonArray("owners")) {
            owners.add(e.getAsString());
        }
    }

    static void show(JsonObject o) {
        Minecraft.getInstance().setScreen(new PlotMapWindow(host(PlotMapWindow.class), o));
    }

    /** Karte anfordern (Server antwortet mit "plotmap"). */
    static void request() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.connection.sendCommand("grundstueckskarte");
        }
    }

    @Override
    protected Size size() {
        return Size.L;
    }

    @Override
    protected int wantHeight() {
        return 340;
    }

    @Override
    protected String icon() {
        return "⌂";
    }

    @Override
    protected String path() {
        return Lang.tr("citybuildmenu.plotmap.path");
    }

    @Override
    protected void build() {
        int avail = Math.min(bodyBottom() - bodyTop(), bodyWidth() - SIDE_W - 10);
        cell = Math.max(4, avail / size);
        gx = bodyLeft();
        gy = bodyTop() + (bodyBottom() - bodyTop() - cell * size) / 2;
        footButton("◀", ItemStack.EMPTY, () -> pan(-PAN, 0)).tip(Lang.tr("citybuildmenu.plotmap.pan"));
        footButton("▲", ItemStack.EMPTY, () -> pan(0, -PAN)).tip(Lang.tr("citybuildmenu.plotmap.pan"));
        footButton("▼", ItemStack.EMPTY, () -> pan(0, PAN)).tip(Lang.tr("citybuildmenu.plotmap.pan"));
        footButton("▶", ItemStack.EMPTY, () -> pan(PAN, 0)).tip(Lang.tr("citybuildmenu.plotmap.pan"));
        footButton("⌖ " + Lang.tr("citybuildmenu.plotmap.center"), ItemStack.EMPTY, () -> command("grundstueckskarte"));
        footMain(Lang.tr("citybuildmenu.version.ok"), this::onClose);
    }

    private void pan(int dx, int dz) {
        command("grundstueckskarte " + (cx + dx) + " " + (cz + dz));
    }

    private int color(int code) {
        return 0xFF000000 | switch (code) {
            case WILD -> 0x5E6B55;
            case OWN -> Theme.safe(0xFF4CC24C) & 0xFFFFFF;
            case ALLY -> 0x2E8B57;
            case CITY -> 0xD9A520;
            case LOT_FREE -> 0x5AB8E0;
            case LOT -> 0x2F6F8F;
            case SALE -> 0xE8D44D;
            case CORRIDOR -> 0xE07B28;
            case ROAD -> 0x9AA0A6;
            case OUTSIDE, NOLAND -> 0x1A1A1A;
            default -> Theme.safe(0xFF000000 | FOREIGN_COLORS[(code - FOREIGN) % FOREIGN_COLORS.length]) & 0xFFFFFF;
        };
    }

    private String describe(int code, long price) {
        return switch (code) {
            case WILD -> "§a" + Lang.tr("citybuildmenu.plotmap.wild") + "\n§7" + Lang.tr("citybuildmenu.plotmap.price") + " §6"
                    + (d.get("free").getAsInt() > 0 ? Lang.tr("citybuildmenu.plotmap.gratis") : LedgerWindow.money(price));
            case OWN -> "§a" + Lang.tr("citybuildmenu.plotmap.own");
            case ALLY -> "§2" + Lang.tr("citybuildmenu.plotmap.ally");
            case CITY -> "§6" + Lang.tr("citybuildmenu.plotmap.city");
            case LOT_FREE -> "§b" + Lang.tr("citybuildmenu.plotmap.lotfree");
            case LOT -> "§3" + Lang.tr("citybuildmenu.plotmap.lot");
            case SALE -> "§e" + Lang.tr("citybuildmenu.plotmap.sale");
            case ROAD -> "§7" + Lang.tr("citybuildmenu.plotmap.road");
            case CORRIDOR -> "§6" + Lang.tr("citybuildmenu.plotmap.corridor");
            case OUTSIDE -> "§8" + Lang.tr("citybuildmenu.plotmap.outside");
            case NOLAND -> "§8" + Lang.tr("citybuildmenu.plotmap.noland");
            default -> {
                int i = code - FOREIGN;
                yield "§c" + Lang.tr("citybuildmenu.plotmap.foreign") + "\n§f" + (i >= 0 && i < owners.size() ? owners.get(i) : "?");
            }
        };
    }

    @Override
    protected void renderBody(GuiGraphics g, int mx, int my, float pt) {
        Theme t = Theme.c();
        hover = -1;
        Ui.round(g, gx - 2, gy - 2, cell * size + 4, cell * size + 4, 3, Ui.mix(t.panel, 0xFF000000, 0.35f) | 0xFF000000);
        for (int z = 0; z < size; z++) {
            for (int x = 0; x < size; x++) {
                int i = z * size + x;
                int x0 = gx + x * cell, y0 = gy + z * cell;
                int col = color(cells[i]);
                boolean hov = mx >= x0 && mx < x0 + cell && my >= y0 && my < y0 + cell;
                if (hov) {
                    hover = i;
                    col = Ui.mix(col, 0xFFFFFFFF, 0.3f) | 0xFF000000;
                }
                g.fill(x0, y0, x0 + cell - (cell > 5 ? 1 : 0), y0 + cell - (cell > 5 ? 1 : 0), col);
            }
        }
        // Rahmen um zusammenhängende Grundstücke: Grenze zeichnen, wo der Nachbar anders ist
        for (int z = 0; z < size; z++) {
            for (int x = 0; x < size; x++) {
                int c = cells[z * size + x];
                if (c == WILD || c == OUTSIDE || c == NOLAND) {
                    continue;
                }
                int x0 = gx + x * cell, y0 = gy + z * cell, line = 0xCC000000;
                if (x == 0 || cells[z * size + x - 1] != c) {
                    g.fill(x0, y0, x0 + 1, y0 + cell, line);
                }
                if (z == 0 || cells[(z - 1) * size + x] != c) {
                    g.fill(x0, y0, x0 + cell, y0 + 1, line);
                }
            }
        }
        // Spieler
        if (d.get("here").getAsBoolean()) {
            double px = d.get("px").getAsDouble() - (cx - r), pz = d.get("pz").getAsDouble() - (cz - r);
            if (px >= 0 && pz >= 0 && px < size && pz < size) {
                int sx = gx + (int) (px * cell), sy = gy + (int) (pz * cell);
                float pulse = Ui.animated() ? 0.6f + 0.4f * (float) Math.sin(System.currentTimeMillis() / 250.0) : 1f;
                g.fill(sx - 3, sy - 3, sx + 3, sy + 3, 0xFF000000);
                g.fill(sx - 2, sy - 2, sx + 2, sy + 2, Ui.rgba(0xFFE34A, pulse));
            }
        }
        // Seitenleiste: Legende, Werte, Hover
        int sx = gx + cell * size + 12, sy = bodyTop();
        Ui.draw(g, this.font, Theme.adapt("§7" + Lang.tr("citybuildmenu.plotmap.chunk") + " §f" + cx + " / " + cz), sx, sy, t.text, false);
        sy += 12;
        int free = d.get("free").getAsInt();
        Ui.draw(g, this.font, Theme.adapt("§7" + Lang.tr("citybuildmenu.plotmap.mine") + " §f" + d.get("mine").getAsInt()), sx, sy, t.text, false);
        sy += 10;
        if (free > 0) {
            Ui.draw(g, this.font, Theme.adapt("§a" + Lang.tr("citybuildmenu.plotmap.freeleft", free)), sx, sy, t.text, false);
            sy += 10;
        } else if (d.get("fee").getAsLong() > 0) {
            Ui.draw(g, this.font, Theme.adapt("§7" + Lang.tr("citybuildmenu.plotmap.fee") + " §6+" + LedgerWindow.money(d.get("fee").getAsLong())), sx, sy, t.text, false);
            sy += 10;
        }
        sy += 6;
        int[][] legend = {{OWN}, {ALLY}, {FOREIGN}, {CITY}, {LOT_FREE}, {LOT}, {SALE}, {CORRIDOR}, {ROAD}, {WILD}};
        String[] names = {"own", "ally", "foreign", "city", "lotfree", "lot", "sale", "corridor", "road", "wild"};
        for (int i = 0; i < legend.length; i++) {
            g.fill(sx, sy + 1, sx + 8, sy + 9, color(legend[i][0]));
            Ui.draw(g, this.font, Theme.adapt("§7" + Lang.tr("citybuildmenu.plotmap." + names[i])), sx + 12, sy + 1, t.muted, false);
            sy += 11;
        }
        sy += 8;
        List<net.minecraft.util.FormattedCharSequence> help = this.font.split(Component.literal(Theme.adapt("§8" + Lang.tr("citybuildmenu.plotmap.help"))), SIDE_W - 6);
        for (var l : help) {
            Ui.draw(g, this.font, l, sx, sy, t.muted, false);
            sy += 9;
        }
    }

    @Override
    protected void renderOver(GuiGraphics g, int mx, int my, float pt) {
        if (hover >= 0) {
            int hx = hover % size, hz = hover / size;
            List<Component> tl = new ArrayList<>();
            tl.add(Component.literal(Theme.adapt("§7Chunk §f" + (cx - r + hx) + " / " + (cz - r + hz)
                    + " §8(" + ((cx - r + hx) * 16 + 8) + ", " + ((cz - r + hz) * 16 + 8) + ")")));
            for (String s : describe(cells[hover], prices[hover]).split("\n")) {
                tl.add(Component.literal(Theme.adapt(s)));
            }
            Ui.tooltip(g, this.font, tl, mx, my, accent());
        }
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        switch (key) {
            case InputConstants.KEY_LEFT, InputConstants.KEY_A -> pan(-PAN, 0);
            case InputConstants.KEY_RIGHT, InputConstants.KEY_D -> pan(PAN, 0);
            case InputConstants.KEY_UP, InputConstants.KEY_W -> pan(0, -PAN);
            case InputConstants.KEY_DOWN, InputConstants.KEY_S -> pan(0, PAN);
            default -> {
                return super.keyPressed(key, scan, mods);
            }
        }
        return true;
    }
}
