package de.citybuild.menu;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.Map;

/** Kontoauszug als Diagramm: Einnahmen (nach oben) und Ausgaben (nach unten) der letzten 7 Tage, nach Art. */
public class LedgerWindow extends Window {
    static final String[] KINDS = {"job", "trade", "land", "reward", "transfer", "other"};
    static final int[] COLORS = {0x6FCF5A, 0x5AB8E0, 0xE0A54A, 0xC77DFF, 0xE0E0E0, 0x8A8A8A};
    private final JsonObject d;

    private LedgerWindow(Screen parent, JsonObject d) {
        super(parent, Component.literal(Lang.tr("citybuildmenu.ledger.title")));
        this.d = d;
    }

    static void show(JsonObject o) {
        Minecraft.getInstance().setScreen(new LedgerWindow(host(LedgerWindow.class), o));
    }

    @Override
    protected Size size() {
        return Size.M;
    }

    @Override
    protected int wantHeight() {
        return 300;
    }

    @Override
    protected String icon() {
        return "◆";
    }

    @Override
    protected String path() {
        return Lang.tr("citybuildmenu.ledger.path");
    }

    @Override
    protected void build() {
        footButton(Lang.tr("citybuildmenu.ledger.receipts"), new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.PAPER), () -> command("kassenbons"))
                .tip(Lang.tr("citybuildmenu.ledger.receipts.tip"));
        footMain(Lang.tr("citybuildmenu.version.ok"), this::onClose);
    }

    private static long sum(JsonObject m) {
        long s = 0;
        for (Map.Entry<String, com.google.gson.JsonElement> e : m.entrySet()) {
            s += e.getValue().getAsLong();
        }
        return s;
    }

    static String money(long spurs) {
        if (spurs >= 64) {
            long cogs = spurs / 64, rest = spurs % 64;
            return String.format(java.util.Locale.GERMANY, "%,d", cogs) + (cogs == 1 ? " Cog" : " Cogs") + (rest > 0 && cogs < 100 ? " " + rest + " Sp" : "");
        }
        return spurs + " Sp";
    }

    private static int col(int i) {
        if (Theme.c().light && COLORS[i] == 0xE0E0E0) {
            return 0xFF2F3A52; // Weiß wäre auf hellem Grund unsichtbar
        }
        return 0xFF000000 | (Theme.safe(0xFF000000 | COLORS[i]) & 0xFFFFFF);
    }

    @Override
    protected void renderBody(GuiGraphics g, int mx, int my, float pt) {
        Theme t = Theme.c();
        JsonArray days = d.getAsJsonArray("days");
        long totalIn = 0, totalOut = 0, peak = 1;
        for (var e : days) {
            JsonObject day = e.getAsJsonObject();
            long a = sum(day.getAsJsonObject("i")), b = sum(day.getAsJsonObject("o"));
            totalIn += a;
            totalOut += b;
            peak = Math.max(peak, Math.max(a, b));
        }
        int x0 = bodyLeft(), w = bodyWidth(), y0 = bodyTop();
        Ui.draw(g, this.font, Theme.adapt("§7" + Lang.tr("citybuildmenu.ledger.sum") + " §a+" + money(totalIn) + " §7/ §c−" + money(totalOut)
                + " §8· §7" + Lang.tr("citybuildmenu.ledger.balance") + " §6" + money(d.get("balance").getAsLong())), x0, y0, t.text, false);
        // Diagramm
        int top = y0 + 16, bottom = bodyBottom() - 30, mid = (top + bottom) / 2, half = (bottom - top) / 2 - 10;
        g.fill(x0, mid, x0 + w, mid + 1, Ui.fade(t.border, 0.8f));
        int n = days.size(), slot = w / Math.max(1, n), bw = Math.min(28, slot - 10);
        String hover = null;
        for (int i = 0; i < n; i++) {
            JsonObject day = days.get(i).getAsJsonObject();
            int cx = x0 + i * slot + (slot - bw) / 2;
            int yy = mid;
            for (int k = 0; k < KINDS.length; k++) {
                long v = day.getAsJsonObject("i").has(KINDS[k]) ? day.getAsJsonObject("i").get(KINDS[k]).getAsLong() : 0;
                int h = (int) Math.round(v * (double) half / peak);
                if (h > 0) {
                    g.fill(cx, yy - h, cx + bw, yy, col(k));
                    if (mx >= cx && mx < cx + bw && my >= yy - h && my < yy) {
                        hover = "§a+" + money(v) + " §7" + Lang.tr("citybuildmenu.ledger.k." + KINDS[k]);
                    }
                    yy -= h;
                }
            }
            yy = mid + 1;
            for (int k = 0; k < KINDS.length; k++) {
                long v = day.getAsJsonObject("o").has(KINDS[k]) ? day.getAsJsonObject("o").get(KINDS[k]).getAsLong() : 0;
                int h = (int) Math.round(v * (double) half / peak);
                if (h > 0) {
                    g.fill(cx, yy, cx + bw, yy + h, Ui.fade(col(k), 0.65f));
                    if (mx >= cx && mx < cx + bw && my >= yy && my < yy + h) {
                        hover = "§c−" + money(v) + " §7" + Lang.tr("citybuildmenu.ledger.k." + KINDS[k]);
                    }
                    yy += h;
                }
            }
            String label = Lang.tr("citybuildmenu.ledger.wd" + day.get("w").getAsInt()) + " " + day.get("d").getAsString();
            Ui.center(g, this.font, Theme.adapt("§7" + label), cx + bw / 2, bottom + 2, t.muted);
        }
        Ui.draw(g, this.font, Theme.adapt("§a▲ " + Lang.tr("citybuildmenu.ledger.in")), x0, top, t.muted, false);
        Ui.draw(g, this.font, Theme.adapt("§c▼ " + Lang.tr("citybuildmenu.ledger.out")), x0, bottom - 9, t.muted, false);
        // Legende
        int lx = x0, ly = bodyBottom() - 12, names = 0;
        for (String kind : KINDS) {
            names += 10 + this.font.width(Lang.tr("citybuildmenu.ledger.k." + kind));
        }
        int gap = Math.max(3, Math.min(10, (w - names) / Math.max(1, KINDS.length - 1))); // damit auch die letzte Art ins Fenster passt
        for (int k = 0; k < KINDS.length; k++) {
            String l = Lang.tr("citybuildmenu.ledger.k." + KINDS[k]);
            g.fill(lx, ly + 1, lx + 7, ly + 8, col(k));
            Ui.draw(g, this.font, l, lx + 10, ly, t.text, false);
            lx += 10 + this.font.width(l) + gap;
        }
        if (totalIn == 0 && totalOut == 0) {
            Ui.center(g, this.font, Theme.adapt("§7" + Lang.tr("citybuildmenu.ledger.empty")), x0 + w / 2, mid - 14, t.muted);
        }
        if (hover != null) {
            Ui.tooltip(g, this.font, java.util.List.of(Component.literal(hover)), mx, my, accent());
        }
    }
}
