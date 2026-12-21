package de.citybuild.menu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Fenster-Baukasten: Alle Steamland-Fenster sehen gleich aus und bedienen sich gleich.
 * <ul>
 *   <li>Kopf: ‹ (nur bei Unterseiten), Symbol, Titel, Pfad in grau, ✕ rechts</li>
 *   <li>Drei Breiten: klein 320, mittel 480, groß 600 (schrumpfen bei kleinem Bildschirm)</li>
 *   <li>Fußleiste: Nebenknöpfe links, „Abbrechen“ links, Hauptknopf immer rechts in Grün</li>
 *   <li>Esc schließt, Rücktaste geht eine Ebene zurück (außer beim Tippen)</li>
 * </ul>
 */
public abstract class Window extends Screen {
    public enum Size {
        S(320), M(480), L(600);
        final int w;

        Size(int w) {
            this.w = w;
        }
    }

    public static final int HEADER = 24, PAD = 10, FOOTER = 30, BTN_H = 18, GAP = 4;

    protected final Screen parent;
    protected long openedAt = System.currentTimeMillis();
    protected int left, top, panelW, panelH;
    private final List<FlatButton> footLeft = new ArrayList<>();
    private FlatButton footMain;
    private FlatButton backBtn;

    protected Window(Screen parent, Component title) {
        super(title);
        this.parent = parent;
    }

    /** Eltern-Fenster für ein neues Fenster: ersetzt ein offenes Fenster derselben Art, statt sich zu stapeln. */
    static Screen host(Class<? extends Window> kind) {
        Screen cur = Minecraft.getInstance().screen;
        if (cur != null && kind.isInstance(cur)) {
            return ((Window) cur).parent;
        }
        return cur instanceof Window w && !(cur instanceof MenuScreen) ? w : cur;
    }

    /** Befehl ausführen: im Menü mit Antwort im Menü, sonst normal. Das Fenster bleibt offen. */
    protected void command(String cmd) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.connection.sendCommand(cmd);
        }
    }

    // ---- Einstellungen der Unterklassen -------------------------------------------------------

    protected abstract Size size();

    /** Gewünschte Höhe des Fensters (wird an den Bildschirm angepasst). */
    protected int wantHeight() {
        return 300;
    }

    /** Symbol vor dem Titel. */
    protected String icon() {
        return "✦";
    }

    /** Grauer Pfad hinter dem Titel, z. B. „Einstellungen › Anzeige“. Leer = keiner. */
    protected String path() {
        return "";
    }

    /** true = Unterseite: ‹ im Kopf, Rücktaste ruft {@link #back()}. */
    protected boolean hasBack() {
        return false;
    }

    /** Eine Ebene zurück. Standard: Fenster schließen. */
    protected void back() {
        onClose();
    }

    /** Hintergrund abdunkeln? (HUD-Einstellungen: nein, damit das HUD sichtbar bleibt) */
    protected boolean dimBackground() {
        return true;
    }

    /** Breite einer Seitenleiste links (0 = keine). */
    protected int sidebarWidth() {
        return 0;
    }

    /** Titel im Kopf. */
    protected String headerTitle() {
        return this.title.getString();
    }

    /** Über dem offenen Menü liegen (Menü bleibt dahinter sichtbar)? */
    protected boolean overParent() {
        return parent instanceof MenuScreen;
    }

    /** Fußleiste anzeigen? */
    protected boolean hasFooter() {
        return true;
    }

    protected int accent() {
        return Theme.accent(0xE0A54A);
    }

    /** Hier die eigenen Knöpfe anlegen ({@link #left}, {@link #top}, {@link #bodyTop()} … sind gesetzt). */
    protected abstract void build();

    /** Inhalt hinter den Knöpfen zeichnen. */
    protected void renderBody(GuiGraphics g, int mx, int my, float pt) {
    }

    /** Inhalt über den Knöpfen zeichnen (z. B. Hinweise). */
    protected void renderOver(GuiGraphics g, int mx, int my, float pt) {
    }

    // ---- Maße ----------------------------------------------------------------------------------

    public int bodyTop() {
        return top + HEADER + 6;
    }

    public int bodyBottom() {
        return top + panelH - (hasFooter() ? FOOTER + 2 : 8);
    }

    public int bodyLeft() {
        return left + PAD + sidebarWidth();
    }

    public int bodyWidth() {
        return panelW - 2 * PAD - sidebarWidth();
    }

    /** Fenstergröße wählen, ohne {@link #init()} – für Unterklassen, die die Höhe vorher kennen müssen. */
    protected void layout() {
        int maxW = Math.max(200, this.width - 16);
        panelW = Math.min(size().w, maxW);
        panelH = Math.max(120, Math.min(wantHeight(), this.height - 16));
        left = (this.width - panelW) / 2;
        top = (this.height - panelH) / 2;
    }

    @Override
    protected final void init() {
        layout();
        footLeft.clear();
        footMain = null;
        int acc = accent();
        addRenderableWidget(new FlatButton(left + panelW - 22, top + 4, 16, 16, Component.literal("✕"), ItemStack.EMPTY,
                FlatButton.Style.ICON, acc, this::onClose).tip(Lang.tr("citybuildmenu.win.close")));
        backBtn = null;
        if (hasBack()) {
            backBtn = addRenderableWidget(new FlatButton(left + 6, top + 5, 14, 14, Component.literal("‹"), ItemStack.EMPTY,
                    FlatButton.Style.ICON, acc, this::back).tip(Lang.tr("citybuildmenu.win.back")));
        }
        build();
        layoutFooter();
    }

    // ---- Fußleiste -----------------------------------------------------------------------------

    /** Nebenknopf links in der Fußleiste. */
    protected FlatButton footButton(String label, ItemStack icon, Runnable action) {
        FlatButton b = addRenderableWidget(new FlatButton(0, 0, 10, BTN_H, Component.literal(label), icon,
                FlatButton.Style.ACTION, accent(), action));
        footLeft.add(b);
        return b;
    }

    /** „Abbrechen“ (links). */
    protected FlatButton footCancel(Runnable action) {
        return footButton(Lang.tr("citybuildmenu.win.cancel"), ItemStack.EMPTY, action);
    }

    /** Hauptknopf: immer rechts, grün. */
    protected FlatButton footMain(String label, Runnable action) {
        footMain = addRenderableWidget(new FlatButton(0, 0, 10, BTN_H, Component.literal("§a" + label), ItemStack.EMPTY,
                FlatButton.Style.ACTION, accent(), action));
        return footMain;
    }

    private void layoutFooter() {
        if (!hasFooter()) {
            return;
        }
        int y = top + panelH - FOOTER + 6;
        int avail = panelW - 2 * PAD - sidebarWidth();
        int n = footLeft.size() + (footMain != null ? 1 : 0);
        if (n == 0) {
            return;
        }
        int mainW = footMain == null ? 0 : Math.min(140, Math.max(80, this.font.width(footMain.getMessage()) + 24));
        int restW = avail - (footMain == null ? 0 : mainW + GAP * 3);
        int each = footLeft.isEmpty() ? 0 : Math.min(130, (restW - GAP * (footLeft.size() - 1)) / footLeft.size());
        int x = left + PAD + sidebarWidth();
        for (FlatButton b : footLeft) {
            b.setX(x);
            b.setY(y);
            b.setWidth(each);
            x += each + GAP;
        }
        if (footMain != null) {
            footMain.setX(left + panelW - PAD - mainW);
            footMain.setY(y);
            footMain.setWidth(mainW);
        }
    }

    // ---- Zeichnen ------------------------------------------------------------------------------

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        // in render()
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        boolean over = overParent() && parent != null;
        if (over) {
            parent.render(g, -1, -1, pt);
            g.pose().pushPose();
            g.pose().translate(0, 0, 300);
            g.fill(0, 0, this.width, this.height, 0x88000000);
        } else if (dimBackground()) {
            super.renderBackground(g, mx, my, pt);
        }
        Theme t = Theme.c();
        Ui.begin(g, openedAt, this.width / 2, this.height / 2);
        Ui.panel(g, left, top, panelW, panelH, HEADER, sidebarWidth(), t, accent());
        if (hasFooter()) {
            int fy = top + panelH - FOOTER;
            g.fill(left + Math.max(6, sidebarWidth()), fy, left + panelW - 6, fy + 1, Ui.fade(t.border, 0.5f));
        }
        renderHeader(g, t);
        renderBody(g, mx, my, pt);
        super.render(g, mx, my, pt);
        renderOver(g, mx, my, pt);
        Ui.end(g);
        renderTips(g, mx, my);
        if (over) {
            g.pose().popPose();
        }
    }

    @Override
    public void resize(Minecraft mc, int w, int h) {
        if (overParent() && parent != null) {
            parent.resize(mc, w, h);
        }
        super.resize(mc, w, h);
    }

    private void renderHeader(GuiGraphics g, Theme t) {
        int x = left + (hasBack() ? 24 : 8);
        String head = icon() + " " + headerTitle();
        int maxW = panelW - (x - left) - 30;
        String p = path();
        if (!p.isEmpty()) {
            int hw = this.font.width(head);
            String crumb = WinView.fit(this.font, p + " ›", Math.max(0, maxW - hw - 6));
            if (!crumb.isEmpty() && hw + 30 < maxW) {
                g.drawString(this.font, Theme.adapt("§7" + crumb), x, top + 8, t.muted, false);
                x += this.font.width(crumb) + 4;
                maxW -= this.font.width(crumb) + 4;
            }
        }
        g.drawString(this.font, WinView.fit(this.font, Theme.adapt(head), maxW), x, top + 8, t.tabSelected, !t.light);
    }

    private void renderTips(GuiGraphics g, int mx, int my) {
        for (GuiEventListener child : children()) {
            if (child instanceof FlatButton fb && fb.isHovered() && fb.tipText() != null && !fb.tipText().isBlank()) {
                List<Component> lines = new ArrayList<>();
                for (String line : fb.tipText().split("\n")) {
                    lines.add(Component.literal(Theme.adapt(line)));
                }
                Ui.tooltip(g, this.font, lines, mx, my, accent());
                return;
            }
        }
    }

    // ---- Tasten --------------------------------------------------------------------------------

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        boolean typing = getFocused() instanceof EditBox || getFocused() instanceof MultiLineEditBox;
        if (key == 259 && hasBack() && !typing) {
            back();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
