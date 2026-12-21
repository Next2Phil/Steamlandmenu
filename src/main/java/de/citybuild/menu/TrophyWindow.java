package de.citybuild.menu;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/** Erfolge-Vitrine: alle Erfolge als Sammelalbum mit Fortschritt und „nächster Erfolg“, dazu die Titel. */
public class TrophyWindow extends Window {
    private static final int TILE_H = 34, COLS = 4;
    private final List<JsonObject> adv = new ArrayList<>();
    private final List<String> titles = new ArrayList<>();
    private final String active;
    private static int scroll;

    private TrophyWindow(Screen parent, JsonObject o) {
        super(parent, Component.literal(Lang.tr("citybuildmenu.trophy.title")));
        for (JsonElement e : o.getAsJsonArray("adv")) {
            adv.add(e.getAsJsonObject());
        }
        for (JsonElement e : o.getAsJsonArray("titles")) {
            titles.add(e.getAsString());
        }
        active = o.has("active") ? o.get("active").getAsString() : "";
    }

    static void show(JsonObject o) {
        Minecraft.getInstance().setScreen(new TrophyWindow(host(TrophyWindow.class), o));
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
        return "★";
    }

    @Override
    protected String path() {
        return Lang.tr("citybuildmenu.trophy.path");
    }

    private JsonObject next() {
        JsonObject best = null;
        for (JsonObject a : adv) {
            if (!a.get("done").getAsBoolean() && (best == null || a.get("p").getAsDouble() > best.get("p").getAsDouble())) {
                best = a;
            }
        }
        return best;
    }

    private int gridTop() {
        return bodyTop() + 40;
    }

    private int rowsVisible() {
        return Math.max(1, (bodyBottom() - gridTop() - 14) / TILE_H);
    }

    @Override
    protected void build() {
        footButton(Lang.tr("citybuildmenu.trophy.titles", titles.size()), new ItemStack(Items.NAME_TAG), () -> {
            Minecraft.getInstance().setScreen(parent);
            command("titel");
        });
        footMain(Lang.tr("citybuildmenu.version.ok"), this::onClose);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        int rows = (adv.size() + COLS - 1) / COLS;
        scroll = Math.max(0, Math.min(rows - rowsVisible(), scroll - (int) Math.signum(sy)));
        return true;
    }

    @Override
    protected void renderBody(GuiGraphics g, int mx, int my, float pt) {
        Theme t = Theme.c();
        int x0 = bodyLeft(), w = bodyWidth();
        long done = adv.stream().filter(a -> a.get("done").getAsBoolean()).count();
        g.drawString(this.font, Theme.adapt("§f§l" + done + "§7/" + adv.size() + " " + Lang.tr("citybuildmenu.trophy.reached")
                + (active.isEmpty() ? "" : " §8· §7" + Lang.tr("citybuildmenu.trophy.active") + " §d«" + active + "»")), x0, bodyTop(), t.text, false);
        // nächster Erfolg
        JsonObject n = next();
        if (n != null) {
            int y = bodyTop() + 12;
            Ui.round(g, x0, y, w, 24, 3, Ui.fade(0xFF000000 | accent(), 0.25f));
            g.renderItem(HudOverlay.icon(n.get("i").getAsString()), x0 + 4, y + 4);
            g.drawString(this.font, Theme.adapt("§e" + Lang.tr("citybuildmenu.trophy.next") + " §f§l" + n.get("n").getAsString() + " §7– " + n.get("d").getAsString()),
                    x0 + 24, y + 4, t.text, false);
            bar(g, x0 + 24, y + 15, w - 30, n.get("p").getAsDouble());
        }
        int cw = (w - (COLS - 1) * 6) / COLS;
        int y0 = gridTop();
        String hover = null;
        for (int i = scroll * COLS; i < adv.size() && i < (scroll + rowsVisible()) * COLS; i++) {
            JsonObject a = adv.get(i);
            int k = i - scroll * COLS;
            int x = x0 + (k % COLS) * (cw + 6), y = y0 + (k / COLS) * TILE_H;
            boolean ok = a.get("done").getAsBoolean();
            Ui.round(g, x, y, cw, TILE_H - 4, 3, ok ? Ui.mix(t.btn, 0xFFE0A54A, 0.18f) : t.btn);
            if (ok) {
                Ui.outline(g, x, y, cw, TILE_H - 4, 3, 0xFFE0A54A);
            }
            ItemStack icon = ok ? HudOverlay.icon(a.get("i").getAsString()) : new ItemStack(Items.GRAY_DYE);
            g.renderItem(icon, x + 4, y + 4);
            g.drawString(this.font, WinView.fit(this.font, Theme.adapt((ok ? "§6" : "§7") + a.get("n").getAsString()), cw - 26), x + 23, y + 5, t.text, false);
            if (ok) {
                g.drawString(this.font, Theme.adapt("§a✔"), x + cw - 10, y + 5, t.text, false);
            }
            bar(g, x + 23, y + 17, cw - 28, a.get("p").getAsDouble());
            if (mx >= x && mx < x + cw && my >= y && my < y + TILE_H - 4) {
                hover = (ok ? "§6" : "§f") + a.get("n").getAsString() + "\n§7" + a.get("d").getAsString()
                        + "\n" + (ok ? "§a✔ " + Lang.tr("citybuildmenu.trophy.done") : "§8" + Math.round(a.get("p").getAsDouble() * 100) + " %");
            }
        }
        int rows = (adv.size() + COLS - 1) / COLS;
        if (rows > rowsVisible()) {
            g.drawString(this.font, "§8" + Lang.tr("citybuildmenu.trophy.scroll"), x0, bodyBottom() - 9, t.muted, false);
        }
        if (hover != null) {
            List<Component> lines = new ArrayList<>();
            for (String l : hover.split("\n")) {
                lines.add(Component.literal(Theme.adapt(l)));
            }
            Ui.tooltip(g, this.font, lines, mx, my, accent());
        }
    }

    private void bar(GuiGraphics g, int x, int y, int w, double p) {
        Theme t = Theme.c();
        Ui.round(g, x, y, w, 4, 2, t.hoverBg);
        int fw = (int) Math.round(w * Math.max(0, Math.min(1, p)));
        if (fw > 0) {
            Ui.round(g, x, y, fw, 4, 2, Theme.safe(p >= 1 ? 0xFF6FCF5A : 0xFFE0A54A));
        }
    }
}
