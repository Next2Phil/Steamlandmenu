package de.citybuild.menu;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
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
 * Neuigkeiten beim Joinen: links "Serverupdates" (vom Team geschrieben), rechts "Changelog".
 * Karten mit NEU-Markierung, weiches Scrollen, unten der Schalter "beim Joinen zeigen".
 * Alles, was etwas ändert, läuft als Befehl über den Server (/news …).
 */
public class NewsScreen extends Screen {
    private record Card(long id, String title, String meta, int color, boolean fresh, List<FormattedCharSequence> lines) {
    }

    private static final int HEADER = 26, FOOT = 30, PAD = 10, LINE = 10;

    private JsonObject data;
    private String tab = "updates";
    private boolean onJoin = true;
    private boolean team;
    private final List<Card> cards = new ArrayList<>();
    private int left, top, panelW, panelH, listTop, listBottom;
    private int contentH;
    private float scroll, scrollAnim;
    private final long openedAt = System.currentTimeMillis();
    private long tabAt = System.currentTimeMillis();
    private float tabSlide = -1;
    private long lastFrame;

    public NewsScreen(String json) {
        super(Component.literal(Lang.tr("citybuildmenu.news.title")));
        read(json);
    }

    /** Neue Daten (z. B. nach Löschen) ohne das Fenster neu aufzumachen. */
    public void update(String json) {
        read(json);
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

    private static int kindColor(String kind) {
        return switch (kind == null ? "" : kind) {
            case "wartung" -> 0xFFB04A;
            case "event" -> 0xFF6FD0;
            case "info" -> 0x9AA7B8;
            default -> 0x5CC8FF;
        };
    }

    private static String str(JsonObject o, String k) {
        return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : "";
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
                cards.add(new Card(0, str(o, "version"), str(o, "date"), accent(), o.has("new") && o.get("new").getAsBoolean(), lines));
            }
        } else {
            JsonArray arr = data.has("updates") ? data.getAsJsonArray("updates") : new JsonArray();
            for (JsonElement el : arr) {
                JsonObject o = el.getAsJsonObject();
                List<FormattedCharSequence> lines = new ArrayList<>();
                for (String part : str(o, "text").split("\\s*\\|\\s*|\\\\n")) {
                    lines.addAll(this.font.split(Component.literal(MenuScreen.color(part)), textW));
                }
                String kind = str(o, "kind");
                String meta = str(o, "date") + (str(o, "author").isEmpty() ? "" : " · " + str(o, "author"));
                cards.add(new Card(o.get("id").getAsLong(), str(o, "title"), meta, kindColor(kind), o.has("new") && o.get("new").getAsBoolean(), lines));
            }
        }
        contentH = 0;
        for (Card c : cards) {
            contentH += cardH(c) + 6;
        }
    }

    private int cardH(Card c) {
        return 24 + c.lines().size() * LINE + 4;
    }

    @Override
    protected void init() {
        panelW = Math.min(440, this.width - 16);
        panelH = Math.min(300, this.height - 16);
        left = (this.width - panelW) / 2;
        top = (this.height - panelH) / 2;
        listTop = top + HEADER + 24;
        listBottom = top + panelH - FOOT;
        buildCards();
        scroll = Math.max(0, Math.min(scroll, maxScroll()));
        int acc = accent();

        // Reiter
        int tw = 120;
        addRenderableWidget(new FlatButton(left + PAD, top + HEADER + 3, tw, 16, Component.literal(Lang.tr("citybuildmenu.news.updates")),
                new ItemStack(Items.BELL), FlatButton.Style.TAB, acc, () -> switchTab("updates")).selected("updates".equals(tab)).externalBar());
        addRenderableWidget(new FlatButton(left + PAD + tw + 4, top + HEADER + 3, tw, 16, Component.literal(Lang.tr("citybuildmenu.news.changelog")),
                new ItemStack(Items.WRITABLE_BOOK), FlatButton.Style.TAB, acc, () -> switchTab("changelog")).selected("changelog".equals(tab)).externalBar());

        // Schließen
        addRenderableWidget(new FlatButton(left + panelW - 24, top + 5, 18, 16, Component.literal("✕"), ItemStack.EMPTY,
                FlatButton.Style.ICON, acc, this::onClose));

        // Fuß: Schalter, (Team) schreiben, OK
        int by = top + panelH - FOOT + 6;
        int bw = (panelW - 2 * PAD - 8) / 3;
        addRenderableWidget(new FlatButton(left + PAD, by, bw, 18,
                Component.literal(onJoin ? Lang.tr("citybuildmenu.news.onjoin.on") : Lang.tr("citybuildmenu.news.onjoin.off")),
                new ItemStack(onJoin ? Items.LIME_DYE : Items.GRAY_DYE), FlatButton.Style.ACTION, acc, () -> {
                    onJoin = !onJoin;
                    command(onJoin ? "news an" : "news aus");
                    rebuildWidgets();
                }));
        if (team) {
            addRenderableWidget(new FlatButton(left + PAD + bw + 4, by, bw, 18, Component.literal(Lang.tr("citybuildmenu.news.write")),
                    new ItemStack(Items.WRITABLE_BOOK), FlatButton.Style.ACTION, acc, () -> command("news schreiben")));
        }
        addRenderableWidget(new FlatButton(left + panelW - PAD - bw, by, bw, 18, Component.literal("§a" + Lang.tr("citybuildmenu.news.ok")),
                new ItemStack(Items.EMERALD), FlatButton.Style.ACTION, acc, this::onClose));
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
        // Team: ✎ und ✕ oben rechts auf einer Update-Karte
        if (team && "updates".equals(tab) && button == 0 && my >= listTop && my < listBottom) {
            int y = listTop - Math.round(scrollAnim);
            for (Card c : cards) {
                int h = cardH(c);
                int x2 = left + panelW - PAD;
                if (my >= y + 4 && my < y + 16) {
                    if (mx >= x2 - 14 && mx < x2 - 3) {
                        click();
                        command("news loeschen " + c.id());
                        return true;
                    }
                    if (mx >= x2 - 28 && mx < x2 - 16) {
                        click();
                        command("news bearbeiten " + c.id());
                        return true;
                    }
                }
                y += h + 6;
            }
        }
        return super.mouseClicked(mx, my, button);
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
        super.renderBackground(g, mouseX, mouseY, partialTick);
        Ui.begin(g, openedAt, this.width / 2, this.height / 2);
        Ui.panel(g, left, top, panelW, panelH, HEADER, 0, t, acc);
        g.fill(left + 6, listBottom + 2, left + panelW - 6, listBottom + 3, t.border);

        // gleitende Markierung unter dem aktiven Reiter
        float target = "changelog".equals(tab) ? 124 : 0;
        tabSlide = tabSlide < 0 || !Ui.animated() ? target : Ui.approach(tabSlide, target, 16f, dt);
        int sx = left + PAD + Math.round(tabSlide);
        Ui.round(g, sx, top + HEADER + 3, 120, 16, 2, t.highlight);
        g.fill(sx + 4, top + HEADER + 18, sx + 116, top + HEADER + 20, 0xFF000000 | acc);

        super.render(g, mouseX, mouseY, partialTick);

        g.drawString(this.font, "✉ " + this.title.getString(), left + PAD, top + 9, t.tabSelected, !t.light);

        // Karten
        float tin = Ui.since(tabAt, 260);
        g.enableScissor(left + 2, listTop, left + panelW - 2, listBottom);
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
        g.disableScissor();
        // Scrollbalken
        int maxS = maxScroll();
        if (maxS > 0) {
            int trackH = listBottom - listTop;
            int barH = Math.max(14, trackH * trackH / Math.max(1, contentH));
            int barY = listTop + (int) ((trackH - barH) * scrollAnim / maxS);
            Ui.round(g, left + panelW - 5, listTop, 2, trackH, 1, t.hoverBg);
            Ui.round(g, left + panelW - 5, barY, 2, barH, 1, 0xFF000000 | acc);
        }
        Ui.end(g);
    }

    private void drawCard(GuiGraphics g, Card c, int x, int y, int w, int h, Theme t, float in, int mx, int my) {
        boolean hover = mx >= x && mx < x + w && my >= Math.max(y, listTop) && my < Math.min(y + h, listBottom);
        Ui.round(g, x, y, w, h, 3, Ui.fade(hover ? t.btnHover : t.btn, in));
        Ui.round(g, x, y + 2, 3, h - 4, 1, Ui.rgba(c.color(), in));
        g.fill(x + 4, y, x + w - 3, y + 1, Ui.rgba(0xFFFFFF, (t.light ? 0.5f : 0.05f) * in));
        int tx = x + 12;
        g.drawString(this.font, MenuScreen.color("&l" + c.title()), tx, y + 6, Ui.textAlpha(t.btnText, in), false);
        int after = tx + this.font.width(MenuScreen.color("&l" + c.title())) + 6;
        if (c.fresh()) {
            float pulse = Ui.animated() ? 0.7f + 0.3f * (float) Math.sin(System.currentTimeMillis() / 300.0) : 1f;
            String nw = Lang.tr("citybuildmenu.news.new");
            int nwW = this.font.width(nw) + 6;
            Ui.pill(g, after, y + 5, nwW, 10, Ui.rgba(0xE0453A, pulse * in));
            g.drawString(this.font, nw, after + 3, y + 6, Ui.textAlpha(0xFFFFFFFF, in), false);
        }
        int metaW = this.font.width(c.meta());
        int right = x + w - 6 - (team && c.id() > 0 ? 28 : 0);
        g.drawString(this.font, c.meta(), right - metaW, y + 6, Ui.textAlpha(t.muted, in), false);
        if (team && c.id() > 0) {
            boolean onEdit = my >= y + 4 && my < y + 16 && mx >= x + w - 28 && mx < x + w - 16;
            boolean onDel = my >= y + 4 && my < y + 16 && mx >= x + w - 14 && mx < x + w - 3;
            g.drawString(this.font, "✎", x + w - 26, y + 6, onEdit ? 0xFFFFFFFF : t.muted, false);
            g.drawString(this.font, "✕", x + w - 12, y + 6, onDel ? 0xFFFF6B6B : t.muted, false);
        }
        int ly = y + 20;
        for (FormattedCharSequence line : c.lines()) {
            g.drawString(this.font, line, tx, ly, Ui.textAlpha(t.text, in), false);
            ly += LINE;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
