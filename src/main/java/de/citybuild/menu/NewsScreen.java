package de.citybuild.menu;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * Neuigkeiten: links "Serverupdates" (vom Team), rechts "Changelog".
 * Übersicht mit Karten (Banner als Hintergrund, NEU, angeheftet, geplant), Klick öffnet die ganze Nachricht
 * mit Bildern, Umfrage und Knopf. Alles, was etwas ändert, läuft als Befehl über den Server (/news …).
 */
public class NewsScreen extends Screen {
    private record Card(JsonObject src, long id, String title, String meta, String kind, int color, boolean fresh,
                        boolean pinned, boolean planned, String banner, List<FormattedCharSequence> lines, boolean more, String foot) {
    }

    /** Klickfläche, die beim Zeichnen gemerkt wird (Karten, Umfrage-Antworten …). */
    private record Hit(int x, int y, int w, int h, Runnable run) {
    }

    private static final int HEADER = 26, FOOT = 30, PAD = 10, LINE = 10, PREVIEW = 3;
    private static final String[] KINDS = {"update", "wartung", "event", "info", "umfrage"};

    private JsonObject data;
    private String tab = "updates";
    private boolean onJoin = true;
    private boolean team;
    private final List<Card> cards = new ArrayList<>();
    private final List<Hit> hits = new ArrayList<>();
    private int left, top, panelW, panelH, listTop, listBottom;
    private int contentH;
    private float scroll, scrollAnim;
    private final long openedAt = System.currentTimeMillis();
    private long tabAt = System.currentTimeMillis();
    private float tabSlide = -1;
    private long lastFrame;
    /** Geöffnete Nachricht (null = Übersicht). */
    private Long detailId;
    private float overviewScroll;

    public NewsScreen(String json) {
        super(Component.literal(Lang.tr("citybuildmenu.news.title")));
        read(json);
    }

    /** Neue Daten (z. B. nach Abstimmen) ohne das Fenster neu aufzumachen. */
    public void update(String json) {
        read(json);
        if (detailId != null && find(detailId) == null) {
            detailId = null;
        }
        rebuildWidgets();
    }

    private void read(String json) {
        try {
            data = JsonParser.parseString(json).getAsJsonObject();
        } catch (Exception e) {
            data = new JsonObject();
        }
        if (data.has("tab")) {
            tab = data.get("tab").getAsString();
        }
        onJoin = !data.has("onJoin") || data.get("onJoin").getAsBoolean();
        team = data.has("team") && data.get("team").getAsBoolean();
    }

    private int accent() {
        return Theme.accent(0xE0A54A);
    }

    static int kindColor(String kind) {
        return switch (kind == null ? "" : kind) {
            case "wartung" -> 0xFFB04A;
            case "event" -> 0xFF6FD0;
            case "info" -> 0x9AA7B8;
            case "umfrage" -> 0x7CE07C;
            default -> 0x5CC8FF;
        };
    }

    private static String kindName(String kind) {
        String k = kind == null || kind.isEmpty() ? "update" : kind;
        return Lang.tr("citybuildmenu.news.kind." + k);
    }

    private static String str(JsonObject o, String k) {
        return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : "";
    }

    private static boolean bool(JsonObject o, String k) {
        return o.has(k) && o.get(k).getAsBoolean();
    }

    private JsonObject find(long id) {
        JsonArray arr = data.has("updates") ? data.getAsJsonArray("updates") : new JsonArray();
        for (JsonElement el : arr) {
            if (el.getAsJsonObject().get("id").getAsLong() == id) {
                return el.getAsJsonObject();
            }
        }
        return null;
    }

    /** Text der Nachricht in Zeilen – echte Zeilenumbrüche, alte "|"-Trenner und "\n" zählen. */
    private List<FormattedCharSequence> wrap(String text, int w) {
        List<FormattedCharSequence> out = new ArrayList<>();
        for (String part : text.split("\\r?\\n|\\s*\\|\\s*|\\\\n")) {
            if (part.isBlank()) {
                out.add(FormattedCharSequence.EMPTY);
            } else {
                out.addAll(this.font.split(Component.literal(MenuScreen.color(part)), w));
            }
        }
        return out;
    }

    private void buildCards() {
        cards.clear();
        int textW = panelW - 2 * PAD - 22;
        if ("changelog".equals(tab)) {
            JsonArray arr = data.has("changelog") ? data.getAsJsonArray("changelog") : new JsonArray();
            for (JsonElement el : arr) {
                JsonObject o = el.getAsJsonObject();
                List<FormattedCharSequence> lines = new ArrayList<>();
                for (JsonElement l : o.getAsJsonArray("lines")) {
                    lines.addAll(this.font.split(Component.literal(MenuScreen.color("&8• &r" + l.getAsString())), textW));
                }
                cards.add(new Card(o, 0, str(o, "version"), str(o, "date"), "", accent(), bool(o, "new"), false, false, "", lines, false, ""));
            }
        } else {
            JsonArray arr = data.has("updates") ? data.getAsJsonArray("updates") : new JsonArray();
            for (JsonElement el : arr) {
                JsonObject o = el.getAsJsonObject();
                List<FormattedCharSequence> all = wrap(str(o, "text"), textW);
                boolean more = all.size() > PREVIEW || (o.has("images") && !o.getAsJsonArray("images").isEmpty());
                List<FormattedCharSequence> lines = new ArrayList<>(all.subList(0, Math.min(PREVIEW, all.size())));
                String kind = str(o, "kind");
                String meta = str(o, "date") + (str(o, "author").isEmpty() ? "" : " · " + str(o, "author"));
                String foot = "";
                if (o.has("options")) {
                    int votes = 0;
                    for (JsonElement v : o.getAsJsonArray("votes")) {
                        votes += v.getAsInt();
                    }
                    int mine = o.has("myVote") ? o.get("myVote").getAsInt() : -1;
                    foot = "§a▤ " + Lang.tr("citybuildmenu.news.votes", votes) + (mine < 0 ? " §8· §e" + Lang.tr("citybuildmenu.news.vote.now") : " §8· §7✔");
                } else if (more) {
                    foot = "§8" + Lang.tr("citybuildmenu.news.more");
                }
                cards.add(new Card(o, o.get("id").getAsLong(), str(o, "title"), meta, kind, kindColor(kind), bool(o, "new"),
                        bool(o, "pinned"), bool(o, "planned"), str(o, "banner"), lines, more, foot));
            }
        }
        contentH = 0;
        for (Card c : cards) {
            contentH += cardH(c) + 6;
        }
    }

    private int cardH(Card c) {
        int h = 24 + c.lines().size() * LINE + 4 + (c.foot().isEmpty() ? 0 : LINE + 2);
        return c.banner().isEmpty() ? h : Math.max(h, 64);
    }

    @Override
    protected void init() {
        panelW = Math.min(480, this.width - 16);
        panelH = Math.min(320, this.height - 16);
        left = (this.width - panelW) / 2;
        top = (this.height - panelH) / 2;
        listTop = top + HEADER + 24;
        listBottom = top + panelH - FOOT;
        int acc = accent();
        int by = top + panelH - FOOT + 6;
        int bw = (panelW - 2 * PAD - 8) / 3;

        addRenderableWidget(new FlatButton(left + panelW - 24, top + 5, 18, 16, Component.literal("✕"), ItemStack.EMPTY,
                FlatButton.Style.ICON, acc, this::onClose));

        JsonObject d = detailId == null ? null : find(detailId);
        if (d != null) {
            contentH = 0; // wird beim Zeichnen ermittelt
            addRenderableWidget(new FlatButton(left + PAD, top + HEADER + 4, 14, 14, Component.literal("‹"),
                    ItemStack.EMPTY, FlatButton.Style.ICON, acc, this::back).tip(Lang.tr("citybuildmenu.news.back") + " §8(⌫)"));
            if (team) {
                addRenderableWidget(new FlatButton(left + panelW - PAD - 60, top + HEADER + 3, 28, 16, Component.literal("✎"), ItemStack.EMPTY,
                        FlatButton.Style.ACTION, acc, () -> command("news bearbeiten " + detailId)).tip(Lang.tr("citybuildmenu.news.edit")));
                addRenderableWidget(new FlatButton(left + panelW - PAD - 28, top + HEADER + 3, 28, 16, Component.literal("§c✕"), ItemStack.EMPTY,
                        FlatButton.Style.ACTION, acc, () -> command("news loeschen " + detailId)).tip(Lang.tr("citybuildmenu.news.delete")));
            }
            addRenderableWidget(new FlatButton(left + PAD, by, bw, 18, Component.literal(Lang.tr("citybuildmenu.news.back")),
                    new ItemStack(Items.ARROW), FlatButton.Style.ACTION, acc, this::back));
            String link = str(d, "link"), label = str(d, "button");
            if (!link.isEmpty()) {
                addRenderableWidget(new FlatButton(left + PAD + bw + 4, by, bw, 18, Component.literal("§e" + (label.isEmpty() ? link : label)),
                        new ItemStack(link.startsWith("/") ? Items.COMMAND_BLOCK : Items.COMPASS), FlatButton.Style.ACTION, acc,
                        () -> action(link)).tip(link));
            }
            addRenderableWidget(new FlatButton(left + panelW - PAD - bw, by, bw, 18, Component.literal("§a" + Lang.tr("citybuildmenu.news.ok")),
                    new ItemStack(Items.EMERALD), FlatButton.Style.ACTION, acc, this::onClose));
            return;
        }
        detailId = null;
        buildCards();
        scroll = Math.max(0, Math.min(scroll, maxScroll()));

        // Reiter
        int tw = 110;
        addRenderableWidget(new FlatButton(left + PAD, top + HEADER + 3, tw, 16, Component.literal(Lang.tr("citybuildmenu.news.updates")),
                new ItemStack(Items.BELL), FlatButton.Style.TAB, acc, () -> switchTab("updates")).selected("updates".equals(tab)).externalBar());
        addRenderableWidget(new FlatButton(left + PAD + tw + 4, top + HEADER + 3, tw, 16, Component.literal(Lang.tr("citybuildmenu.news.changelog")),
                new ItemStack(Items.WRITABLE_BOOK), FlatButton.Style.TAB, acc, () -> switchTab("changelog")).selected("changelog".equals(tab)).externalBar());

        addRenderableWidget(new FlatButton(left + PAD, by, bw, 18,
                Component.literal(onJoin ? Lang.tr("citybuildmenu.news.onjoin.on") : Lang.tr("citybuildmenu.news.onjoin.off")),
                new ItemStack(onJoin ? Items.LIME_DYE : Items.GRAY_DYE), FlatButton.Style.ACTION, acc, () -> {
                    onJoin = !onJoin;
                    command(onJoin ? "news an" : "news aus");
                    rebuildWidgets();
                }));
        if (team && Minecraft.getInstance().getConnection() != null && Minecraft.getInstance().getConnection().hasChannel(ImgUpPayload.TYPE)) {
            addRenderableWidget(new FlatButton(left + panelW - 46, top + 5, 18, 16, Component.literal("⇪"), ItemStack.EMPTY,
                    FlatButton.Style.ICON, acc, () -> Minecraft.getInstance().setScreen(new UploadScreen(this)))
                    .tip(Lang.tr("citybuildmenu.upload.button")));
        }
        if (team) {
            addRenderableWidget(new FlatButton(left + PAD + bw + 4, by, bw, 18, Component.literal(Lang.tr("citybuildmenu.news.write")),
                    new ItemStack(Items.WRITABLE_BOOK), FlatButton.Style.ACTION, acc, () -> command("news schreiben")));
        }
        addRenderableWidget(new FlatButton(left + panelW - PAD - bw, by, bw, 18, Component.literal("§a" + Lang.tr("citybuildmenu.news.ok")),
                new ItemStack(Items.EMERALD), FlatButton.Style.ACTION, acc, this::onClose));
    }

    private void openDetail(long id) {
        click();
        overviewScroll = scroll;
        detailId = id;
        scroll = 0;
        scrollAnim = 0;
        tabAt = System.currentTimeMillis();
        rebuildWidgets();
    }

    private void back() {
        detailId = null;
        scroll = overviewScroll;
        scrollAnim = overviewScroll;
        tabAt = System.currentTimeMillis();
        rebuildWidgets();
    }

    private void action(String link) {
        if (link.startsWith("/")) {
            String cmd = link.substring(1).trim();
            if (safeCommand(cmd)) {
                onClose();
                command(cmd);
                return;
            }
            // Unbekannte Befehle aus Neuigkeiten erst bestätigen lassen (z. B. nichts heimlich bezahlen)
            Minecraft.getInstance().setScreen(new net.minecraft.client.gui.screens.ConfirmScreen(yes -> {
                if (yes) {
                    Minecraft.getInstance().setScreen(null);
                    command(cmd);
                } else {
                    Minecraft.getInstance().setScreen(this);
                }
            }, Component.literal(Lang.tr("citybuildmenu.news.confirmcmd")), Component.literal("§e/" + cmd)));
        } else if (link.startsWith("https://")) {
            ConfirmLinkScreen.confirmLinkNow(this, link);
        }
    }

    /** Befehle, die nur etwas anzeigen oder teleportieren – die laufen ohne Nachfrage. */
    private static final java.util.Set<String> SAFE = java.util.Set.of("warp", "warps", "spawn", "besuchen", "event", "news", "regeln",
            "hilfe", "faq", "shop", "ah", "laeden", "kalender", "aufgaben", "wahl", "wettbewerb", "arena", "projekt", "rangliste",
            "saison", "lotto", "kisten", "vote", "spenden", "leitfaden", "befehle", "discord", "farmwelt", "stadt", "wochenware",
            "sonderangebote", "restposten", "schaufenster", "brett", "profil", "erfolge");

    static boolean safeCommand(String cmd) {
        String first = cmd.split("\\s+", 2)[0].toLowerCase(java.util.Locale.ROOT);
        return SAFE.contains(first) && !cmd.contains(";");
    }

    private void switchTab(String t) {
        if (!t.equals(tab)) {
            tab = t;
            tabAt = System.currentTimeMillis();
            scroll = 0;
            scrollAnim = 0;
            rebuildWidgets();
        }
    }

    private void command(String cmd) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.connection.sendCommand(cmd);
        }
    }

    private int maxScroll() {
        return Math.max(0, contentH - (listBottom - listTop));
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        scroll = Math.max(0, Math.min(maxScroll(), scroll - (float) sy * 24));
        return true;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) {
            return true;
        }
        if (button == 0 && my >= listTop && my < listBottom) {
            for (int i = hits.size() - 1; i >= 0; i--) {
                Hit h = hits.get(i);
                if (mx >= h.x() && mx < h.x() + h.w() && my >= h.y() && my < h.y() + h.h()) {
                    h.run().run();
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (detailId != null && (key == 259 || key == 256)) { // Backspace / Esc: zurück zur Übersicht
            back();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    private static void click() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // in render()
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        long now = System.currentTimeMillis();
        float dt = lastFrame == 0 ? 0f : Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;
        scrollAnim = Ui.approach(scrollAnim, scroll, 14f, dt);
        Theme t = Theme.c();
        int acc = accent();
        hits.clear();
        super.renderBackground(g, mouseX, mouseY, partialTick);
        Ui.begin(g, openedAt, this.width / 2, this.height / 2);
        Ui.panel(g, left, top, panelW, panelH, HEADER, 0, t, acc);
        g.fill(left + 6, listBottom + 2, left + panelW - 6, listBottom + 3, t.border);

        JsonObject d = detailId == null ? null : find(detailId);
        if (d == null) {
            float target = "changelog".equals(tab) ? 114 : 0;
            tabSlide = tabSlide < 0 || !Ui.animated() ? target : Ui.approach(tabSlide, target, 16f, dt);
            int sx = left + PAD + Math.round(tabSlide);
            Ui.round(g, sx, top + HEADER + 3, 110, 16, 2, t.highlight);
            g.fill(sx + 4, top + HEADER + 18, sx + 106, top + HEADER + 20, 0xFF000000 | acc);
        }

        super.render(g, mouseX, mouseY, partialTick);
        g.drawString(this.font, "✉ " + this.title.getString(), left + PAD, top + 9, t.tabSelected, !t.light);

        if (d == null && "updates".equals(tab)) {
            drawLegend(g, t, mouseX, mouseY);
        }

        float tin = Ui.since(tabAt, 260);
        g.enableScissor(left + 2, listTop, left + panelW - 2, listBottom);
        if (d != null) {
            contentH = drawDetail(g, d, left + PAD, listTop - Math.round(scrollAnim), panelW - 2 * PAD - 6, t, tin, mouseX, mouseY);
        } else {
            int y = listTop - Math.round(scrollAnim);
            int i = 0;
            for (Card c : cards) {
                int h = cardH(c);
                if (y + h >= listTop && y <= listBottom) {
                    float in = Ui.since(Math.max(openedAt, tabAt) + Math.min(240, i * 45L), 260);
                    drawCard(g, c, left + PAD, y + Math.round((1 - in) * 8), panelW - 2 * PAD, h, t, in * tin, mouseX, mouseY);
                }
                y += h + 6;
                i++;
            }
            if (cards.isEmpty()) {
                g.drawCenteredString(this.font, Theme.adapt("§7" + Lang.tr("updates".equals(tab) ? "citybuildmenu.news.empty" : "citybuildmenu.news.emptylog")),
                        left + panelW / 2, (listTop + listBottom) / 2 - 4, t.muted);
            }
        }
        g.disableScissor();
        int maxS = maxScroll();
        if (scroll > maxS) {
            scroll = maxS;
        }
        if (maxS > 0) {
            int trackH = listBottom - listTop;
            int barH = Math.max(14, trackH * trackH / Math.max(1, contentH));
            int barY = listTop + (int) ((trackH - barH) * Math.min(1f, scrollAnim / maxS));
            Ui.round(g, left + panelW - 5, listTop, 2, trackH, 1, t.hoverBg);
            Ui.round(g, left + panelW - 5, barY, 2, barH, 1, 0xFF000000 | acc);
        }
        Ui.end(g);
    }

    /** Farblegende rechts neben den Reitern: welche Farbe welche Art ist. */
    private void drawLegend(GuiGraphics g, Theme t, int mx, int my) {
        int x = left + panelW - PAD - 4;
        int y = top + HEADER + 7;
        for (int i = KINDS.length - 1; i >= 0; i--) {
            String n = kindName(KINDS[i]);
            int w = this.font.width(n);
            x -= w;
            g.drawString(this.font, n, x, y, t.muted, false);
            x -= 8;
            Ui.round(g, x, y + 1, 6, 6, 3, 0xFF000000 | kindColor(KINDS[i]));
            x -= 8;
            if (x < left + PAD + 230) {
                break; // zu schmal: lieber weglassen als überlappen
            }
        }
    }

    private void drawCard(GuiGraphics g, Card c, int x, int y, int w, int h, Theme t, float in, int mx, int my) {
        boolean hover = mx >= x && mx < x + w && my >= Math.max(y, listTop) && my < Math.min(y + h, listBottom);
        boolean clickable = c.id() > 0;
        Ui.round(g, x, y, w, h, 3, Ui.fade(hover && clickable ? t.btnHover : t.btn, in));
        if (!c.banner().isEmpty()) {
            BgImage.Tex tex = RemoteImage.get(c.banner());
            if (tex != null) {
                BgImage.cover(g, tex, x + 1, y + 1, w - 2, h - 2);
                // Text muss lesbar bleiben: links dunkler, rechts heller
                int base = t.panel & 0xFFFFFF;
                g.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, Ui.rgba(base, (hover ? 0.62f : 0.72f) * in), Ui.rgba(base, 0.9f * in));
            }
        }
        Ui.round(g, x, y + 2, 3, h - 4, 1, Ui.rgba(c.color(), in));
        g.fill(x + 4, y, x + w - 3, y + 1, Ui.rgba(0xFFFFFF, (t.light ? 0.5f : 0.05f) * in));
        int tx = x + 12;
        String title = (c.pinned() ? "&6⚑ &r" : "") + "&l" + c.title();
        g.drawString(this.font, MenuScreen.color(title), tx, y + 6, Ui.textAlpha(t.btnText, in), false);
        int after = tx + this.font.width(MenuScreen.color(title)) + 6;
        if (c.planned()) {
            String pl = Lang.tr("citybuildmenu.news.planned");
            int pw = this.font.width(pl) + 6;
            Ui.pill(g, after, y + 5, pw, 10, Ui.rgba(0x6A7280, in));
            g.drawString(this.font, pl, after + 3, y + 6, Ui.textAlpha(0xFFFFFFFF, in), false);
            after += pw + 4;
        } else if (c.fresh()) {
            float pulse = Ui.animated() ? 0.7f + 0.3f * (float) Math.sin(System.currentTimeMillis() / 300.0) : 1f;
            String nw = Lang.tr("citybuildmenu.news.new");
            int nwW = this.font.width(nw) + 6;
            Ui.pill(g, after, y + 5, nwW, 10, Ui.rgba(0xE0453A, pulse * in));
            g.drawString(this.font, nw, after + 3, y + 6, Ui.textAlpha(0xFFFFFFFF, in), false);
        }
        int metaW = this.font.width(c.meta());
        g.drawString(this.font, c.meta(), x + w - 6 - metaW, y + 6, Ui.textAlpha(t.muted, in), false);
        int ly = y + 20;
        for (FormattedCharSequence line : c.lines()) {
            g.drawString(this.font, line, tx, ly, Ui.textAlpha(t.text, in), false);
            ly += LINE;
        }
        if (!c.foot().isEmpty()) {
            g.drawString(this.font, Theme.adapt(c.foot()), tx, ly + 2, Ui.textAlpha(t.muted, in), false);
        }
        if (clickable) {
            if (hover) {
                g.drawString(this.font, "»", x + w - 12, y + h - 13, Ui.textAlpha(0xFF000000 | accent(), in), false);
            }
            long id = c.id();
            hits.add(new Hit(x, y, w, h, () -> openDetail(id)));
        }
    }

    /** Ganze Nachricht: Banner, Titel, Text, Bilder, Umfrage. Gibt die Gesamthöhe zurück. */
    private int drawDetail(GuiGraphics g, JsonObject o, int x, int y0, int w, Theme t, float in, int mx, int my) {
        int y = y0;
        String kind = str(o, "kind");
        int col = kindColor(kind);
        String banner = str(o, "banner");
        int headH = 34;
        if (!banner.isEmpty()) {
            BgImage.Tex tex = RemoteImage.get(banner);
            int bh = tex == null ? 60 : Math.min(110, Math.max(50, w * tex.h() / Math.max(1, tex.w())));
            headH = Math.max(headH, bh);
            Ui.round(g, x, y, w, headH, 3, Ui.fade(t.btn, in));
            if (tex != null) {
                BgImage.cover(g, tex, x + 1, y + 1, w - 2, headH - 2);
                g.fillGradient(x + 1, y + headH / 3, x + w - 1, y + headH - 1, Ui.rgba(t.panel & 0xFFFFFF, 0f), Ui.rgba(t.panel & 0xFFFFFF, 0.92f * in));
            } else if (!RemoteImage.failed(banner)) {
                g.drawCenteredString(this.font, "…", x + w / 2, y + headH / 2 - 4, t.muted);
            }
        } else {
            Ui.round(g, x, y, w, headH, 3, Ui.fade(t.btn, in));
        }
        Ui.round(g, x, y + 2, 3, headH - 4, 1, Ui.rgba(col, in));
        String title = (bool(o, "pinned") ? "&6⚑ &r" : "") + "&l" + str(o, "title");
        g.drawString(this.font, MenuScreen.color(title), x + 12, y + headH - 24, Ui.textAlpha(t.btnText, in), true);
        String kn = kindName(kind);
        int kw = this.font.width(kn) + 8;
        Ui.pill(g, x + 12, y + headH - 13, kw, 10, Ui.rgba(col, 0.85f * in));
        g.drawString(this.font, kn, x + 16, y + headH - 12, Ui.textAlpha(0xFF111111, in), false);
        String meta = (bool(o, "planned") ? "⏲ " : "") + str(o, "date") + (str(o, "author").isEmpty() ? "" : " · " + str(o, "author"));
        g.drawString(this.font, meta, x + 12 + kw + 6, y + headH - 12, Ui.textAlpha(t.muted, in), false);
        y += headH + 8;

        for (FormattedCharSequence line : wrap(str(o, "text"), w - 12)) {
            g.drawString(this.font, line, x + 6, y, Ui.textAlpha(t.text, in), false);
            y += LINE;
        }

        // Bilder in voller Breite (Seitenverhältnis bleibt)
        if (o.has("images")) {
            for (JsonElement el : o.getAsJsonArray("images")) {
                String url = el.getAsString();
                y += 6;
                BgImage.Tex tex = RemoteImage.get(url);
                if (tex == null) {
                    Ui.round(g, x + 6, y, w - 12, 40, 3, Ui.fade(t.btn, in));
                    g.drawCenteredString(this.font, RemoteImage.failed(url) ? "§7" + Lang.tr("citybuildmenu.news.imgfail") : "§7…",
                            x + w / 2, y + 16, t.muted);
                    y += 40;
                    continue;
                }
                int iw = w - 12, ih = iw * tex.h() / Math.max(1, tex.w());
                if (ih > 180) {
                    ih = 180;
                    iw = ih * tex.w() / Math.max(1, tex.h());
                }
                int ix = x + (w - iw) / 2;
                g.blit(tex.id(), ix, y, iw, ih, 0, 0, tex.w(), tex.h(), tex.w(), tex.h());
                y += ih;
            }
        }

        // Umfrage: Balken mit Prozent, Klick = abstimmen (oder Stimme ändern)
        if (o.has("options")) {
            y += 10;
            JsonArray opts = o.getAsJsonArray("options"), votes = o.getAsJsonArray("votes");
            int total = 0;
            for (JsonElement v : votes) {
                total += v.getAsInt();
            }
            int mine = o.has("myVote") ? o.get("myVote").getAsInt() : -1;
            boolean planned = bool(o, "planned");
            g.drawString(this.font, Theme.adapt("§a▤ §f" + Lang.tr("citybuildmenu.news.poll") + " §8· " + Lang.tr("citybuildmenu.news.votes", total)),
                    x + 6, y, t.text, false);
            y += 13;
            long id = o.get("id").getAsLong();
            for (int i = 0; i < opts.size(); i++) {
                int n = votes.get(i).getAsInt();
                float share = total == 0 ? 0 : n / (float) total;
                boolean hover = !planned && mx >= x + 6 && mx < x + w - 6 && my >= Math.max(y, listTop) && my < Math.min(y + 18, listBottom);
                Ui.round(g, x + 6, y, w - 12, 18, 3, Ui.fade(hover ? t.btnHover : t.btn, in));
                int bw = Math.round((w - 14) * share);
                if (bw > 2) {
                    Ui.round(g, x + 7, y + 1, bw, 16, 2, Ui.rgba(i == mine ? accent() : col, (i == mine ? 0.55f : 0.3f) * in));
                }
                g.drawString(this.font, (i == mine ? "§a✔ §f" : "§f") + opts.get(i).getAsString(), x + 12, y + 5, Ui.textAlpha(t.btnText, in), false);
                String pct = Math.round(share * 100) + " % §8(" + n + ")";
                g.drawString(this.font, pct, x + w - 12 - this.font.width(pct), y + 5, Ui.textAlpha(t.muted, in), false);
                if (!planned) {
                    int nr = i + 1;
                    hits.add(new Hit(x + 6, y, w - 12, 18, () -> {
                        click();
                        command("news abstimmen " + id + " " + nr);
                    }));
                }
                y += 21;
            }
            if (mine < 0 && !planned) {
                g.drawString(this.font, Theme.adapt("§8" + Lang.tr("citybuildmenu.news.vote.hint")), x + 6, y + 1, t.muted, false);
                y += 12;
            }
        }
        return y - y0 + 8;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
