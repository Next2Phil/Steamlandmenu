package de.citybuild.menu;

import com.google.gson.JsonObject;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.loading.FMLPaths;

import java.util.ArrayList;
import java.util.List;

/**
 * Warnfenster, wenn Menü und Server nicht zusammenpassen: rot, wenn das Menü zu alt ist,
 * orange, wenn der Server älter ist als das Menü. Mit den Schritten zum Aktualisieren.
 */
public class VersionScreen extends Window {
    private final String mine, need, expected, core, hint, discord;
    private final boolean clientOld;
    private final List<FormattedCharSequence> body = new ArrayList<>();

    /** null, wenn alles passt. */
    static VersionScreen of(JsonObject o) {
        String mine = CityBuildMenu.version();
        String need = str(o, "need"), expected = str(o, "expected");
        if (!need.isEmpty() && compare(mine, need) < 0) {
            return new VersionScreen(o, mine, true);
        }
        // Menü neuer als das, was der Server kennt: Server-Update fehlt noch
        if (!expected.isEmpty() && compare(mine, expected) > 0 && !sameMinor(mine, expected)) {
            return new VersionScreen(o, mine, false);
        }
        return null;
    }

    private VersionScreen(JsonObject o, String mine, boolean clientOld) {
        super(null, Component.literal(Lang.tr(clientOld ? "citybuildmenu.version.title" : "citybuildmenu.version.title.server")));
        this.mine = mine;
        this.need = str(o, "need");
        this.expected = str(o, "expected");
        this.core = str(o, "core");
        this.hint = str(o, "hint");
        this.discord = str(o, "discord");
        this.clientOld = clientOld;
    }

    private static String str(JsonObject o, String k) {
        return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : "";
    }

    static int compare(String a, String b) {
        String[] x = a.split("[^0-9]+"), y = b.split("[^0-9]+");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int u = i < x.length && !x[i].isEmpty() ? Integer.parseInt(x[i]) : 0;
            int v = i < y.length && !y[i].isEmpty() ? Integer.parseInt(y[i]) : 0;
            if (u != v) {
                return Integer.compare(u, v);
            }
        }
        return 0;
    }

    /** 1.28.0 und 1.28.3 gelten als passend (nur Fehlerbehebungen). */
    private static boolean sameMinor(String a, String b) {
        String[] x = a.split("\\."), y = b.split("\\.");
        return x.length >= 2 && y.length >= 2 && x[0].equals(y[0]) && x[1].equals(y[1]);
    }

    private int color() {
        return clientOld ? 0xE0453A : 0xE0A54A;
    }

    @Override
    protected Size size() {
        return Size.S;
    }

    @Override
    protected int accent() {
        return color();
    }

    @Override
    protected String icon() {
        return clientOld ? "§c⚠" : "§6⚠";
    }

    @Override
    protected int wantHeight() {
        body.clear();
        List<String> lines = new ArrayList<>();
        if (clientOld) {
            lines.add(Lang.tr("citybuildmenu.version.old", mine, need));
            lines.add("");
            lines.add(Lang.tr("citybuildmenu.version.step1"));
            lines.add(Lang.tr("citybuildmenu.version.step2", need));
            lines.add(Lang.tr("citybuildmenu.version.step3"));
            if (!hint.isBlank()) {
                lines.add("");
                lines.add(hint);
            }
            lines.add("");
            lines.add(Lang.tr("citybuildmenu.version.why"));
        } else {
            lines.add(Lang.tr("citybuildmenu.version.newer", mine, expected));
            lines.add("");
            lines.add(Lang.tr("citybuildmenu.version.server"));
        }
        int w = Math.min(Size.S.w, Math.max(200, this.width - 16)) - 2 * PAD;
        for (String l : lines) {
            if (l.isEmpty()) {
                body.add(FormattedCharSequence.EMPTY);
            } else {
                body.addAll(this.font.split(Component.literal(l), w));
            }
        }
        return HEADER + 10 + body.size() * 10 + 14 + FOOTER;
    }

    @Override
    protected void build() {
        if (clientOld) {
            footButton(Lang.tr("citybuildmenu.version.mods"), new ItemStack(Items.CHEST),
                    () -> Util.getPlatform().openFile(FMLPaths.GAMEDIR.get().resolve("mods").toFile()));
            if (discord.startsWith("http")) {
                footButton("§9Discord", new ItemStack(Items.ENDER_EYE), () -> Util.getPlatform().openUri(discord));
            }
        }
        footMain(Lang.tr("citybuildmenu.version.ok"), this::onClose);
    }

    @Override
    protected void renderBody(GuiGraphics g, int mx, int my, float pt) {
        Theme t = Theme.c();
        int acc = color();
        // pulsierender Warnrand
        float pulse = Ui.animated() ? 0.45f + 0.35f * (float) Math.sin(System.currentTimeMillis() / 260.0) : 0.7f;
        g.fill(left + 1, top + HEADER, left + 4, top + panelH - 1, Ui.rgba(acc, pulse));
        int y = bodyTop() + 2;
        for (FormattedCharSequence l : body) {
            g.drawString(this.font, l, bodyLeft(), y, t.text, false);
            y += 10;
        }
        String v = "§8Menü " + mine + (core.isEmpty() ? "" : " · Core " + core);
        g.drawString(this.font, v, left + panelW - PAD - this.font.width(v), bodyBottom() - 10, t.muted, false);
    }

    static void show(JsonObject o) {
        VersionScreen vs = of(o);
        if (vs != null) {
            Minecraft.getInstance().setScreen(vs);
        }
    }
}
