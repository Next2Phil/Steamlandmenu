package de.citybuild.menu;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

/** Termine als Monatsraster: Server-Event, Lotto, Projekt-Ende. Klick auf einen Tag zeigt die Termine, ⏰ erinnert 15 Minuten vorher. */
public class CalendarWindow extends Window {
    private static final ZoneId ZONE = ZoneId.of("Europe/Berlin");
    private static final int CELL_W = 38, CELL_H = 26;
    private final int year, month;
    private final List<JsonObject> items = new ArrayList<>();
    private static int selDay = LocalDate.now(ZONE).getDayOfMonth();

    private CalendarWindow(Screen parent, JsonObject o) {
        super(parent, Component.literal(Lang.tr("citybuildmenu.cal.title")));
        year = o.get("y").getAsInt();
        month = o.get("m").getAsInt();
        for (JsonElement e : o.getAsJsonArray("items")) {
            items.add(e.getAsJsonObject());
        }
        LocalDate first = LocalDate.of(year, month, 1);
        if (selDay > first.lengthOfMonth()) {
            selDay = 1;
        }
    }

    static void show(JsonObject o) {
        Minecraft.getInstance().setScreen(new CalendarWindow(host(CalendarWindow.class), o));
    }

    @Override
    protected Size size() {
        return Size.M;
    }

    @Override
    protected int wantHeight() {
        return HEADER + 6 + 16 + 12 + 6 * CELL_H + 10 + FOOTER;
    }

    @Override
    protected String icon() {
        return "▦";
    }

    @Override
    protected String path() {
        return Lang.tr("citybuildmenu.cal.path");
    }

    private int gridX() {
        return bodyLeft();
    }

    private int gridY() {
        return bodyTop() + 16 + 12;
    }

    private static int kindColor(String k) {
        return switch (k) {
            case "event", "eventend" -> 0xFFC77DFF;
            case "lotto" -> 0xFFE0C04A;
            case "project" -> 0xFFE0A54A;
            case "fest" -> 0xFFE86FA8;
            case "cargo" -> 0xFF6FD08C;
            case "club" -> 0xFF7FD6C2;
            case "paper" -> 0xFFB8C4CC;
            default -> 0xFF5AB8E0;
        };
    }

    private List<JsonObject> on(int day) {
        List<JsonObject> l = new ArrayList<>();
        for (JsonObject i : items) {
            LocalDate d = Instant.ofEpochMilli(i.get("t").getAsLong()).atZone(ZONE).toLocalDate();
            if (d.getDayOfMonth() == day && d.getMonthValue() == month) {
                l.add(i);
            }
        }
        return l;
    }

    @Override
    protected void build() {
        int acc = accent();
        addRenderableWidget(new FlatButton(gridX(), bodyTop(), 16, 14, Component.literal("‹"), ItemStack.EMPTY, FlatButton.Style.ICON, acc,
                () -> go(-1)).tip(Lang.tr("citybuildmenu.cal.prev")));
        addRenderableWidget(new FlatButton(gridX() + 7 * CELL_W - 16, bodyTop(), 16, 14, Component.literal("›"), ItemStack.EMPTY, FlatButton.Style.ICON, acc,
                () -> go(1)).tip(Lang.tr("citybuildmenu.cal.next")));
        // Termine des gewählten Tages mit Erinnerungs-Knopf
        int lx = gridX() + 7 * CELL_W + 12, lw = left + panelW - PAD - lx, ly = gridY() + 14;
        long now = System.currentTimeMillis();
        for (JsonObject i : on(selDay)) {
            boolean r = i.has("r") && i.get("r").getAsBoolean();
            long at = i.get("t").getAsLong();
            if (at > now) {
                String kind = i.get("k").getAsString();
                addRenderableWidget(new FlatButton(lx + lw - 18, ly + 2, 18, 14, Component.literal(r ? "§e⏰" : "§8⏰"), ItemStack.EMPTY,
                        FlatButton.Style.ICON, acc, () -> {
                    command("erinnern " + kind + " " + at);
                    command("termine " + year + " " + month);
                }).tip(Lang.tr(r ? "citybuildmenu.cal.unremind" : "citybuildmenu.cal.remind")));
            }
            ly += 24;
        }
        footButton(Lang.tr("citybuildmenu.cal.today"), new ItemStack(Items.CLOCK), () -> {
            LocalDate n = LocalDate.now(ZONE);
            selDay = n.getDayOfMonth();
            command("termine " + n.getYear() + " " + n.getMonthValue());
        });
        footMain(Lang.tr("citybuildmenu.version.ok"), this::onClose);
    }

    private void go(int delta) {
        LocalDate d = LocalDate.of(year, month, 1).plusMonths(delta);
        selDay = 1;
        command("termine " + d.getYear() + " " + d.getMonthValue());
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        LocalDate first = LocalDate.of(year, month, 1);
        int offset = first.getDayOfWeek().getValue() - 1;
        int gx = gridX(), gy = gridY();
        if (mx >= gx && mx < gx + 7 * CELL_W && my >= gy && my < gy + 6 * CELL_H) {
            int c = (int) ((mx - gx) / CELL_W), r = (int) ((my - gy) / CELL_H);
            int day = r * 7 + c - offset + 1;
            if (day >= 1 && day <= first.lengthOfMonth()) {
                selDay = day;
                rebuildWidgets();
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    protected void renderBody(GuiGraphics g, int mx, int my, float pt) {
        Theme t = Theme.c();
        LocalDate first = LocalDate.of(year, month, 1);
        String head = Lang.tr("citybuildmenu.cal.m" + month) + " " + year;
        Ui.center(g, this.font, "§l" + head, gridX() + 7 * CELL_W / 2, bodyTop() + 3, t.tabSelected);
        int gx = gridX(), gy = gridY();
        for (int i = 0; i < 7; i++) {
            Ui.center(g, this.font, Theme.adapt("§7" + Lang.tr("citybuildmenu.ledger.wd" + (i + 1))), gx + i * CELL_W + CELL_W / 2, gy - 11, t.muted);
        }
        int offset = first.getDayOfWeek().getValue() - 1;
        LocalDate today = LocalDate.now(ZONE);
        for (int day = 1; day <= first.lengthOfMonth(); day++) {
            int idx = day - 1 + offset, c = idx % 7, r = idx / 7;
            int x = gx + c * CELL_W, y = gy + r * CELL_H;
            boolean isToday = today.getYear() == year && today.getMonthValue() == month && today.getDayOfMonth() == day;
            boolean sel = day == selDay;
            boolean hov = mx >= x && mx < x + CELL_W && my >= y && my < y + CELL_H;
            Ui.round(g, x + 1, y + 1, CELL_W - 2, CELL_H - 2, 2, sel ? t.highlight : hov ? t.btnHover : t.btn);
            if (isToday) {
                Ui.outline(g, x + 1, y + 1, CELL_W - 2, CELL_H - 2, 2, 0xFF000000 | accent());
            }
            Ui.draw(g, this.font, String.valueOf(day), x + 4, y + 4, isToday ? 0xFF000000 | accent() : t.btnText, false);
            int dx = x + 4;
            for (JsonObject i : on(day)) {
                g.fill(dx, y + CELL_H - 7, dx + 4, y + CELL_H - 3, Theme.safe(kindColor(i.get("k").getAsString())));
                dx += 6;
            }
        }
        // Liste rechts
        int lx = gx + 7 * CELL_W + 12, lw = left + panelW - PAD - lx, ly = gy - 11;
        Ui.draw(g, this.font, Theme.adapt("§f§l" + selDay + ". " + Lang.tr("citybuildmenu.cal.m" + month)), lx, ly, t.tabSelected, false);
        ly += 14;
        List<JsonObject> list = on(selDay);
        if (list.isEmpty()) {
            Ui.draw(g, this.font, Theme.adapt("§7" + Lang.tr("citybuildmenu.cal.none")), lx, ly + 2, t.muted, false);
        }
        for (JsonObject i : list) {
            ZonedDateTime z = Instant.ofEpochMilli(i.get("t").getAsLong()).atZone(ZONE);
            g.fill(lx, ly + 2, lx + 3, ly + 20, Theme.safe(kindColor(i.get("k").getAsString())));
            Ui.draw(g, this.font, WinView.fit(this.font, Theme.adapt("§f" + i.get("n").getAsString()), lw - 26), lx + 7, ly + 2, t.text, false);
            Ui.draw(g, this.font, Theme.adapt(String.format("§7%02d:%02d " + Lang.tr("citybuildmenu.cal.clock"), z.getHour(), z.getMinute())), lx + 7, ly + 12, t.muted, false);
            ly += 24;
        }
        Ui.draw(g, this.font, Theme.adapt("§8" + Lang.tr("citybuildmenu.cal.hint")), lx, gy + 6 * CELL_H - 9, t.muted, false);
    }
}
