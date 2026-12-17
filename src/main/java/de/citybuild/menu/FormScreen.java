package de.citybuild.menu;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Eingabe-Fenster statt Chat: Knöpfe aus dem Menü (Befehl wird hier zusammengebaut)
 * oder Fenster, die der Steamland Core schickt (Antwort geht an den Server zurück).
 */
public class FormScreen extends Screen {
    private static final int ACCENT = 0xE0A54A, ROW = 34, HEADER = 24;

    private final Screen parent;
    private final String template;   // bei Menü-Knöpfen: Befehl mit {feld}
    private final int serverId;      // bei Server-Fenstern: Kennung, sonst -1
    private final List<MenuConfig.Field> fields;
    private final String submitLabel;
    private String error;
    private final Map<String, String> values = new HashMap<>();
    private final Map<String, EditBox> boxes = new HashMap<>();
    private int left, top, panelW, panelH;
    private boolean sent;

    private FormScreen(Screen parent, String title, String template, int serverId, List<MenuConfig.Field> fields, String submit, String error) {
        super(Component.literal(title));
        this.parent = parent;
        this.template = template;
        this.serverId = serverId;
        this.fields = fields;
        this.submitLabel = submit;
        this.error = error;
        for (MenuConfig.Field f : fields) {
            values.put(f.k, f.d == null ? "" : f.d);
        }
    }

    public static FormScreen forCommand(Screen parent, String title, String template, List<MenuConfig.Field> fields) {
        return new FormScreen(parent, title, template, -1, fields, Lang.tr("citybuildmenu.form.send"), "");
    }

    /** Fenster vom Server: {"id":1,"title":"…","submit":"…","error":"…","fields":[{k,l,t,d,h,opt,o}]} */
    public static FormScreen fromServer(String json) {
        JsonObject o = JsonParser.parseString(json).getAsJsonObject();
        List<MenuConfig.Field> list = new ArrayList<>();
        for (JsonElement e : o.getAsJsonArray("fields")) {
            JsonObject j = e.getAsJsonObject();
            MenuConfig.Field f = new MenuConfig.Field();
            f.k = str(j, "k");
            f.l = str(j, "l");
            f.t = str(j, "t");
            f.d = str(j, "d");
            f.h = str(j, "h");
            f.opt = j.has("opt") && j.get("opt").getAsBoolean();
            if (j.has("o")) {
                for (JsonElement x : j.getAsJsonArray("o")) {
                    f.o.add(x.getAsString());
                }
            }
            list.add(f);
        }
        String submit = str(o, "submit");
        return new FormScreen(null, str(o, "title"), null, o.get("id").getAsInt(), list,
                submit.isEmpty() ? Lang.tr("citybuildmenu.form.send") : submit, str(o, "error"));
    }

    private static String str(JsonObject o, String k) {
        return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : "";
    }

    @Override
    protected void init() {
        boxes.clear();
        panelW = Math.min(380, this.width - 16);
        int errH = error == null || error.isEmpty() ? 0 : 14;
        panelH = Math.min(this.height - 16, HEADER + 8 + errH + fields.size() * ROW + 30);
        left = (this.width - panelW) / 2;
        top = (this.height - panelH) / 2;
        int y = top + HEADER + 8 + errH;
        int x = left + 10, w = panelW - 20;
        boolean focused = false;
        for (MenuConfig.Field f : fields) {
            int fy = y + 11;
            switch (f.t) {
                case "choice" -> {
                    if (values.get(f.k).isEmpty() && !f.o.isEmpty()) {
                        values.put(f.k, f.o.get(0));
                    }
                    addRenderableWidget(new FlatButton(x, fy, w, 18, Component.literal("§f" + values.get(f.k) + " §8⟳"), ItemStack.EMPTY,
                            FlatButton.Style.ACTION, ACCENT, () -> {
                        int i = f.o.indexOf(values.get(f.k));
                        values.put(f.k, f.o.get((i + 1) % f.o.size()));
                        rebuildWidgets();
                    }));
                }
                case "player" -> {
                    EditBox b = box(x, fy, w - 22, f);
                    addRenderableWidget(new FlatButton(x + w - 20, fy, 20, 18, Component.literal("▼"), ItemStack.EMPTY,
                            FlatButton.Style.ACTION, ACCENT, () -> b.setValue(nextPlayer(b.getValue()))));
                    if (!focused) {
                        setInitialFocus(b);
                        focused = true;
                    }
                }
                default -> {
                    EditBox b = box(x, fy, w, f);
                    if (!focused) {
                        setInitialFocus(b);
                        focused = true;
                    }
                }
            }
            y += ROW;
        }
        int by = top + panelH - 24, bw = (w - 6) / 2;
        addRenderableWidget(new FlatButton(x, by, bw, 18, Component.literal("§a" + submitLabel), new ItemStack(Items.LIME_DYE),
                FlatButton.Style.ACTION, ACCENT, this::submit));
        addRenderableWidget(new FlatButton(x + bw + 6, by, bw, 18, Component.literal(Lang.tr("citybuildmenu.form.cancel")), new ItemStack(Items.BARRIER),
                FlatButton.Style.ACTION, ACCENT, this::onClose));
    }

    private EditBox box(int x, int y, int w, MenuConfig.Field f) {
        EditBox b = new EditBox(this.font, x + 1, y + 2, w - 2, 15, Component.literal(f.l));
        b.setMaxLength(f.t.equals("text") ? 256 : 64);
        b.setValue(values.get(f.k));
        if (f.h != null && !f.h.isEmpty()) {
            b.setHint(Component.literal("§8" + f.h));
        }
        if (f.t.equals("number")) {
            b.setFilter(s -> s.matches("[0-9.,_]*"));
        } else if (f.t.equals("word") || f.t.equals("player")) {
            b.setFilter(s -> !s.contains(" "));
        }
        b.setResponder(v -> values.put(f.k, v));
        addRenderableWidget(b);
        boxes.put(f.k, b);
        return b;
    }

    private static String nextPlayer(String current) {
        var conn = Minecraft.getInstance().getConnection();
        if (conn == null) {
            return current;
        }
        List<String> names = new ArrayList<>();
        for (PlayerInfo pi : conn.getOnlinePlayers()) {
            names.add(pi.getProfile().getName());
        }
        names.sort(String.CASE_INSENSITIVE_ORDER);
        if (names.isEmpty()) {
            return current;
        }
        int i = names.indexOf(current);
        return names.get((i + 1) % names.size());
    }

    private void submit() {
        for (MenuConfig.Field f : fields) {
            String v = values.getOrDefault(f.k, "").trim();
            if (v.isEmpty() && !f.opt) {
                error = Lang.tr("citybuildmenu.form.missing", strip(f.l));
                rebuildWidgets();
                return;
            }
            if (!v.isEmpty() && f.t.equals("number") && !v.replace(".", "").replace(",", "").replace("_", "").matches("[0-9]+")) {
                error = Lang.tr("citybuildmenu.form.number", strip(f.l));
                rebuildWidgets();
                return;
            }
        }
        Minecraft mc = Minecraft.getInstance();
        if (serverId >= 0) {
            JsonObject out = new JsonObject();
            out.addProperty("id", serverId);
            JsonObject vals = new JsonObject();
            values.forEach((k, v) -> vals.addProperty(k, v.trim()));
            out.add("values", vals);
            sent = true;
            PacketDistributor.sendToServer(new FormSendPayload(out.toString()));
            mc.setScreen(null);
            return;
        }
        String cmd = build();
        mc.setScreen(null);
        if (mc.player != null && !cmd.isBlank()) {
            mc.player.connection.sendCommand(cmd);
            mc.player.displayClientMessage(Component.literal("§7▶ §f/" + cmd), true);
        }
    }

    /** Setzt die Eingaben in den Befehl ein. Teile mit leeren, freiwilligen Feldern fallen weg. */
    private String build() {
        StringBuilder out = new StringBuilder();
        for (String part : template.split(" ")) {
            String p = part;
            boolean skip = false;
            for (MenuConfig.Field f : fields) {
                String key = "{" + f.k + "}";
                if (!p.contains(key)) {
                    continue;
                }
                String v = values.getOrDefault(f.k, "").trim();
                if (v.isEmpty()) {
                    skip = true;
                    break;
                }
                if (f.t.equals("number")) {
                    v = v.replace(".", "").replace(",", "").replace("_", "");
                }
                if (f.q) {
                    v = "\"" + v.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
                }
                p = p.replace(key, v);
            }
            if (!skip && !p.isEmpty()) {
                out.append(out.length() == 0 ? "" : " ").append(p);
            }
        }
        String s = out.toString();
        return s.startsWith("/") ? s.substring(1) : s;
    }

    private static String strip(String s) {
        return s.replaceAll("[§&].", "");
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == 257 || key == 335) {
            submit();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void onClose() {
        if (serverId >= 0 && !sent) {
            sent = true;
            PacketDistributor.sendToServer(new FormSendPayload("{\"id\":" + serverId + ",\"cancel\":true}"));
        }
        Minecraft.getInstance().setScreen(parent);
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
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        Theme t = Theme.c();
        g.drawString(this.font, "✎ " + Theme.adapt(this.title.getString()), left + 8, top + 8, t.tabSelected, !t.light);
        int errH = 0;
        if (error != null && !error.isEmpty()) {
            g.drawString(this.font, Theme.adapt(error.startsWith("§") ? error : "§c" + error), left + 10, top + HEADER + 6, 0xFFFF6B6B, false);
            errH = 14;
        }
        int y = top + HEADER + 8 + errH;
        for (MenuConfig.Field f : fields) {
            String l = f.l + (f.opt ? " §8(" + Lang.tr("citybuildmenu.form.optional") + ")" : "");
            g.drawString(this.font, Theme.adapt("§7" + l), left + 10, y, t.text, false);
            y += ROW;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    static String lower(String s) {
        return s.toLowerCase(Locale.ROOT);
    }
}
