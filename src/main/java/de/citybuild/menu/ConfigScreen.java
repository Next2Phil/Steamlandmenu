package de.citybuild.menu;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Server-Einstellungen (nur Admins) und Mod-Einstellungen (Team sieht, Admins ändern) als Fenster im Stil des Steamland-Menüs.
 * Daten, Titel und Fußleiste kommen vom Steamland Core.
 */
public class ConfigScreen extends Screen {
    private record Fld(String key, String label, String doc, String kind, String value, String def, boolean restart, List<String> options, String section) {
    }

    private record Sec(String id, String name, String icon, String sub, List<Fld> fields) {
    }

    private record Foot(String label, String icon, String action, String value) {
    }

    private String mode = "";
    private String titleText = "";
    private boolean readonly;
    private String note = "";
    private List<Foot> footer = new ArrayList<>();
    private final List<int[]> valueRects = new ArrayList<>();

    private List<Sec> secs = new ArrayList<>();
    private String msg = "";
    private long msgAt;
    private int selected;
    private int secScroll;
    private int fieldScroll;
    private String search = "";
    private int left, top, panelW, panelH;
    private EditBox searchBox;
    private final Map<EditBox, Fld> boxes = new HashMap<>();
    private final List<int[]> labelRects = new ArrayList<>();
    private final List<Fld> labelFields = new ArrayList<>();

    private static final int HEADER = 24, FOOTER = 26, SEC_W = 124, ROW = 22;

    public ConfigScreen(String json) {
        super(Component.literal(Lang.tr("citybuildmenu.cfg.title")));
        parse(json);
    }

    /** Neue Daten vom Server (nach jeder Änderung). */
    public void update(String json) {
        String before = mode;
        parse(json);
        if (!before.equals(mode)) {
            selected = 0;
            secScroll = 0;
            fieldScroll = 0;
            search = "";
        }
        rebuildWidgets();
    }

    private static String str(JsonObject o, String k) {
        return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : "";
    }

    private void parse(String json) {
        try {
            JsonObject o = JsonParser.parseString(json).getAsJsonObject();
            List<Sec> list = new ArrayList<>();
            for (JsonElement se : o.getAsJsonArray("sections")) {
                JsonObject so = se.getAsJsonObject();
                List<Fld> fl = new ArrayList<>();
                for (JsonElement fe : so.getAsJsonArray("fields")) {
                    JsonObject f = fe.getAsJsonObject();
                    List<String> opts = new ArrayList<>();
                    if (f.has("options")) {
                        for (JsonElement e : f.getAsJsonArray("options")) {
                            opts.add(e.getAsString());
                        }
                    }
                    fl.add(new Fld(str(f, "key"), str(f, "label"), str(f, "doc"), str(f, "kind"), str(f, "value"), str(f, "def"),
                            f.has("restart") && f.get("restart").getAsBoolean(), opts, str(so, "id")));
                }
                list.add(new Sec(str(so, "id"), str(so, "name"), str(so, "icon"), str(so, "sub"), fl));
            }
            secs = list;
            mode = str(o, "mode");
            String t = str(o, "title");
            titleText = t.isEmpty() ? Lang.tr("citybuildmenu.cfg.title") : t;
            readonly = o.has("readonly") && o.get("readonly").getAsBoolean();
            note = str(o, "note");
            List<Foot> ft = new ArrayList<>();
            if (o.has("footer") && o.get("footer").isJsonArray()) {
                for (JsonElement fe : o.getAsJsonArray("footer")) {
                    JsonObject f = fe.getAsJsonObject();
                    ft.add(new Foot(str(f, "label"), str(f, "icon"), str(f, "action"), str(f, "value")));
                }
            }
            footer = ft;
            String m = str(o, "msg");
            if (!m.isEmpty()) {
                msg = m;
                msgAt = System.currentTimeMillis();
            }
            if (selected >= secs.size()) {
                selected = 0;
            }
        } catch (Exception e) {
            CityBuildMenu.LOGGER.warn("Einstellungen vom Server unlesbar", e);
        }
    }

    private static void send(String key, String value) {
        if (Minecraft.getInstance().getConnection() != null) {
            PacketDistributor.sendToServer(new CfgSetPayload(key + "\u0001" + value));
        }
    }

    private static ItemStack item(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id == null ? "" : id);
        if (rl == null || !BuiltInRegistries.ITEM.containsKey(rl)) {
            return new ItemStack(Items.PAPER);
        }
        return new ItemStack(BuiltInRegistries.ITEM.get(rl));
    }

    private List<Fld> visibleFields() {
        if (!search.isBlank()) {
            String s = search.toLowerCase(Locale.ROOT);
            List<Fld> out = new ArrayList<>();
            for (Sec sec : secs) {
                for (Fld f : sec.fields) {
                    if (f.label.toLowerCase(Locale.ROOT).contains(s) || f.key.toLowerCase(Locale.ROOT).contains(s)
                            || f.doc.toLowerCase(Locale.ROOT).contains(s)) {
                        out.add(f);
                    }
                }
            }
            return out;
        }
        return secs.isEmpty() ? List.of() : secs.get(selected).fields;
    }

    private int rowsVisible() {
        return Math.max(1, (panelH - HEADER - FOOTER - 6) / ROW);
    }

    private int secVisible() {
        return Math.max(1, (panelH - HEADER - FOOTER - 6) / 17);
    }

    @Override
    protected void init() {
        boxes.clear();
        panelW = Math.min(560, this.width - 16);
        panelH = Math.min(320, this.height - 16);
        left = (this.width - panelW) / 2;
        top = (this.height - panelH) / 2;
        int accent = 0xE0A54A;

        // Suche
        searchBox = new EditBox(this.font, left + panelW - 150, top + 5, 120, 14, Component.literal("search"));
        searchBox.setHint(Component.literal("§8" + Lang.tr("citybuildmenu.cfg.search")));
        searchBox.setValue(search);
        searchBox.setResponder(s -> {
            if (!s.equals(search)) {
                search = s;
                fieldScroll = 0;
                rebuildWidgets();
                searchBox.setFocused(true);
                setFocused(searchBox);
            }
        });
        addRenderableWidget(searchBox);
        addRenderableWidget(new FlatButton(left + panelW - 24, top + 4, 18, 16, Component.literal("✕"), ItemStack.EMPTY,
                FlatButton.Style.ICON, accent, this::onClose));

        // Bereiche
        int sy = top + HEADER + 3;
        int vis = secVisible();
        secScroll = Math.max(0, Math.min(secScroll, Math.max(0, secs.size() - vis)));
        for (int i = secScroll; i < secs.size() && i < secScroll + vis; i++) {
            final int idx = i;
            Sec s = secs.get(i);
            addRenderableWidget(new FlatButton(left + 4, sy, SEC_W - 6, 16, Component.literal(s.name), item(s.icon), FlatButton.Style.TAB, accent, () -> {
                selected = idx;
                fieldScroll = 0;
                search = "";
                rebuildWidgets();
            }).selected(search.isBlank() && i == selected));
            sy += 17;
        }

        // Felder
        List<Fld> fields = visibleFields();
        int rv = rowsVisible();
        fieldScroll = Math.max(0, Math.min(fieldScroll, Math.max(0, fields.size() - rv)));
        int fx = left + SEC_W + 8, fw = panelW - SEC_W - 16;
        int ctrlW = Math.min(190, fw / 2);
        int cx = fx + fw - ctrlW;
        int y = top + HEADER + 4;
        labelRects.clear();
        labelFields.clear();
        valueRects.clear();
        for (int i = fieldScroll; i < fields.size() && i < fieldScroll + rv; i++) {
            Fld f = fields.get(i);
            labelRects.add(new int[]{fx, y, cx - fx - 4, ROW - 2});
            labelFields.add(f);
            boolean changed = !f.kind.equals("complex") && !f.value.equals(f.def);
            if (readonly || (f.kind.equals("complex") && f.key.startsWith("@"))) {
                valueRects.add(new int[]{cx, y, ctrlW, labelFields.size() - 1});
                y += ROW;
                continue;
            }
            int resetW = changed ? 16 : 0;
            int w = ctrlW - resetW - (changed ? 2 : 0);
            switch (f.kind) {
                case "bool" -> {
                    boolean on = f.value.equalsIgnoreCase("true");
                    addRenderableWidget(new FlatButton(cx, y + 2, w, 16, Component.literal(on ? "§a" + Lang.tr("citybuildmenu.hudset.on")
                            : "§c" + Lang.tr("citybuildmenu.hudset.off")), new ItemStack(on ? Items.LIME_DYE : Items.GRAY_DYE),
                            FlatButton.Style.ACTION, accent, () -> send(f.key, on ? "aus" : "an")));
                }
                case "int", "num" -> {
                    boolean isInt = f.kind.equals("int");
                    EditBox b = box(cx + 18, y + 3, w - 54, f);
                    addRenderableWidget(new FlatButton(cx, y + 2, 16, 16, Component.literal("−"), ItemStack.EMPTY, FlatButton.Style.ACTION, accent,
                            () -> send(f.key, step(f.value, isInt, -1))));
                    addRenderableWidget(new FlatButton(cx + w - 34, y + 2, 16, 16, Component.literal("+"), ItemStack.EMPTY, FlatButton.Style.ACTION, accent,
                            () -> send(f.key, step(f.value, isInt, 1))));
                    addRenderableWidget(new FlatButton(cx + w - 16, y + 2, 16, 16, Component.literal("§a✔"), ItemStack.EMPTY, FlatButton.Style.ACTION, accent,
                            () -> send(f.key, b.getValue())));
                }
                case "enum" -> {
                    int cur = Math.max(0, f.options.indexOf(f.value));
                    String next = f.options.isEmpty() ? f.value : f.options.get((cur + 1) % f.options.size());
                    addRenderableWidget(new FlatButton(cx, y + 2, w, 16, Component.literal("§f" + f.value + " §8⟳"), ItemStack.EMPTY,
                            FlatButton.Style.ACTION, accent, () -> send(f.key, next)));
                }
                case "complex" -> {
                    FlatButton b = new FlatButton(cx, y + 2, w, 16, Component.literal("§e" + Lang.tr("citybuildmenu.cfg.open") + " §7(" + f.value + ")"),
                            new ItemStack(Items.CHEST), FlatButton.Style.ACTION, accent, () -> send("__open__", f.section));
                    b.setTooltip(Tooltip.create(Component.literal(Lang.tr("citybuildmenu.cfg.open.tip"))));
                    addRenderableWidget(b);
                }
                default -> {
                    EditBox b = box(cx, y + 3, w - 18, f);
                    addRenderableWidget(new FlatButton(cx + w - 16, y + 2, 16, 16, Component.literal("§a✔"), ItemStack.EMPTY, FlatButton.Style.ACTION, accent,
                            () -> send(f.key, b.getValue())));
                }
            }
            if (changed) {
                FlatButton r = new FlatButton(cx + ctrlW - 16, y + 2, 16, 16, Component.literal("↺"), ItemStack.EMPTY, FlatButton.Style.ACTION, accent,
                        () -> send(f.key, "__reset__"));
                r.setTooltip(Tooltip.create(Component.literal(Lang.tr("citybuildmenu.cfg.reset", f.def.isEmpty() ? "–" : f.def))));
                addRenderableWidget(r);
            }
            y += ROW;
        }

        // Fußleiste (vom Server vorgegeben; ältere Core-Versionen schicken keine)
        int by = top + panelH - FOOTER + 5, bx = left + SEC_W + 8;
        if (!footer.isEmpty()) {
            int n = footer.size();
            int fw2 = (panelW - SEC_W - 16 - (n - 1) * 4) / n;
            for (int i = 0; i < n; i++) {
                Foot f = footer.get(i);
                Runnable act = f.action.equals("__close__") ? this::onClose : () -> send(f.action, f.value.equals("$section") ? currentSection() : f.value);
                addRenderableWidget(new FlatButton(bx + i * (fw2 + 4), by, fw2, 16, Component.literal(f.label), item(f.icon),
                        FlatButton.Style.ACTION, accent, act));
            }
            return;
        }
        int bw = (panelW - SEC_W - 16 - 12) / 4;
        addRenderableWidget(new FlatButton(bx, by, bw, 16, Component.literal(Lang.tr("citybuildmenu.cfg.gamerules")), new ItemStack(Items.KNOWLEDGE_BOOK),
                FlatButton.Style.ACTION, accent, () -> send("__gamerules__", "")));
        addRenderableWidget(new FlatButton(bx + bw + 4, by, bw, 16, Component.literal(Lang.tr("citybuildmenu.cfg.reload")), new ItemStack(Items.WRITABLE_BOOK),
                FlatButton.Style.ACTION, accent, () -> send("__reload__", "")));
        addRenderableWidget(new FlatButton(bx + 2 * (bw + 4), by, bw, 16, Component.literal(Lang.tr("citybuildmenu.cfg.ranks")), new ItemStack(Items.GOLDEN_HELMET),
                FlatButton.Style.ACTION, accent, () -> send("__ranks__", "")));
        addRenderableWidget(new FlatButton(bx + 3 * (bw + 4), by, bw, 16, Component.literal("§a" + Lang.tr("citybuildmenu.hudset.done")), new ItemStack(Items.LIME_DYE),
                FlatButton.Style.ACTION, accent, this::onClose));
    }

    private String currentSection() {
        return secs.isEmpty() || selected >= secs.size() ? "" : secs.get(selected).id;
    }

    private EditBox box(int x, int y, int w, Fld f) {
        EditBox b = new EditBox(this.font, x, y, Math.max(20, w), 14, Component.literal(f.label));
        b.setMaxLength(4000);
        b.setValue(f.value);
        b.moveCursorToStart(false);
        addRenderableWidget(b);
        boxes.put(b, f);
        return b;
    }

    private static String step(String value, boolean isInt, int dir) {
        double v;
        try {
            v = Double.parseDouble(value.replace(",", "."));
        } catch (NumberFormatException e) {
            return value;
        }
        double a = Math.abs(v);
        double s = isInt ? (a >= 10000 ? 1000 : a >= 1000 ? 100 : a >= 100 ? 10 : 1) : (a >= 10 ? 1 : a >= 1 ? 0.1 : 0.05);
        double n = v + dir * s;
        if (isInt) {
            return String.valueOf(Math.round(n));
        }
        return String.valueOf(Math.round(n * 1000) / 1000.0);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if ((key == 257 || key == 335) && getFocused() instanceof EditBox eb && boxes.containsKey(eb)) {
            send(boxes.get(eb).key, eb.getValue());
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (mx < left + SEC_W) {
            secScroll -= (int) Math.signum(sy);
        } else {
            fieldScroll -= (int) Math.signum(sy) * 2;
        }
        rebuildWidgets();
        return true;
    }

    private final long openedAt = System.currentTimeMillis();

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // in render() (Öffnen-Animation)
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        Ui.begin(g, openedAt, this.width / 2, this.height / 2);
        Ui.panel(g, left, top, panelW, panelH, HEADER, SEC_W, Theme.c(), Theme.accent(0xE0A54A));
        g.fill(left + SEC_W, top + panelH - FOOTER, left + panelW, top + panelH - FOOTER + 1, Theme.c().border);
        renderInner(g, mouseX, mouseY, partialTick);
        Ui.end(g);
    }

    private void renderInner(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        Theme t = Theme.c();
        g.drawString(this.font, "⚙ " + (titleText.isEmpty() ? this.title.getString() : titleText) + (readonly ? " §8(" + Lang.tr("citybuildmenu.cfg.readonly") + ")" : ""), left + 8, top + 8, t.tabSelected, !t.light);
        // Feldnamen
        Fld hover = null;
        for (int i = 0; i < labelRects.size(); i++) {
            int[] r = labelRects.get(i);
            Fld f = labelFields.get(i);
            String l = f.label + (f.restart ? " §c*" : "");
            if (this.font.width(l) > r[2]) {
                l = this.font.plainSubstrByWidth(l, r[2] - 6) + "…";
            }
            boolean changed = !f.kind.equals("complex") && !f.value.equals(f.def);
            g.drawString(this.font, Theme.adapt((changed ? "§e" : "§f") + l), r[0], r[1] + 6, t.text, false);
            if (mouseX >= r[0] && mouseX < r[0] + r[2] && mouseY >= r[1] && mouseY < r[1] + r[3]) {
                hover = f;
            }
            g.fill(r[0], r[1] + ROW - 2, left + panelW - 8, r[1] + ROW - 1, t.hoverBg);
        }
        for (int[] r : valueRects) {
            Fld f = labelFields.get(r[3]);
            String v = f.kind.equals("bool") ? (f.value.equalsIgnoreCase("true") ? "§a" + Lang.tr("citybuildmenu.hudset.on") : "§c" + Lang.tr("citybuildmenu.hudset.off"))
                    : "§f" + (f.value.isEmpty() ? "–" : f.value);
            if (this.font.width(v) > r[2]) {
                v = this.font.plainSubstrByWidth(v, r[2] - 6) + "…";
            }
            g.drawString(this.font, Theme.adapt(v), r[0] + r[2] - this.font.width(v), r[1] + 6, t.text, false);
        }
        if (!note.isEmpty()) {
            g.drawString(this.font, Theme.adapt(note), left + 6, top + panelH - FOOTER + 9, t.muted, false);
        }
        List<Fld> vf = visibleFields();
        if (vf.isEmpty()) {
            g.drawString(this.font, Theme.adapt("§7" + Lang.tr("citybuildmenu.cfg.none")), left + SEC_W + 10, top + HEADER + 10, t.muted, false);
        } else if (vf.size() > rowsVisible()) {
            g.drawString(this.font, (fieldScroll + 1) + "–" + Math.min(vf.size(), fieldScroll + rowsVisible()) + " / " + vf.size(),
                    left + SEC_W + 8, top + panelH - FOOTER - 10, t.muted, false);
        }
        // Rückmeldung
        if (!msg.isEmpty() && System.currentTimeMillis() - msgAt < 5000) {
            int mw = this.font.width(msg);
            g.drawString(this.font, Theme.adapt(msg), left + panelW - 160 - mw, top + 8, t.text, false);
        }
        if (hover != null) {
            List<FormattedCharSequence> lines = new ArrayList<>(this.font.split(Component.literal("§6" + hover.label), 240));
            if (!hover.doc.isEmpty()) {
                lines.addAll(this.font.split(Component.literal("§7" + hover.doc), 240));
            }
            if (!hover.kind.equals("complex")) {
                lines.addAll(this.font.split(Component.literal("§8" + Lang.tr("citybuildmenu.cfg.default", hover.def.isEmpty() ? "–" : hover.def)), 240));
            }
            if (hover.key.startsWith("@") && hover.key.contains("|")) {
                lines.addAll(this.font.split(Component.literal("§8" + hover.key.substring(1, hover.key.indexOf('|'))), 240));
            }
            if (hover.restart) {
                lines.addAll(this.font.split(Component.literal("§c" + Lang.tr("citybuildmenu.cfg.restart")), 240));
            }
            g.renderTooltip(this.font, lines, mouseX, mouseY);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
