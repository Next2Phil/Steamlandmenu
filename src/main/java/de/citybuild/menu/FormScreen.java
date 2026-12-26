package de.citybuild.menu;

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
import java.util.Map;

/**
 * Eingabe-Fenster statt Chat: Knöpfe aus dem Menü (Befehl wird hier zusammengebaut)
 * oder Fenster, die der Steamland Core schickt (Antwort geht an den Server zurück).
 */
public class FormScreen extends Window {
    private static final int ACCENT = 0xE0A54A, ROW = 34;

    private final String template;   // bei Menü-Knöpfen: Befehl mit {feld}
    private final int serverId;      // bei Server-Fenstern: Kennung, sonst -1
    private final List<MenuConfig.Field> fields;
    private final String submitLabel;
    private String error;
    private final Map<String, String> values = new HashMap<>();
    private final Map<String, EditBox> boxes = new HashMap<>();
    private boolean sent;
    private boolean two;

    private FormScreen(Screen parent, String title, String template, int serverId, List<MenuConfig.Field> fields, String submit, String error) {
        super(parent, Component.literal(title));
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
        net.minecraft.client.gui.screens.Screen cur = Minecraft.getInstance().screen;
        Screen host = cur instanceof MenuScreen ? cur : cur instanceof FormScreen f && f.parent instanceof MenuScreen ? f.parent : null;
        return new FormScreen(host, str(o, "title"), null, o.get("id").getAsInt(), list,
                submit.isEmpty() ? Lang.tr("citybuildmenu.form.send") : submit, str(o, "error"));
    }

    private static String str(JsonObject o, String k) {
        return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : "";
    }

    /** Position jeder Beschriftung (für renderInner). */
    private final List<int[]> labels = new ArrayList<>();
    private static final int AREA_H = 54;

    /** Fehlerzeilen (umgebrochen auf Fensterbreite). */
    private List<net.minecraft.util.FormattedCharSequence> errLines = List.of();
    private int rowH = ROW, areaH = AREA_H;

    private int contentHeight(boolean two) {
        int contentH = 0, col = 0;
        for (MenuConfig.Field f : fields) {
            if (f.t.equals("area")) {
                if (col != 0) {
                    contentH += rowH;
                    col = 0;
                }
                contentH += rowH + areaH - 18;
            } else if (two) {
                if (col == 1) {
                    contentH += rowH;
                }
                col = 1 - col;
            } else {
                contentH += rowH;
            }
        }
        return col == 1 ? contentH + rowH : contentH;
    }

    @Override
    protected Size size() {
        return two ? Size.L : Size.M;
    }

    @Override
    protected String icon() {
        return "✎";
    }

    @Override
    protected void layout() {
        // viele Felder: zwei Spalten (Textfelder über die ganze Breite)
        two = fields.size() > 5 && this.width >= 420;
        panelW = Math.min(size().w, this.width - 16);
        errLines = error == null || error.isEmpty() ? List.of()
                : this.font.split(Component.literal(Theme.adapt(error.startsWith("§") ? error : "§c" + error)), panelW - 2 * PAD);
        int errH = errLines.isEmpty() ? 0 : errLines.size() * 10 + 4;
        // Höhe vorab ausrechnen; passt es nicht, rücken die Felder enger zusammen
        rowH = ROW;
        areaH = AREA_H;
        int need = HEADER + 8 + errH + contentHeight(two) + FOOTER;
        if (need > this.height - 16) {
            rowH = 29;
            areaH = 38;
            need = HEADER + 8 + errH + contentHeight(two) + FOOTER;
        }
        panelH = Math.min(this.height - 16, need);
        left = (this.width - panelW) / 2;
        top = (this.height - panelH) / 2;
    }

    @Override
    protected void build() {
        boxes.clear();
        labels.clear();
        int errH = errLines.isEmpty() ? 0 : errLines.size() * 10 + 4;
        int colW = two ? (bodyWidth() - 10) / 2 : bodyWidth();
        int y = top + HEADER + 8 + errH;
        int w0 = bodyWidth();
        boolean focused = false;
        int col = 0;
        for (MenuConfig.Field f : fields) {
            boolean area = f.t.equals("area");
            if (area && col != 0) {
                y += rowH;
                col = 0;
            }
            int x = bodyLeft() + (two && !area ? col * (colW + 10) : 0);
            int w = area || !two ? w0 : colW;
            labels.add(new int[]{x, y, w});
            int fy = y + 11;
            switch (f.t) {
                case "area" -> {
                    net.minecraft.client.gui.components.MultiLineEditBox m = new net.minecraft.client.gui.components.MultiLineEditBox(
                            this.font, x, fy, w, areaH, Component.literal(f.h == null ? "" : "§8" + f.h), Component.literal(f.l));
                    m.setCharacterLimit(1000);
                    m.setValue(values.get(f.k));
                    m.setValueListener(v -> values.put(f.k, v));
                    addRenderableWidget(m);
                    if (!focused) {
                        setInitialFocus(m);
                        focused = true;
                    }
                }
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
            if (area) {
                y += rowH + areaH - 18;
            } else if (two) {
                if (col == 1) {
                    y += rowH;
                }
                col = 1 - col;
            } else {
                y += rowH;
            }
        }
        footCancel(this::onClose);
        footMain(submitLabel, this::submit);
    }

    private EditBox box(int x, int y, int w, MenuConfig.Field f) {
        EditBox b = new EditBox(this.font, x + 1, y + 2, w - 2, 15, Component.literal(f.l));
        b.setMaxLength(f.t.equals("text") ? 256 : 64);
        b.setValue(values.get(f.k));
        if (f.h != null && !f.h.isEmpty()) {
            Ui.hint(b, "§8", f.h);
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
            backToMenu(mc);
            return;
        }
        String cmd = buildCommand();
        backToMenu(mc);
        if (mc.player != null && !cmd.isBlank()) {
            if (parent instanceof MenuScreen ms) {
                ms.sendCaptured(cmd); // Antwort erscheint im Menü
            } else {
                mc.player.connection.sendCommand(cmd);
            }
            mc.player.displayClientMessage(Component.literal("§7▶ §f/" + cmd), true);
        }
    }

    /** Setzt die Eingaben in den Befehl ein. Teile mit leeren, freiwilligen Feldern fallen weg. */
    private String buildCommand() {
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
        // im mehrzeiligen Feld macht Enter eine neue Zeile
        if ((key == 257 || key == 335) && !(getFocused() instanceof net.minecraft.client.gui.components.MultiLineEditBox)) {
            submit();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    public Screen parent() {
        return parent;
    }

    /** Zurück ins Menü; kommt kein neues Server-Fenster, schließt es sich gleich danach. */
    private void backToMenu(Minecraft mc) {
        if (parent instanceof MenuScreen ms) {
            mc.setScreen(ms);
            ms.closeSoon();
        } else {
            mc.setScreen(null);
        }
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
    protected void renderBody(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        Theme t = Theme.c();
        int ey = top + HEADER + 6;
        for (var line : errLines) {
            Ui.draw(g, this.font, line, bodyLeft(), ey, Ui.ink(0xFFFF6B6B), false);
            ey += 10;
        }
        // Beschriftung immer über dem Feld
        for (int i = 0; i < fields.size() && i < labels.size(); i++) {
            MenuConfig.Field f = fields.get(i);
            String l = f.l + (f.opt ? " §8(" + Lang.tr("citybuildmenu.form.optional") + ")" : "");
            String shown = Theme.adapt("§7" + l);
            int max = labels.get(i)[2];
            if (this.font.width(shown) > max) {
                shown = this.font.plainSubstrByWidth(shown, max - this.font.width("…")) + "…";
            }
            Ui.draw(g, this.font, shown, labels.get(i)[0], labels.get(i)[1], t.text, false);
        }
    }
}
