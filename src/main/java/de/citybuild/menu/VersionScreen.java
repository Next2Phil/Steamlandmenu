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
public class VersionScreen extends Screen {
    private final String mine, need, expected, core, hint, discord;
    private final boolean clientOld;
    private int left, top, pw, ph;
    private final long openedAt = System.currentTimeMillis();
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
        super(Component.literal(Lang.tr(clientOld ? "citybuildmenu.version.title" : "citybuildmenu.version.title.server")));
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
    protected void init() {
        pw = Math.min(360, this.width - 20);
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
        for (String l : lines) {
            if (l.isEmpty()) {
                body.add(FormattedCharSequence.EMPTY);
            } else {
                body.addAll(this.font.split(Component.literal(l), pw - 24));
            }
        }
        ph = Math.min(this.height - 20, 40 + body.size() * 10 + 34);
        left = (this.width - pw) / 2;
        top = (this.height - ph) / 2;
        int by = top + ph - 26;
        int bw = (pw - 24 - 8) / 3;
        int acc = color();
        if (clientOld) {
            addRenderableWidget(new FlatButton(left + 12, by, bw, 18, Component.literal(Lang.tr("citybuildmenu.version.mods")),
                    new ItemStack(Items.CHEST), FlatButton.Style.ACTION, acc,
                    () -> Util.getPlatform().openFile(FMLPaths.GAMEDIR.get().resolve("mods").toFile())));
            if (discord.startsWith("http")) {
                addRenderableWidget(new FlatButton(left + 12 + bw + 4, by, bw, 18, Component.literal("§9Discord"),
                        new ItemStack(Items.ENDER_EYE), FlatButton.Style.ACTION, acc, () -> Util.getPlatform().openUri(discord)));
            }
        }
        addRenderableWidget(new FlatButton(left + pw - 12 - bw, by, bw, 18, Component.literal("§a" + Lang.tr("citybuildmenu.version.ok")),
                new ItemStack(Items.EMERALD), FlatButton.Style.ACTION, acc, this::onClose));
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        // in render()
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.renderBackground(g, mx, my, pt);
        Theme t = Theme.c();
        int acc = color();
        Ui.begin(g, openedAt, this.width / 2, this.height / 2);
        Ui.panel(g, left, top, pw, ph, 26, 0, t, acc);
        // pulsierender Warnrand
        float pulse = Ui.animated() ? 0.45f + 0.35f * (float) Math.sin(System.currentTimeMillis() / 260.0) : 0.7f;
        g.fill(left + 1, top + 26, left + 4, top + ph - 1, Ui.rgba(acc, pulse));
        super.render(g, mx, my, pt);
        g.drawString(this.font, (clientOld ? "§c§l⚠ " : "§6§l⚠ ") + this.title.getString(), left + 10, top + 9, 0xFFFFFFFF, true);
        int y = top + 36;
        for (FormattedCharSequence l : body) {
            g.drawString(this.font, l, left + 12, y, t.text, false);
            y += 10;
        }
        String v = "§8Menü " + mine + (core.isEmpty() ? "" : " · Core " + core);
        g.drawString(this.font, v, left + pw - 10 - this.font.width(v), top + 9, t.muted, false);
        Ui.end(g);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    static void show(JsonObject o) {
        VersionScreen vs = of(o);
        if (vs != null) {
            Minecraft.getInstance().setScreen(vs);
        }
    }
}
