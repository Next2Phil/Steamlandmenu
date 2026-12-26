package de.citybuild.menu;

import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/** Spielerkarte: Rang, Beruf, Titel, Grundstück und Knöpfe Besuchen / TPA / Freund / Profil. */
public class PlayerCard extends Window {
    private final JsonObject d;
    private final String name;

    private PlayerCard(Screen parent, JsonObject d) {
        super(parent, Component.literal(d.get("name").getAsString()));
        this.d = d;
        this.name = d.get("name").getAsString();
    }

    /** Karte beim Server anfragen (die Antwort öffnet das Fenster). */
    static void request(String name) {
        var mc = Minecraft.getInstance();
        if (mc.player != null && name.matches("[A-Za-z0-9_]{1,16}")) {
            mc.player.connection.sendCommand("spielerkarte " + name);
        }
    }

    static void show(JsonObject o) {
        Minecraft mc = Minecraft.getInstance();
        Screen cur = mc.screen instanceof PlayerCard pc ? pc.parent : mc.screen;
        mc.setScreen(new PlayerCard(cur, o));
    }

    private String s(String k) {
        return d.has(k) && !d.get(k).isJsonNull() ? d.get(k).getAsString() : "";
    }

    private boolean b(String k) {
        return d.has(k) && d.get(k).getAsBoolean();
    }

    @Override
    protected Size size() {
        return Size.S;
    }

    @Override
    protected int wantHeight() {
        return HEADER + 6 + 40 + lines().size() * 12 + 8 + 22 + FOOTER;
    }

    @Override
    protected String icon() {
        return "☺";
    }

    @Override
    protected String path() {
        return Lang.tr("citybuildmenu.card.title");
    }

    private List<String> lines() {
        List<String> l = new ArrayList<>();
        if (!s("job").isEmpty()) {
            l.add("§a⚒ §f" + s("job"));
        }
        l.add("§b⌂ " + (s("address").isEmpty() ? "§8" + Lang.tr("citybuildmenu.card.noplot") : "§f" + s("address")));
        l.add("§e⌚ §f" + Lang.tr("citybuildmenu.card.hours", s("hours")) + "  §6✦ §f" + Lang.tr("citybuildmenu.card.streak", s("streak")));
        l.add("§d★ §f" + Lang.tr("citybuildmenu.card.titles", s("titles")));
        if (d.has("thanks")) {
            l.add("§c❤ §f" + Lang.tr("citybuildmenu.card.thanks", s("thanks")));
        }
        return l;
    }

    @Override
    protected void build() {
        boolean self = b("self"), online = b("online");
        int y = bodyTop() + 40 + lines().size() * 12 + 6;
        int bw = (bodyWidth() - 3 * GAP) / 4;
        int x = bodyLeft();
        add(x, y, bw, Lang.tr("citybuildmenu.card.visit"), Items.OAK_DOOR, !self && !s("address").isEmpty(), "besuchen " + name);
        add(x + (bw + GAP), y, bw, "TPA", Items.ENDER_PEARL, !self && online, "tpa " + name);
        add(x + 2 * (bw + GAP), y, bw, Lang.tr("citybuildmenu.card.friend"), Items.POPPY, !self && !b("friend"), "freund " + name);
        add(x + 3 * (bw + GAP), y, bw, Lang.tr("citybuildmenu.card.profile"), Items.BOOK, true, "profil " + name);
        if (b("canThank")) {
            footButton("§c❤ §f" + Lang.tr("citybuildmenu.card.thank"), ItemStack.EMPTY, () -> run("danke " + name)).tip(Lang.tr("citybuildmenu.card.thank.tip"));
        }
        footMain(Lang.tr("citybuildmenu.version.ok"), this::onClose);
    }

    /** Zurück ins Menü (dort erscheint die Antwort), ohne Menü direkt ins Spiel. */
    private void run(String cmd) {
        Minecraft mc = Minecraft.getInstance();
        if (parent instanceof MenuScreen ms) {
            mc.setScreen(ms);
            ms.runCaptured(cmd);
        } else {
            mc.setScreen(null);
            command(cmd);
        }
    }

    private void add(int x, int y, int w, String label, net.minecraft.world.item.Item icon, boolean active, String cmd) {
        FlatButton btn = addRenderableWidget(new FlatButton(x, y, w, BTN_H, Component.literal(active ? label : "§8" + label), new ItemStack(icon),
                FlatButton.Style.ACTION, accent(), () -> {
            if (active) {
                run(cmd);
            }
        }));
        btn.active = active;
    }

    private PlayerSkin skin() {
        var conn = Minecraft.getInstance().getConnection();
        if (conn != null) {
            PlayerInfo pi = conn.getPlayerInfo(name);
            if (pi != null) {
                return pi.getSkin();
            }
        }
        return DefaultPlayerSkin.get(java.util.UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    }

    @Override
    protected void renderBody(GuiGraphics g, int mx, int my, float pt) {
        Theme t = Theme.c();
        int x = bodyLeft(), y = bodyTop();
        Ui.round(g, x - 1, y - 1, 34, 34, 3, t.border);
        PlayerFaceRenderer.draw(g, skin(), x, y, 32);
        int color = 0xFFFFFF55;
        try {
            color = 0xFF000000 | Integer.parseInt(s("color").replace("#", ""), 16);
        } catch (NumberFormatException ignored) {
            // Standard
        }
        int tx = x + 40;
        Ui.draw(g, this.font, "§l" + name, tx, y + 2, Ui.ink(color), !t.light);
        String state = b("online") ? (b("afk") ? "§7● AFK" : "§a● " + Lang.tr("citybuildmenu.card.online"))
                : "§8● " + Lang.tr("citybuildmenu.card.seen", s("seen"));
        Ui.draw(g, this.font, Theme.adapt(state), tx, y + 13, t.muted, false);
        String rt = (s("rank").isEmpty() ? Lang.tr("citybuildmenu.tab.g.player") : s("rank")) + (s("title").isEmpty() ? "" : " §8· §7«" + s("title") + "»");
        Ui.pill(g, tx - 2, y + 23, Math.min(bodyWidth() - 40, this.font.width(Theme.adapt(rt)) + 8), 11, Ui.fade(color, 0.35f));
        Ui.draw(g, this.font, Theme.adapt("§f" + rt), tx + 2, y + 25, t.text, false);
        int ly = y + 42;
        for (String l : lines()) {
            Ui.draw(g, this.font, Theme.adapt(l), x, ly, t.text, false);
            ly += 12;
        }
        if (!s("jobIcon").isEmpty()) {
            g.renderItem(HudOverlay.icon(s("jobIcon")), left + panelW - PAD - 18, y + 2);
        }
    }
}
