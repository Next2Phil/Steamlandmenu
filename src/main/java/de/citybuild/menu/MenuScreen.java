package de.citybuild.menu;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;


import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Das Menüfenster im flachen Design: Kopfzeile, Seitenleiste, Inhalt mit Text und Buttons.
 * Mit "sections" in der Konfiguration ist die Seitenleiste aufklappbar: Hauptpunkt anklicken = Übersicht mit
 * seinen Unterseiten (als Karten mit Live-Werten), darunter klappen die Unterseiten auf.
 * Tab-Typ "players" zeigt die Online-Spieler zum Auswählen (Platzhalter %player% in Buttons).
 */
public class MenuScreen extends Screen {
    private static final int HEADER_H = 30;
    private static final int SIDEBAR_FULL = 134, SIDEBAR_COMPACT = 112;
    private static final int BTN_H = 20;
    private static final int BTN_GAP = 4;
    /** Karten und Knöpfe mit Erklärung: mindestens und höchstens so hoch. */
    private static final int CARD_H = 30, CARD_MAX = 46, CARD_MIN = 24;


    private static int lastTab = 0;
    private static String selectedPlayer = null;

    private final MenuConfig config;
    private final int accent;
    private final List<MenuConfig.Tab> tabs = new ArrayList<>();
    private final List<ItemStack> tabIcons = new ArrayList<>();
    private final List<ResourceLocation> tabTex = new ArrayList<>();
    /** Pro Tab: Index des Hauptpunkts (-1 = keiner) und ob er selbst in der Seitenleiste ganz oben steht. */
    private final List<Integer> tabSection = new ArrayList<>();
    private final List<Boolean> tabTopLevel = new ArrayList<>();
    private final List<MenuConfig.Section> sectionList = new ArrayList<>();
    private boolean sectionMode;
    /** Y-Position jeder sichtbaren Zeile der Seitenleiste (Tab-Index → y). */
    private final java.util.Map<Integer, Integer> rowY = new java.util.HashMap<>();
    private final List<Integer> sideRows = new ArrayList<>();
    private EditBox menuSearch;
    private static String searchQuery = "";
    private int currentTab;
    private int scroll;
    private int buttonPage;
    /** Geöffneter Unterordner (type=group) – null = Tab-Ebene. */
    private MenuConfig.Btn openGroup;
    private FlatButton backButton;

    private int left, top, panelW, panelH;
    private int contentX, contentW;
    private int textY, textH;
    private int listY, listH;
    private List<FormattedCharSequence> lines = new ArrayList<>();

    // Spieler-Tab
    private final List<PlayerInfo> players = new ArrayList<>();
    private int playerCols = 3;
    private int playerScroll;

    // Animation
    private long openedAt = System.currentTimeMillis();
    private boolean firstInit = true;
    private boolean animateContent = true;
    private long tabChangedAt = System.currentTimeMillis();
    private int tabTop, tabStep;
    private static float barY = -1;
    private float scrollAnim;
    private long lastFrame;

    // Server-Fenster (Shop, Auktionshaus, Briefkasten …) erscheinen hier im Inhaltsbereich
    private WinView win;
    /** Antwort eines Befehls (statt im Chat) und solange Chat-Nachrichten "eingesammelt" werden. */
    private ReplyView reply;
    private int badgeX, badgeW;
    private boolean badgeHover;
    private long captureUntil;
    private net.minecraft.world.phys.Vec3 capturePos;
    private net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> captureDim;
    private EditBox winSearch;
    /** Linker Rand des Jahreszeiten-Hinweises unter dem Fenster, damit die Fußzeile ihm ausweicht. */
    private int hintX = Integer.MAX_VALUE;
    private long closeAt;
    private static long lastClosedAt;
    private static String lastClosedTab = "";

    public MenuScreen(MenuConfig config, String openTab) {
        super(Component.literal(color(config.title)));
        this.config = config;
        this.accent = Theme.accent(config.accent());
        searchQuery = ""; // eine alte Suche soll beim nächsten Öffnen nicht mehr dastehen
        barY = -1; // die Markierung steht sofort an der richtigen Stelle und gleitet nur beim Wechseln
        Minecraft mc = Minecraft.getInstance();
        boolean admin = isAdmin();
        boolean team = admin || isTeam();
        List<MenuConfig.Tab> visible = new ArrayList<>();
        this.simple = simpleActive() && !config.simpleTabs.isEmpty() && fitsSimple(config, openTab);
        for (MenuConfig.Tab tab : simple ? config.simpleTabs : config.tabs) {
            if ((!tab.adminOnly || admin) && (!tab.teamOnly || team)) {
                visible.add(tab);
            }
        }
        sectionMode = !simple && config.sections != null && !config.sections.isEmpty();
        if (sectionMode) {
            // Reihenfolge wie in der Konfiguration: ein Hauptpunkt erscheint dort, wo sein erster Tab steht.
            java.util.Set<String> done = new java.util.HashSet<>();
            for (MenuConfig.Tab tab : visible) {
                if (tab.section == null || tab.section.isBlank()) {
                    addTab(tab, -1, true); // ohne Hauptpunkt: steht für sich
                    continue;
                }
                if (!done.add(tab.section)) {
                    continue;
                }
                MenuConfig.Section sec = null;
                for (MenuConfig.Section s : config.sections) {
                    if (s.name.equals(tab.section)) {
                        sec = s;
                        break;
                    }
                }
                if (sec == null || (sec.adminOnly && !admin) || (sec.teamOnly && !team)) {
                    continue;
                }
                int si = sectionList.size();
                sectionList.add(sec);
                MenuConfig.Tab overview = new MenuConfig.Tab();
                overview.name = sec.name;
                overview.icon = sec.icon;
                overview.item = sec.item;
                overview.type = "overview";
                overview.title = sec.title.isBlank() ? sec.name : sec.title;
                overview.text = sec.text;
                addTab(overview, si, true);
                for (MenuConfig.Tab child : visible) {
                    if (sec.name.equals(child.section)) {
                        addTab(child, si, false);
                    }
                }
            }
        } else {
            for (MenuConfig.Tab tab : visible) {
                addTab(tab, -1, true);
            }
        }
        if (tabs.isEmpty()) {
            MenuConfig.Tab info = new MenuConfig.Tab();
            info.name = "Info";
            info.title = "Info";
            info.text.add(Lang.tr("citybuildmenu.notabs"));
            addTab(info, -1, true);
        }
        int wanted = indexOf(openTab);
        this.currentTab = wanted >= 0 ? wanted : Math.min(lastTab, tabs.size() - 1);
    }

    /** Zeigt dieser Bildschirm das einfache Menü? */
    private final boolean simple;

    /** Kompaktansicht: kleineres Fenster, niedrige Knöpfe, Erklärungen nur beim Drüberfahren. */
    private static boolean compact() {
        return Theme.settings().compactMenu;
    }

    private static int sideW() {
        return compact() ? SIDEBAR_COMPACT : SIDEBAR_FULL;
    }

    /** Einfaches Menü: selbst gewählt oder (auto) vom Server für neue Spieler vorgeschlagen. */
    static boolean simpleActive() {
        String mode = Theme.settings().simpleMenu;
        return "an".equals(mode) || !"aus".equals(mode) && perk("neu");
    }

    /** Wird eine Seite verlangt, die es nur im vollen Menü gibt, öffnet sich das volle Menü. */
    private static boolean fitsSimple(MenuConfig config, String openTab) {
        if (openTab == null || openTab.isBlank() || openTab.equals(config.firstJoinTab)) {
            return true;
        }
        for (MenuConfig.Tab t : config.simpleTabs) {
            if (strip(t.name).equalsIgnoreCase(strip(openTab))) {
                return true;
            }
        }
        return false;
    }

    private void addTab(MenuConfig.Tab tab, int section, boolean topLevel) {
        tabs.add(tab);
        tabIcons.add(itemOf(tab.item != null && !tab.item.isBlank() ? tab.item : tab.icon));
        tabTex.add(texOf(tab.icon));
        tabSection.add(section);
        tabTopLevel.add(topLevel);
    }

    private boolean isOverview(int index) {
        return "overview".equals(tabs.get(index).type);
    }

    /** Zeilen der Seitenleiste: alle Hauptpunkte, dazu die Unterseiten des geöffneten Hauptpunkts. */
    private void computeSideRows() {
        sideRows.clear();
        int open = tabSection.get(currentTab);
        for (int i = 0; i < tabs.size(); i++) {
            if (tabTopLevel.get(i) || (open >= 0 && tabSection.get(i) == open)) {
                sideRows.add(i);
            }
        }
    }

    /** Server-Werte sind angekommen: Übersicht und Markierungen neu zeichnen. */
    void liveUpdated() {
        if (win == null && reply == null) {
            animateContent = false;
            rebuildWidgets();
        }
    }

    /** Passendes Design zur Jahreszeit: Saison-Schlüssel (z. B. "2026-winter") und Design-Name. */
    static String[] season() {
        java.time.LocalDate d = java.time.LocalDate.now();
        int m = d.getMonthValue();
        int y = m <= 2 ? d.getYear() - 1 : d.getYear();
        if (m == 12 || m <= 2) {
            return new String[]{y + "-winter", "winternacht", "❄"};
        }
        if (m <= 5) {
            return new String[]{y + "-fruehling", "kirschbluete", "✿"};
        }
        if (m <= 8) {
            return new String[]{y + "-sommer", "tiefsee", "≈"};
        }
        return new String[]{y + "-herbst", "glut", "✹"};
    }

    /** Einmal pro Jahreszeit ein kleiner Tipp rechts unter dem Fenster – nur, wenn das Design freigeschaltet ist. */
    private void seasonHint() {
        hintX = Integer.MAX_VALUE;
        String[] sn = season();
        Theme.Settings st = Theme.settings();
        if (sn[0].equals(st.seasonHint) || sn[1].equals(st.theme) || !Theme.unlocked(sn[1])) {
            return;
        }
        String name = Lang.tr("citybuildmenu.theme." + sn[1]);
        String label = sn[2] + " " + name + "?";
        int w = this.font.width(label) + 12;
        int x = left + panelW - w - 14, y = top + panelH + 2; // oben ist kein Platz: dort stehen Suche, Glocke und Online-Zahl
        hintX = x;
        FlatButton tryIt = new FlatButton(x, y, w, 13, Component.literal("§e" + label), ItemStack.EMPTY,
                FlatButton.Style.ACTION, accent, () -> {
            st.seasonHint = sn[0];
            Theme.set(sn[1]);
            rebuildWidgets();
        });
        tryIt.tip(Lang.tr("citybuildmenu.season.tip", name));
        addRenderableWidget(tryIt);
        FlatButton no = new FlatButton(x + w + 1, y, 12, 13, Component.literal("§7×"), ItemStack.EMPTY,
                FlatButton.Style.ICON, accent, () -> {
            st.seasonHint = sn[0];
            Theme.save();
            rebuildWidgets();
        });
        no.tip(Lang.tr("citybuildmenu.season.no"));
        addRenderableWidget(no);
    }

    /** Zeilen der Seitenleiste, wenn der größte Hauptpunkt offen ist. So springt die Fenstergröße nicht beim Wechseln. */
    private int maxSideRows() {
        int heads = 0;
        java.util.Map<Integer, Integer> children = new java.util.HashMap<>();
        for (int i = 0; i < tabs.size(); i++) {
            if (tabTopLevel.get(i)) {
                heads++;
            } else {
                children.merge(tabSection.get(i), 1, Integer::sum);
            }
        }
        return heads + children.values().stream().mapToInt(n -> n).max().orElse(0);
    }

    // Aufbau
    @Override
    protected void init() {
        backButton = null;
        if (win != null && win.id < 0) {
            win = null; // Server hat es inzwischen vergessen (z. B. nach einem Eingabefenster)
        }
        boolean big = win != null || reply != null;
        boolean compact = compact();
        panelW = Math.min(big ? compact ? 540 : 608 : compact ? 430 : 528, this.width - 20);
        panelH = Math.min(big ? compact ? 300 : 330 : compact ? 252 : 300, this.height - 24);
        panelH = Math.min(Math.max(panelH, HEADER_H + 14 + maxSideRows() * 12), this.height - 24); // alle Punkte der Leiste müssen hineinpassen
        left = (this.width - panelW) / 2;
        top = (this.height - panelH) / 2 - 4;

        // Seitenleiste
        if (firstInit) {
            Live.request();
            if (!Theme.settings().tourDone && win == null && reply == null && tourStep == -1) {
                tourStep = 0; // Einführungs-Tour beim allerersten Öffnen
            }
        }
        computeSideRows();
        rowY.clear();
        tabTop = top + HEADER_H + 6;
        int tabH = Math.max(12, Math.min(20, (panelH - HEADER_H - 12) / Math.max(1, sideRows.size())));
        tabStep = tabH;
        int openSection = tabSection.get(currentTab);
        int keyNo = 0;
        for (int row = 0; row < sideRows.size(); row++) {
            final int index = sideRows.get(row);
            boolean child = !tabTopLevel.get(index);
            int y = tabTop + row * tabH;
            rowY.put(index, y);
            int indent = child ? 12 : 0;
            FlatButton tabButton = new FlatButton(left + 4 + indent, y, sideW() - 8 - indent, tabH - 1,
                    Component.literal(color(tabs.get(index).name)), child && !Icons.items() ? ItemStack.EMPTY : tabIcons.get(index), FlatButton.Style.TAB, accent,
                    () -> selectTab(index)).selected(index == currentTab).externalBar().texture(tabTex.get(index));
            int sec = tabSection.get(index);
            if (!child && sec >= 0) {
                tabButton.chevron(sec == openSection);
                tabButton.badge(Live.get(sectionList.get(sec).badge));
            }
            if (firstInit) {
                tabButton.appear(40 + row * 14);
            }
            if (!child && keyNo < 9) {
                tabButton.tip(Lang.tr("citybuildmenu.tab.key", ++keyNo));
            }
            addRenderableWidget(tabButton);
        }

        // Schließen
        FlatButton close = new FlatButton(left + panelW - 24, top + 7, 16, 16, Component.literal("✕"),
                ItemStack.EMPTY, FlatButton.Style.ICON, accent, this::onClose);
        close.tip(Lang.tr("citybuildmenu.close"));
        addRenderableWidget(close);
        if (sectionMode && win == null && reply == null) {
            int sw = Math.min(110, panelW / 5);
            String keep = menuSearch != null ? menuSearch.getValue() : searchQuery;
            menuSearch = new EditBox(this.font, left + panelW - 34 - sw - 150, top + 8, sw, 14, Component.literal(Lang.tr("citybuildmenu.search")));
            Ui.hint(menuSearch, "§7", "⌕ " + Lang.tr("citybuildmenu.search.menu"));
            menuSearch.setMaxLength(40);
            menuSearch.setValue(keep);
            menuSearch.setResponder(v -> {
                if (!v.trim().equalsIgnoreCase(searchQuery)) {
                    searchQuery = v.trim();
                    buttonPage = 0;
                    animateContent = false;
                    rebuildWidgets();
                }
            });
            addRenderableWidget(menuSearch);
        } else {
            menuSearch = null;
        }

        contentX = left + sideW() + 12;
        contentW = panelW - sideW() - 24;
        if (win == null) {
            seasonHint();
        }
        if (win == null && reply != null) {
            initReply();
            firstInit = false;
            animateContent = true;
            return;
        }
        if (win != null) {
            initWindow();
            firstInit = false;
            animateContent = true;
            return;
        }

        // Inhalt
        btnOf.clear();
        favLabelY = -1;
        MenuConfig.Tab tab = tabs.get(currentTab);
        List<MenuConfig.Btn> list = new ArrayList<>();
        boolean searching = sectionMode && !searchQuery.isBlank();
        if (searching) {
            list.addAll(searchResults(searchQuery));
        } else if (openGroup != null) {
            list.addAll(openGroup.buttons);
        } else {
            list.addAll(tab.buttons);
        }
        contentX = left + sideW() + 12;
        contentW = panelW - sideW() - 24;
        backButton = null;
        if (!searching && (openGroup != null || overviewOf(currentTab) != currentTab && overviewOf(currentTab) >= 0)) {
            addRenderableWidget(sharedBack(this::goBack));
        }
        if (!searching && openGroup == null && "overview".equals(tab.type)) {
            initOverview(tab);
            return;
        }
        // Text zuerst: Die Knöpfe folgen direkt darunter
        List<String> textSrc = tab.text;
        if (searching) {
            textSrc = List.of(Lang.tr("citybuildmenu.search.hits", list.size(), searchQuery));
        } else if (openGroup != null) {
            textSrc = new ArrayList<>();
            textSrc.add("&6&l" + openGroup.label.replaceAll("&[0-9a-fk-or]", ""));
            if (!openGroup.text.isEmpty()) {
                textSrc.addAll(openGroup.text);
            } else if (!openGroup.tooltip.isBlank()) {
                textSrc.add(openGroup.tooltip);
            }
        }
        textY = top + HEADER_H + 30;
        lines = splitText(textSrc);
        boolean playerTab = "players".equalsIgnoreCase(tab.type);
        int bottom = top + panelH - 10;
        int afterText = textY + lines.size() * (this.font.lineHeight + 2) + 8;
        int room = playerTab ? 0 : bottom - afterText;
        int cols = contentW >= 280 ? 3 : 2;
        int btnH = BTN_H;
        long explained = list.stream().filter(b -> !b.tooltip.isBlank()).count();
        int wideRows = (list.size() + 1) / 2;
        if ((!compact() || searching) && contentW >= 280 && !list.isEmpty() && explained * 2 >= list.size() && wideRows * (CARD_MIN + BTN_GAP) - BTN_GAP <= room) {
            cols = 2; // genug Platz: breite Knöpfe mit Erklärung
            btnH = Math.min(CARD_MAX - 6, room / wideRows - BTN_GAP);
        }
        int bw = (contentW - (cols - 1) * BTN_GAP) / cols;
        int perPage = cols * Math.max(4, (room + BTN_GAP) / (btnH + BTN_GAP));
        boolean paged = list.size() > perPage;
        int onPage = paged ? perPage - 1 : perPage;
        int pages = paged ? (list.size() + onPage - 1) / onPage : 1;
        if (buttonPage >= pages) {
            buttonPage = 0;
        }
        int first = buttonPage * onPage;
        int count = Math.min(list.size() - first, onPage);
        int slots = paged ? perPage : count;
        int rows = (slots + cols - 1) / cols;
        int buttonsTop = bottom - rows * (btnH + BTN_GAP) + BTN_GAP;
        if (!playerTab) {
            buttonsTop = Math.min(buttonsTop, afterText);
        }
        if (paged) {
            int x = contentX + ((perPage - 1) % cols) * (bw + BTN_GAP);
            int y = buttonsTop + ((perPage - 1) / cols) * (btnH + BTN_GAP);
            FlatButton more = new FlatButton(x, y, bw, btnH, Component.literal(Lang.tr("citybuildmenu.more", buttonPage + 1, pages)),
                    new ItemStack(net.minecraft.world.item.Items.ARROW), FlatButton.Style.ACTION, accent, () -> {
                        buttonPage = (buttonPage + 1) % pages;
                        rebuildWidgets();
                    });
            if (animateContent) {
                more.appear((firstInit ? 120 : 0) + (perPage - 1) * 22);
            }
            more.tip(Lang.tr("citybuildmenu.more.tooltip"));
            addRenderableWidget(more);
        }

        CommandDispatcher<SharedSuggestionProvider> commands = commandTree();
        for (int i = 0; i < count; i++) {
            MenuConfig.Btn btn = list.get(first + i);
            int x = contentX + (i % cols) * (bw + BTN_GAP);
            int y = buttonsTop + (i / cols) * (btnH + BTN_GAP);
            boolean group = "group".equalsIgnoreCase(btn.type);
            FlatButton fb = new FlatButton(x, y, bw, btnH, Component.literal((isFavorite(btn) ? "§e★ §r" : "") + color(btn.label)), itemOf(btn.icon),
                    FlatButton.Style.ACTION, accent, () -> runAction(btn)).folder(group).tint(searching ? 0 : sectionColor(currentTab))
                    .texture(Icons.action(btn));
            if (!group) {
                btnOf.put(fb, btn);
            }
            fb.sub(btn.tooltip.isBlank() && isCommand(btn) ? "/" + fill(stripSlash(btn.value)) : colorRaw(btn.tooltip).replace('\n', ' '));
            if (animateContent) {
                fb.appear((firstInit ? 120 : 0) + i * 22);
            }
            if (group) {
                fb.tip(colorRaw(btn.tooltip), "§8" + Lang.tr("citybuildmenu.group", btn.buttons.size()));
                addRenderableWidget(fb);
                continue;
            }
            String problem = problemWith(btn, commands);
            if (problem == null && "theme".equalsIgnoreCase(btn.type) && Theme.isTheme(btn.value) && !Theme.unlocked(btn.value)) {
                problem = Lang.tr("team".equals(Theme.tierOf(btn.value)) ? "citybuildmenu.locked.team" : "citybuildmenu.locked.supporter");
            }
            if (problem == null && "theme".equalsIgnoreCase(btn.type) && btn.value.toLowerCase(Locale.ROOT).startsWith("icons:")
                    && !Icons.allowed(btn.value.substring(6).toLowerCase(Locale.ROOT))) {
                problem = Lang.tr("citybuildmenu.locked.supporter");
            }
            if ("theme".equalsIgnoreCase(btn.type) && btn.value.equalsIgnoreCase("icons:" + Icons.style())) {
                fb.selected(true);
            }
            if (problem != null) {
                fb.active = false;
                fb.tip(problem);
            } else {
                fb.tip(colorRaw(btn.tooltip), (isCommand(btn) ? "§8/" + fill(stripSlash(btn.value)) + "\n" : "")
                        + "§8" + Lang.tr(isFavorite(btn) ? "citybuildmenu.fav.unpin" : "citybuildmenu.fav.pin"));
            }
            addRenderableWidget(fb);
        }

        winSearch = null;
        int contentBottom = (count > 0 ? buttonsTop : top + panelH - 8) - 8;
        if (playerTab) {
            int lineH = this.font.lineHeight + 2;
            int textLines = Math.min(lines.size(), Math.max(3, (contentBottom - textY - 3 * BTN_H) / lineH)); // Platz für drei Reihen Spieler lassen
            textH = textLines * lineH;
            listY = textY + textH + (textLines > 0 ? 6 : 0);
            listH = Math.max(BTN_H, contentBottom - listY);
            buildPlayerList();
        } else {
            textH = Math.max(10, contentBottom - textY);
        }
        clampScroll();
        if (animateContent) {
            scrollAnim = scroll;
        }
        firstInit = false;
        animateContent = true;
    }

    private List<FormattedCharSequence> splitText(List<String> src) {
        List<FormattedCharSequence> out = new ArrayList<>();
        for (String raw : src) {
            if (raw == null || raw.isEmpty()) {
                out.add(FormattedCharSequence.EMPTY);
            } else {
                out.addAll(this.font.split(Component.literal(color(raw)), contentW - 6));
            }
        }
        return out;
    }

    /** Übersicht eines Hauptpunkts: kurzer Text, darunter je Unterseite eine Karte mit Erklärung oder Live-Wert. */
    private void initOverview(MenuConfig.Tab overview) {
        int section = tabSection.get(currentTab);
        List<Integer> children = new ArrayList<>();
        for (int i = 0; i < tabs.size(); i++) {
            if (!tabTopLevel.get(i) && tabSection.get(i) == section) {
                children.add(i);
            }
        }
        boolean isStart = section == tabSection.get(0);
        if (isStart) {
            // eigene Reihenfolge, ausgeblendete Kacheln weg (außer beim Anordnen)
            List<String> order = Theme.settings().startOrder;
            children.sort(java.util.Comparator.comparingInt(i -> {
                int p = order.indexOf(strip(tabs.get(i).name));
                return p < 0 ? 1000 + i : p;
            }));
            if (!arranging) {
                children.removeIf(i -> Theme.settings().startHidden.contains(strip(tabs.get(i).name)));
            }
            FlatButton arr = new FlatButton(contentX + contentW - 16, top + HEADER_H + 8, 16, 14, Component.literal(arranging ? "§a✔" : "✎"),
                    ItemStack.EMPTY, FlatButton.Style.ICON, accent, () -> {
                arranging = !arranging;
                animateContent = false;
                rebuildWidgets();
            }).tip(Lang.tr(arranging ? "citybuildmenu.start.done" : "citybuildmenu.start.arrange"));
            addRenderableWidget(arr);
        }
        int cols = contentW >= 300 ? 2 : 1;
        int cw = (contentW - (cols - 1) * BTN_GAP) / cols;
        int rows = Math.max(1, (children.size() + cols - 1) / cols);
        textY = top + HEADER_H + 30;
        lines = splitText(compact() && overview.text.size() > 1 ? overview.text.subList(0, 1) : overview.text);
        List<MenuConfig.Btn> favs = isStart ? favorites() : List.of();
        int fc = contentW >= 280 ? 3 : 2;
        int frows = (favs.size() + fc - 1) / fc;
        int favSpace = favs.isEmpty() ? 0 : 6 + frows * (BTN_H + BTN_GAP) + 13;
        int bottom = top + panelH - 10;
        int afterText = textY + lines.size() * (this.font.lineHeight + 2) + 8 + favSpace;
        // Karten direkt unter dem Text und so hoch, dass auch die Erklärung hineinpasst
        int cardH = compact() ? CARD_MIN : Math.max(CARD_H, Math.min(CARD_MAX, (bottom - afterText + BTN_GAP) / rows - BTN_GAP));
        int cardsTop = Math.min(afterText, bottom - rows * (cardH + BTN_GAP) + BTN_GAP);
        // Favoriten oben auf der Start-Seite
        favLabelY = -1;
        int textBottom = cardsTop;
        if (!favs.isEmpty()) {
            int fw = (contentW - (fc - 1) * BTN_GAP) / fc;
            int favTop = cardsTop - 6 - frows * (BTN_H + BTN_GAP);
            favLabelY = favTop - 11;
            textBottom = favLabelY - 2;
            for (int n = 0; n < favs.size(); n++) {
                MenuConfig.Btn b = favs.get(n);
                FlatButton fb = new FlatButton(contentX + (n % fc) * (fw + BTN_GAP), favTop + (n / fc) * (BTN_H + BTN_GAP), fw, BTN_H,
                        Component.literal(color(b.label)), itemOf(b.icon), FlatButton.Style.ACTION, accent, () -> runAction(b))
                        .texture(Icons.action(b)).tip("§8" + Lang.tr("citybuildmenu.fav.unpin"));
                btnOf.put(fb, b);
                if (animateContent) {
                    fb.appear((firstInit ? 120 : 0) + n * 22);
                }
                addRenderableWidget(fb);
            }
        }
        for (int n = 0; n < children.size(); n++) {
            int index = children.get(n);
            MenuConfig.Tab child = tabs.get(index);
            int x = contentX + (n % cols) * (cw + BTN_GAP);
            int y = cardsTop + (n / cols) * (cardH + BTN_GAP);
            String live = Live.get(child.live);
            boolean hidden = isStart && Theme.settings().startHidden.contains(strip(child.name));
            int cardW = isStart && arranging ? cw - 54 : cw;
            FlatButton card = new FlatButton(x, y, cardW, cardH, Component.literal((hidden ? "§8" : "") + color(child.name)), tabIcons.get(index),
                    FlatButton.Style.ACTION, accent, () -> selectTab(index)).folder(true)
                    .sub(live.isBlank() ? colorRaw(child.desc) : live).detail(live.isBlank() ? "" : colorRaw(child.desc)).texture(tabTex.get(index)).tint(sectionColor(currentTab));
            if (isStart && arranging) {
                final int pos = n;
                final List<Integer> all = children;
                addRenderableWidget(new FlatButton(x + cw - 52, y + 7, 16, 16, Component.literal("◀"), ItemStack.EMPTY, FlatButton.Style.ICON, accent,
                        () -> moveStart(all, pos, -1)).tip(Lang.tr("citybuildmenu.start.left")));
                addRenderableWidget(new FlatButton(x + cw - 34, y + 7, 16, 16, Component.literal("▶"), ItemStack.EMPTY, FlatButton.Style.ICON, accent,
                        () -> moveStart(all, pos, 1)).tip(Lang.tr("citybuildmenu.start.right")));
                addRenderableWidget(new FlatButton(x + cw - 16, y + 7, 16, 16, Component.literal(hidden ? "§8◌" : "§a●"), ItemStack.EMPTY,
                        FlatButton.Style.ICON, accent, () -> {
                    String nm = strip(child.name);
                    if (!Theme.settings().startHidden.remove(nm)) {
                        Theme.settings().startHidden.add(nm);
                    }
                    Theme.save();
                    animateContent = false;
                    rebuildWidgets();
                }).tip(Lang.tr(hidden ? "citybuildmenu.start.show" : "citybuildmenu.start.hide")));
            }
            if (!child.desc.isBlank()) {
                card.tip(colorRaw(child.desc), "");
            }
            if (animateContent) {
                card.appear((firstInit ? 120 : 0) + n * 30);
            }
            addRenderableWidget(card);
        }
        winSearch = null;
        textH = Math.max(10, textBottom - 8 - textY);
        clampScroll();
        if (animateContent) {
            scrollAnim = scroll;
        }
        firstInit = false;
        animateContent = true;
    }

    /** Beim Neuaufbau nimmt Minecraft jedem Feld den Fokus. Wer gerade in eine Suche tippt, soll einfach weitertippen können. */
    @Override
    protected void rebuildWidgets() {
        boolean menu = menuSearch != null && menuSearch.isFocused();
        boolean window = winSearch != null && winSearch.isFocused();
        int cursor = menu ? menuSearch.getCursorPosition() : window ? winSearch.getCursorPosition() : 0;
        super.rebuildWidgets();
        EditBox box = menu ? menuSearch : window ? winSearch : null;
        if (box != null) {
            setFocused(box);
            box.setCursorPosition(cursor);
            box.setHighlightPos(cursor);
        }
    }

    /** Nach Design-/Barrierefreiheits-Änderung alles neu aufbauen. */
    void rebuildAll() {
        animateContent = false;
        rebuildWidgets();
    }

    /** Für die Befehls-Palette: alle Einträge {Anzeige, Untertitel, Item, Aktion}. */
    List<Object[]> paletteEntries() {
        List<Object[]> out = new ArrayList<>();
        for (int i = 0; i < tabs.size(); i++) {
            int idx = i;
            out.add(new Object[]{strip(tabs.get(i).name), Lang.tr("citybuildmenu.palette.page"), tabIcons.get(i), (Runnable) () -> selectTab(idx), null});
        }
        for (MenuConfig.Btn b : allButtons()) {
            String sub = colorRaw(b.tooltip).replaceAll("§.", "");
            if (isCommand(b)) {
                sub = "/" + fill(stripSlash(b.value));
            }
            out.add(new Object[]{strip(b.label), sub, itemOf(b.icon), (Runnable) () -> runAction(b), b});
        }
        return out;
    }

    /** Alle Knöpfe dieses Menüs, auch aus Ordnern (ohne die Seite „Spieler online“, die braucht einen Spieler). */
    List<MenuConfig.Btn> allButtons() {
        List<MenuConfig.Btn> all = new ArrayList<>();
        java.util.Set<String> seen = new java.util.HashSet<>();
        boolean admin = isAdmin(), team = admin || isTeam();
        // das einfache Menü zeigt nur wenige Knöpfe, finden und aufs Schnellrad legen kann man trotzdem alle
        for (MenuConfig.Tab t : simple ? config.tabs : tabs) {
            if (!"players".equalsIgnoreCase(t.type) && (!t.adminOnly || admin) && (!t.teamOnly || team)) {
                collect(t.buttons, "", all, seen);
            }
        }
        return all;
    }

    /** Antworten auf eine Frage für die Schnellsuche, im selben Aufbau wie {@link #paletteEntries()}. */
    List<Object[]> faqEntries(String query, int max) {
        List<Object[]> out = new ArrayList<>();
        List<MenuConfig.Btn> known = allButtons();
        for (Faq.Entry e : Faq.find(query, max)) {
            MenuConfig.Btn b = Faq.button(e, known);
            out.add(new Object[]{"? " + e.question(), e.answer(), itemOf(b.icon), (Runnable) () -> runAction(b), null, true});
        }
        return out;
    }

    /** Vom Schnellrad: Knopf ausführen, als wäre er hier angeklickt worden. */
    void quick(MenuConfig.Btn b) {
        tourStep = -2;
        runAction(b);
    }

    static String plain(String label) {
        return strip(label).trim();
    }

    private static boolean arranging;

    /** Kachel auf der Start-Seite verschieben (Reihenfolge wird gespeichert). */
    private void moveStart(List<Integer> shown, int pos, int dir) {
        int to = pos + dir;
        if (to < 0 || to >= shown.size()) {
            return;
        }
        List<String> names = new ArrayList<>();
        for (int i : shown) {
            names.add(strip(tabs.get(i).name));
        }
        java.util.Collections.swap(names, pos, to);
        Theme.settings().startOrder = names;
        Theme.save();
        animateContent = false;
        rebuildWidgets();
    }

    // ---- Favoriten: Rechtsklick auf einen Knopf pinnt ihn an, die Favoriten stehen oben auf „Start“ ----
    private final java.util.Map<FlatButton, MenuConfig.Btn> btnOf = new java.util.HashMap<>();
    private int favLabelY = -1;

    private static String favKey(MenuConfig.Btn b) {
        return b.type + "|" + b.value + "|" + strip(b.label);
    }

    private static boolean isFavorite(MenuConfig.Btn b) {
        return Theme.settings().favorites.contains(favKey(b));
    }

    private void toggleFavorite(MenuConfig.Btn b) {
        java.util.List<String> f = Theme.settings().favorites;
        if (!f.remove(favKey(b))) {
            if (f.size() >= 9) {
                f.remove(0);
            }
            f.add(favKey(b));
        }
        Theme.save();
        Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP, isFavorite(b) ? 1.4f : 0.8f));
        animateContent = false;
        rebuildWidgets();
    }

    /** Angepinnte Knöpfe in gespeicherter Reihenfolge (nur, was es im Menü noch gibt). */
    private List<MenuConfig.Btn> favorites() {
        List<MenuConfig.Btn> all = allButtons();
        List<MenuConfig.Btn> out = new ArrayList<>();
        for (String k : Theme.settings().favorites) {
            for (MenuConfig.Btn b : all) {
                if (favKey(b).equals(k)) {
                    out.add(b);
                    break;
                }
            }
        }
        return out;
    }

    /** Alle Knöpfe aus allen sichtbaren Seiten (auch aus Ordnern), deren Name oder Tooltip den Suchbegriff enthält. */
    private List<MenuConfig.Btn> searchResults(String query) {
        String q = query.toLowerCase(Locale.ROOT);
        List<MenuConfig.Btn> out = new ArrayList<>();
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (MenuConfig.Tab t : tabs) {
            if ("players".equalsIgnoreCase(t.type)) {
                continue; // braucht einen ausgewählten Spieler
            }
            collect(t.buttons, q, out, seen);
        }
        // Antworten auf ganze Fragen stehen vorn, danach Knöpfe, die zu den einzelnen Wörtern passen
        List<MenuConfig.Btn> known = allButtons();
        List<MenuConfig.Btn> answers = new ArrayList<>();
        for (Faq.Entry e : Faq.find(query, out.isEmpty() ? 6 : 4)) {
            answers.add(Faq.button(e, known));
        }
        java.util.Set<String> words = Faq.words(query);
        if (out.isEmpty() && !words.isEmpty()) {
            known.stream().map(b -> java.util.Map.entry(b, Faq.score(words, Faq.words(strip(b.label) + " " + colorRaw(b.tooltip).replaceAll("§.", "")))))
                    .filter(e -> e.getValue() >= Math.max(2, words.size() * 2 - 1))
                    .sorted((a, b) -> b.getValue() - a.getValue()).limit(8).forEach(e -> out.add(e.getKey()));
        }
        out.addAll(0, answers);
        return out.size() > 36 ? out.subList(0, 36) : out;
    }

    private static void collect(List<MenuConfig.Btn> buttons, String q, List<MenuConfig.Btn> out, java.util.Set<String> seen) {
        for (MenuConfig.Btn b : buttons) {
            if ("group".equalsIgnoreCase(b.type)) {
                collect(b.buttons, q, out, seen);
                continue;
            }
            String hay = (strip(b.label) + " " + colorRaw(b.tooltip).replaceAll("§.", "")).toLowerCase(Locale.ROOT);
            if (hay.contains(q) && seen.add(b.type + "|" + b.value)) {
                out.add(b);
            }
        }
    }

    /** Server-Fenster im Inhaltsbereich: Zurück-Knopf, Suche und Info oben in der Kopfzeile. */
    private void initWindow() {
        int areaTop = top + HEADER_H + 28;
        win.layout(contentX, areaTop, contentW - 4, top + panelH - 8 - areaTop, 140);
        addRenderableWidget(sharedBack(this::closeWindow));
        winSearch = null;
        if (!win.searchCmd.isEmpty()) {
            int sw = Math.min(150, panelW / 4);
            winSearch = new EditBox(this.font, left + panelW - 34 - sw - 70, top + 8, sw, 14, Component.literal(win.searchHint));
            Ui.hint(winSearch, "§7", "⌕ " + (win.searchHint.isBlank() ? Lang.tr("citybuildmenu.search") : win.searchHint));
            winSearch.setMaxLength(60);
            addRenderableWidget(winSearch);
        }
    }

    private void initReply() {
        int areaTop = top + HEADER_H + 28;
        reply.layout(this.font, contentX, areaTop, contentW - 4, top + panelH - 8 - areaTop);
        addRenderableWidget(sharedBack(this::closeReply));
        addRenderableWidget(new FlatButton(contentX + contentW - 70, top + HEADER_H + 6, 70, 16,
                Component.literal("⟳ " + Lang.tr("citybuildmenu.reply.again")), ItemStack.EMPTY, FlatButton.Style.ACTION, accent, () -> {
            if (!reply.cmd.isBlank()) {
                runCaptured(reply.cmd);
            }
        }));
    }

    /** Der eine Zurück-Knopf „‹“ links neben der Überschrift – gleich für Seiten, Ordner, Server-Fenster und Antworten. */
    private FlatButton sharedBack(Runnable action) {
        backButton = new FlatButton(contentX, top + HEADER_H + 7, 14, 14, Component.literal("‹"), ItemStack.EMPTY,
                FlatButton.Style.ICON, accent, action);
        backButton.tip(Lang.tr("citybuildmenu.back") + " §8(⌫)");
        return backButton;
    }

    /** Pfad „Hauptpunkt › Seite › “ für die Überschrift (leer auf obersten Seiten). */
    private String crumbPath(boolean includeTab) {
        if (tabs.isEmpty()) {
            return "";
        }
        MenuConfig.Tab tab = tabs.get(currentTab);
        String path = "";
        if (tabSection.get(currentTab) >= 0 && !tabTopLevel.get(currentTab)) {
            path = "§7" + strip(sectionList.get(tabSection.get(currentTab)).name) + " › ";
        }
        if (includeTab) {
            path += "§7" + strip(tab.title.isBlank() ? tab.name : tab.title) + " › ";
        }
        return path;
    }

    private void closeReply() {
        if (reply != null) {
            reply = null;
            captureUntil = 0;
            tabChangedAt = System.currentTimeMillis();
            rebuildWidgets();
        }
    }

    /** Befehl schicken und die Antwort hier im Menü zeigen. */
    void runCaptured(String command) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || command.isBlank()) {
            return;
        }
        startCapture(command);
        if (reply != null) {
            reply = new ReplyView(command);
            rebuildWidgets();
        }
        mc.player.connection.sendCommand(command);
    }

    /** Wie runCaptured, aber ohne die alte Antwort zu leeren (z. B. nach einem Eingabefenster). */
    void sendCaptured(String command) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        startCapture(command);
        mc.player.connection.sendCommand(command);
    }

    private void startCapture(String command) {
        Minecraft mc = Minecraft.getInstance();
        captureUntil = System.currentTimeMillis() + 1800;
        pendingCmd = command;
        if (mc.player != null) {
            capturePos = mc.player.position();
            captureDim = mc.player.level().dimension();
        }
    }

    private String pendingCmd = "";

    /** Vom Chat-Ereignis: gehört diese Nachricht zu einem Menü-Klick? Dann hier zeigen statt im Chat. */
    static boolean capture(Component msg) {
        if (!(Minecraft.getInstance().screen instanceof MenuScreen ms)) {
            return false;
        }
        long now = System.currentTimeMillis();
        if (now > ms.captureUntil || ms.win != null) {
            return false;
        }
        if (ms.reply == null || !ms.reply.cmd.equals(ms.pendingCmd)) {
            ms.reply = new ReplyView(ms.pendingCmd);
            ms.closeAt = 0;
            ms.tabChangedAt = now;
            ms.reply.add(msg);
            ms.rebuildWidgets();
        } else {
            ms.reply.add(msg);
        }
        ms.captureUntil = Math.max(ms.captureUntil, now + 600);
        return true;
    }

    @Override
    public boolean handleComponentClicked(net.minecraft.network.chat.Style style) {
        if (style != null && style.getClickEvent() != null) {
            net.minecraft.network.chat.ClickEvent ce = style.getClickEvent();
            if (ce.getAction() == net.minecraft.network.chat.ClickEvent.Action.RUN_COMMAND) {
                String v = ce.getValue();
                runCaptured(v.startsWith("/") ? v.substring(1) : v);
                return true;
            }
            if (ce.getAction() == net.minecraft.network.chat.ClickEvent.Action.SUGGEST_COMMAND) {
                Minecraft.getInstance().setScreen(new net.minecraft.client.gui.screens.ChatScreen(ce.getValue()));
                return true;
            }
        }
        return super.handleComponentClicked(style);
    }

    /** Neues Server-Fenster (oder neuer Inhalt) – wird im Menü gezeigt statt als eigenes Fenster. */
    public void showWin(WinPayload p) {
        closeAt = 0;
        reply = null;
        captureUntil = 0;
        boolean fresh = win == null || !p.title().equals(win.title);
        if (win == null) {
            win = new WinView(0xE0A54A);
        }
        win.apply(p);
        if (fresh) {
            tabChangedAt = System.currentTimeMillis();
        }
        String typed = winSearch != null ? winSearch.getValue() : "";
        rebuildWidgets();
        if (winSearch != null && !typed.isEmpty()) {
            winSearch.setValue(typed);
        }
    }

    private void closeWindow() {
        if (win != null) {
            win.close();
            win = null;
            tabChangedAt = System.currentTimeMillis();
            rebuildWidgets();
        }
    }

    /** Gleich schließen, außer es kommt vorher ein Server-Fenster. */
    public void closeSoon() {
        closeAt = System.currentTimeMillis() + 700;
    }

    boolean hasWindow() {
        return win != null;
    }

    /** Wurde das Menü gerade erst geschlossen (z. B. weil ein Knopf einen Befehl geschickt hat)? */
    static boolean justClosed() {
        return System.currentTimeMillis() - lastClosedAt < 2500;
    }

    static String lastTab() {
        return lastClosedTab;
    }

    /** Hierhin zurück, wenn das Menü zugeht (z. B. ins Questbuch). */
    private Screen returnTo;

    /** Befehl aus einem anderen Fenster (Questbuch): im Menü ausführen und die Antwort hier zeigen. */
    static void openWith(String command, Screen from) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        MenuScreen ms = new MenuScreen(CityBuildMenu.config(), null);
        ms.returnTo = from instanceof MenuScreen || from instanceof ChatScreen ? null : from;
        ms.tourStep = -2;
        mc.setScreen(ms);
        ms.runCaptured(command);
    }

    @Override
    public void onClose() {
        Screen back = returnTo;
        returnTo = null;
        if (back != null) {
            Minecraft.getInstance().setScreen(back);
        } else {
            super.onClose();
        }
    }

    /** Ohne Öffnen-Animation – wenn das Menü für ein Fenster sofort wieder aufgeht. */
    MenuScreen instant() {
        openedAt = 0;
        firstInit = false;
        return this;
    }

    @Override
    public void tick() {
        super.tick();
        // Teleport nach einem Klick: Menü zu, die Meldungen gehen normal in den Chat
        Minecraft mcT = Minecraft.getInstance();
        if (captureUntil > System.currentTimeMillis() && mcT.player != null && capturePos != null
                && (mcT.player.level().dimension() != captureDim || mcT.player.position().distanceToSqr(capturePos) > 36)) {
            captureUntil = 0;
            returnTo = null; // nach einem Teleport direkt ins Spiel
            onClose();
            return;
        }
        // Befehl geschickt: kurz warten, ob ein Fenster kommt – sonst schließen
        if (closeAt > 0 && System.currentTimeMillis() >= closeAt) {
            closeAt = 0;
            onClose();
        }
    }

    @Override
    public void removed() {
        if (win != null) {
            win.close();
        }
        // Antworten landen trotzdem im Chat-Verlauf – zum Nachlesen
        if (reply != null && Minecraft.getInstance().gui != null) {
            for (Component c : reply.lines()) {
                Minecraft.getInstance().gui.getChat().addMessage(c);
            }
            reply = null;
        }
        lastClosedAt = System.currentTimeMillis();
        lastClosedTab = tabs.isEmpty() ? "" : tabs.get(currentTab).name;
        super.removed();
    }

    private void buildPlayerList() {
        players.clear();
        Minecraft mc = Minecraft.getInstance();
        ClientPacketListener conn = mc.getConnection();
        if (conn == null || mc.player == null) {
            return;
        }
        for (PlayerInfo info : conn.getOnlinePlayers()) {
            if (!info.getProfile().getId().equals(mc.player.getUUID())) {
                players.add(info);
            }
        }
        players.sort(Comparator.comparing(p -> p.getProfile().getName().toLowerCase(Locale.ROOT)));
        if (selectedPlayer != null && players.stream().noneMatch(p -> p.getProfile().getName().equals(selectedPlayer))) {
            selectedPlayer = null;
        }
        playerCols = contentW >= 280 ? 3 : 2;
        int pw = (contentW - (playerCols - 1) * BTN_GAP) / playerCols;
        int visibleRows = Math.max(1, (listH + BTN_GAP) / (BTN_H + BTN_GAP));
        int totalRows = (players.size() + playerCols - 1) / playerCols;
        playerScroll = Math.max(0, Math.min(playerScroll, totalRows - visibleRows));
        int start = playerScroll * playerCols;
        int end = Math.min(players.size(), start + visibleRows * playerCols);
        for (int i = start; i < end; i++) {
            PlayerInfo info = players.get(i);
            String name = info.getProfile().getName();
            int slot = i - start;
            int x = contentX + (slot % playerCols) * (pw + BTN_GAP);
            int y = listY + (slot / playerCols) * (BTN_H + BTN_GAP);
            FlatButton b = new FlatButton(x, y, pw, BTN_H, Component.literal(name), ItemStack.EMPTY,
                    FlatButton.Style.ACTION, accent, () -> {
                        if (name.equals(selectedPlayer)) {
                            PlayerCard.request(name); // zweiter Klick: Spielerkarte
                            return;
                        }
                        selectedPlayer = name;
                        animateContent = false;
                        rebuildWidgets();
                    }).selected(name.equals(selectedPlayer)).face(info.getSkin()).tip(name + "\n§7" + Lang.tr("citybuildmenu.card.hint"));
            if (animateContent) {
                b.appear((firstInit ? 120 : 0) + slot * 18);
            }
            addRenderableWidget(b);
        }
    }

    private void selectTab(int index) {
        if (index < 0 || index >= tabs.size() || (index == currentTab && searchQuery.isBlank() && openGroup == null)) {
            return;
        }
        if (win != null) {
            win.close();
            win = null;
        }
        reply = null;
        captureUntil = 0;
        currentTab = index;
        lastTab = index;
        searchQuery = "";
        if (menuSearch != null) {
            menuSearch.setValue("");
        }
        tabChangedAt = System.currentTimeMillis();
        openGroup = null;
        scroll = 0;
        buttonPage = 0;
        playerScroll = 0;
        rebuildWidgets();
    }

    private int indexOf(String name) {
        if (name == null || name.isBlank()) {
            return -1;
        }
        String wanted = strip(name).toLowerCase(Locale.ROOT);
        for (int i = 0; i < tabs.size(); i++) {
            if (strip(tabs.get(i).name).toLowerCase(Locale.ROOT).equals(wanted)) {
                return i;
            }
        }
        for (int i = 0; i < tabs.size(); i++) { // Anfang des Namens genügt
            if (strip(tabs.get(i).name).toLowerCase(Locale.ROOT).startsWith(wanted)) {
                return i;
            }
        }
        return -1;
    }

    // Befehle prüfen
    /** Admin = OP-Level 2 ODER Zugriff auf /ftbranks (FTB-Rang Admin/Inhaber mit command: true). */
    /** Team = vom Steamland Core gemeldet (Mod, Architekt, Admin). */
    private static boolean perk(String name) {
        String p = Theme.settings().perks == null ? "" : Theme.settings().perks;
        return ("," + p + ",").contains("," + name + ",");
    }

    static boolean isTeam() {
        return perk("team");
    }

    static boolean isAdmin() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return false;
        }
        if (mc.player.hasPermissions(2)) {
            return true;
        }
        if (perk("sync")) {
            // Core 1.29+: der Server sagt direkt, ob jemand Admin ist (und meldet Änderungen sofort)
            return perk("admin");
        }
        CommandDispatcher<SharedSuggestionProvider> tree = commandTree();
        return tree != null && tree.getRoot().getChild("ftbranks") != null;
    }

    /** Rechte haben sich geändert (Rang gegeben oder genommen): offenes Menü sofort neu aufbauen, Team-Fenster schließen. */
    static void rightsChanged() {
        Minecraft mc = Minecraft.getInstance();
        Screen s = mc.screen;
        if (s instanceof MenuScreen ms) {
            String tab = ms.tabs.isEmpty() ? "" : ms.tabs.get(ms.currentTab).name;
            mc.setScreen(new MenuScreen(ms.config, tab));
        } else if (s instanceof ConfigScreen && !isAdmin() && !isTeam()) {
            mc.setScreen(null);
        }
    }

    private static CommandDispatcher<SharedSuggestionProvider> commandTree() {
        ClientPacketListener conn = Minecraft.getInstance().getConnection();
        return conn == null ? null : conn.getCommands();
    }

    private static boolean isCommand(MenuConfig.Btn btn) {
        return "command".equalsIgnoreCase(btn.type) || "chat".equalsIgnoreCase(btn.type) || "form".equalsIgnoreCase(btn.type);
    }

    /** Liefert einen Hinweistext, warum der Button nicht geht – oder null, wenn alles passt. */
    private String problemWith(MenuConfig.Btn btn, CommandDispatcher<SharedSuggestionProvider> commands) {
        if (btn.value.contains("%player%") && selectedPlayer == null) {
            return Lang.tr("citybuildmenu.choose_player");
        }
        if (!isCommand(btn) || commands == null) {
            return null;
        }
        String cmd = stripSlash(btn.value).trim();
        if (cmd.isEmpty()) {
            return null;
        }
        String root = cmd.split(" ")[0].toLowerCase(Locale.ROOT);
        if (commands.getRoot().getChild(root) == null) {
            return Lang.tr("citybuildmenu.unavailable", root);
        }
        return null;
    }

    // Aktionen
    private void runAction(MenuConfig.Btn btn) {
        if ("group".equalsIgnoreCase(btn.type)) {
            tabChangedAt = System.currentTimeMillis();
            openGroup = btn;
            buttonPage = 0;
            scroll = 0;
            rebuildWidgets();
            return;
        }
        if ("back".equalsIgnoreCase(btn.type)) {
            tabChangedAt = System.currentTimeMillis();
            openGroup = null;
            buttonPage = 0;
            scroll = 0;
            rebuildWidgets();
            return;
        }
        if (btn.confirm) {
            Minecraft.getInstance().setScreen(new ConfirmWindow(this, Lang.tr("citybuildmenu.confirm"), colorRaw(btn.label) + "§r\n§7" + fill(btn.value), null, yes -> {
                Minecraft.getInstance().setScreen(this);
                if (yes) {
                    execute(btn);
                }
            }));
            return;
        }
        execute(btn);
    }

    private void execute(MenuConfig.Btn btn) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        String value = fill(btn.value);
        switch (btn.type.toLowerCase(Locale.ROOT)) {
            case "chat" -> mc.setScreen(new ChatScreen(value));
            case "form" -> mc.setScreen(FormScreen.forCommand(this, colorRaw(btn.label), value, btn.fields));
            case "url" -> {
                if (!value.isBlank()) {
                    Util.getPlatform().openUri(value);
                }
            }
            case "tab" -> selectTab(indexOf(value));
            case "advancements" -> mc.setScreen(new AdvancementsScreen(mc.player.connection.getAdvancements()));
            case "close" -> onClose();
            case "hudsettings" -> mc.setScreen(new HudSettingsScreen(this));
            case "voicesettings" -> mc.setScreen(new VoiceSettingsScreen(this));
            case "access" -> mc.setScreen(new AccessWindow(this));
            case "perf" -> mc.setScreen(new PerfWindow(this));
            case "simplemenu" -> {
                boolean on = value.equalsIgnoreCase("an") || !value.equalsIgnoreCase("aus") && !simpleActive();
                Theme.settings().simpleMenu = on ? "an" : "aus";
                Theme.save();
                lastTab = 0;
                mc.setScreen(new MenuScreen(config, null));
                mc.player.displayClientMessage(Component.literal(Lang.tr(on ? "citybuildmenu.simple.on" : "citybuildmenu.simple.off")), true);
            }
            case "palette" -> mc.setScreen(new PaletteWindow(this));
            case "sounds" -> mc.setScreen(new SoundWindow(this));
            case "wheel" -> mc.setScreen(new WheelWindow(this));
            case "players" -> {
                for (int i = 0; i < tabs.size(); i++) {
                    if ("players".equalsIgnoreCase(tabs.get(i).type)) {
                        searchQuery = "";
                        menuSearch = null;
                        selectTab(i);
                        break;
                    }
                }
            }
            case "tour" -> {
                tourStep = 0;
                bellOpen = false;
            }
            case "theme" -> {
                if (value.equalsIgnoreCase("hud") || value.equalsIgnoreCase("hudside") || value.equalsIgnoreCase("hudsize")) {
                    Theme.Settings st = Theme.settings();
                    String msg;
                    if (value.equalsIgnoreCase("hud")) {
                        st.hud = !st.hud;
                        msg = Lang.tr(st.hud ? "citybuildmenu.hud.on" : "citybuildmenu.hud.off");
                    } else if (value.equalsIgnoreCase("hudside")) {
                        st.hudLeft = !st.hudLeft;
                        msg = Lang.tr(st.hudLeft ? "citybuildmenu.hud.left" : "citybuildmenu.hud.right");
                    } else {
                        st.hudScale = st.hudScale > 0.95f ? 0.85f : st.hudScale > 0.8f ? 0.7f : 1.0f;
                        msg = Lang.tr("citybuildmenu.hud.size", Math.round(st.hudScale * 100));
                    }
                    Theme.save();
                    mc.player.displayClientMessage(Component.literal(msg), true);
                    return;
                }
                if (value.toLowerCase(Locale.ROOT).startsWith("icons:")) {
                    String st = value.substring(6).toLowerCase(Locale.ROOT);
                    if (!Icons.STYLES.contains(st)) {
                        return;
                    }
                    if (!Icons.allowed(st)) {
                        mc.player.displayClientMessage(Component.literal(Lang.tr("citybuildmenu.locked.supporter")), true);
                        return;
                    }
                    Theme.settings().iconStyle = st;
                    Theme.save();
                    mc.setScreen(new MenuScreen(config, tabs.get(currentTab).name));
                    mc.player.displayClientMessage(Component.literal(Lang.tr("citybuildmenu.iconstyle", Lang.tr("citybuildmenu.iconstyle." + st))), true);
                    return;
                }
                if (value.equalsIgnoreCase("bgpick")) {
                    if (!BgImage.allowed()) {
                        mc.player.displayClientMessage(Component.literal(Lang.tr("citybuildmenu.locked.supporter")), true);
                        return;
                    }
                    mc.setScreen(new BackgroundScreen(this));
                    return;
                }
                if (value.equalsIgnoreCase("compact")) {
                    Theme.settings().compactMenu = !Theme.settings().compactMenu;
                    Theme.save();
                    animateContent = false;
                    rebuildWidgets();
                    mc.player.displayClientMessage(Component.literal(Lang.tr(Theme.settings().compactMenu
                            ? "citybuildmenu.compact.on" : "citybuildmenu.compact.off")), true);
                    return;
                }
                if (value.equalsIgnoreCase("uianim")) {
                    Theme.settings().uiAnim = !Theme.settings().uiAnim;
                    Theme.save();
                    mc.player.displayClientMessage(Component.literal(Lang.tr(Theme.settings().uiAnim
                            ? "citybuildmenu.uianim.on" : "citybuildmenu.uianim.off")), true);
                    return;
                }
                if (value.equalsIgnoreCase("pricetip")) {
                    Theme.settings().priceTooltip = !Theme.settings().priceTooltip;
                    Theme.save();
                    mc.player.displayClientMessage(Component.literal(Lang.tr(Theme.settings().priceTooltip
                            ? "citybuildmenu.pricetip.on" : "citybuildmenu.pricetip.off")), true);
                    return;
                }
                if (value.startsWith("#") || value.equalsIgnoreCase("reset")) {
                    Theme.setAccent(value);
                } else {
                    Theme.set(value.toLowerCase(Locale.ROOT));
                }
                String tabName = tabs.get(currentTab).name;
                mc.setScreen(new MenuScreen(config, tabName));
                mc.player.displayClientMessage(Component.literal(Lang.tr("citybuildmenu.design", Lang.tr("citybuildmenu.theme." + Theme.c().name))
                        + (Theme.settings().accent.isBlank() ? "" : Lang.tr("citybuildmenu.accent", Theme.settings().accent))), true);
            }
            default -> {
                String command = stripSlash(value);
                if (!command.isBlank()) {
                    startCapture(command);
                    mc.player.connection.sendCommand(command);
                    mc.player.displayClientMessage(Component.literal("§7▶ §f/" + command), true);
                }
                if (btn.close) {
                    // kommt gleich ein Server-Fenster, bleibt das Menü offen
                    closeAt = System.currentTimeMillis() + 700;
                }
            }
        }
    }

    private static String fill(String value) {
        return selectedPlayer == null ? value : value.replace("%player%", selectedPlayer);
    }

    private static String stripSlash(String s) {
        return s.startsWith("/") ? s.substring(1) : s;
    }

    // Zeichnen
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // Fläche wird in render() gezeichnet – dort läuft auch die Öffnen-Animation
    }

    private void drawPanel(GuiGraphics g, float dt) {
        Theme t = Theme.c();
        Ui.panel(g, left, top, panelW, panelH, HEADER_H, sideW(), t, accent);
        // gleitender Auswahl-Balken in der Seitenleiste
        float target = rowY.getOrDefault(currentTab, tabTop);
        barY = barY < 0 || !Ui.animated() ? target : Ui.approach(barY, target, 16f, dt);
        int by = Math.round(barY);
        int indent = tabTopLevel.get(currentTab) ? 0 : 12;
        Ui.round(g, left + 4 + indent, by, sideW() - 8 - indent, tabStep - 1, 2, t.highlight);
        Ui.round(g, left + 4 + indent, by + 1, 3, tabStep - 3, 1, 0xFF000000 | accent);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        long now = System.currentTimeMillis();
        float dt = lastFrame == 0 ? 0f : Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;
        super.renderBackground(g, mouseX, mouseY, partialTick);
        Ui.begin(g, openedAt, this.width / 2, this.height / 2);
        drawPanel(g, dt);
        super.render(g, mouseX, mouseY, partialTick);
        Minecraft mc = Minecraft.getInstance();
        Theme t = Theme.c();

        // Kopfzeile: großer Titel + Untertitel + Online-Anzeige
        g.pose().pushPose();
        g.pose().translate(left + 10, top + 9, 0);
        g.pose().scale(1.4f, 1.4f, 1f);
        Ui.draw(g, this.font, this.title, 0, 0, t.btnText, !t.light);
        g.pose().popPose();
        int titleW = (int) (this.font.width(this.title) * 1.4f);
        EditBox field = menuSearch != null ? menuSearch : winSearch;
        if (!config.subtitle.isBlank() && (field == null || left + 18 + titleW + this.font.width(color(config.subtitle)) < field.getX() - 4)) {
            Ui.draw(g, this.font, color(config.subtitle), left + 18 + titleW, top + 12, t.muted, false);
        }
        if (mc.getConnection() != null) {
            String online = "● " + Lang.tr("citybuildmenu.online", mc.getConnection().getOnlinePlayers().size());
            int w = this.font.width(online);
            int px = left + panelW - 34 - w;
            Ui.pill(g, px - 6, top + 8, w + 12, 14, t.highlight);
            float pulse = Ui.animated() ? 0.55f + 0.45f * (float) Math.sin(now / 420.0) : 1f;
            Ui.draw(g, this.font, "●", px, top + 11, Ui.textAlpha(t.light ? 0xFF1C9A3A : 0xFF55FF55, pulse), false);
            Ui.draw(g, this.font, Theme.adapt("§f" + online.substring(1)), px + this.font.width("●"), top + 11, t.btnText, false);
            // Glocke: Zahl = alles, was auf dich wartet – Klick klappt die Liste auf
            badgeW = 0;
            if (win == null) {
                int n = Badges.total();
                String bt = n > 0 ? String.valueOf(n) : "";
                badgeW = 20 + (n > 0 ? this.font.width(bt) + 4 : 0);
                badgeX = px - 6 - 6 - badgeW;
                boolean hov = mouseX >= badgeX && mouseX < badgeX + badgeW && mouseY >= top + 8 && mouseY < top + 22;
                float bp = Ui.animated() && n > 0 ? 0.75f + 0.25f * (float) Math.sin(now / 300.0) : 1f;
                int bg = n > 0 ? Ui.rgba(hov ? 0xF05A4A : 0xE0453A, bp) : (hov ? t.btnHover : t.highlight);
                Ui.pill(g, badgeX, top + 8, badgeW, 14, bg);
                g.pose().pushPose();
                g.pose().translate(badgeX + 3, top + 9, 0);
                g.pose().scale(0.75f, 0.75f, 1f);
                g.renderItem(new ItemStack(Items.BELL), 0, 0);
                g.pose().popPose();
                if (n > 0) {
                    Ui.draw(g, this.font, bt, badgeX + 17, top + 11, 0xFFFFFFFF, false);
                }
                if (hov) {
                    badgeHover = true;
                }
            }
        }

        if (win != null) {
            renderWindow(g, mouseX, mouseY, dt, t);
            return;
        }
        if (reply != null) {
            renderReply(g, mouseX, mouseY, dt, t);
            return;
        }

        // Tab-Überschrift mit Akzentstrich – gleitet beim Wechsel herein
        MenuConfig.Tab tab = tabs.get(currentTab);
        float tin = Ui.since(tabChangedAt, 260);
        String heading = color(tab.title.isBlank() ? tab.name : tab.title);
        if (sectionMode && !searchQuery.isBlank()) {
            heading = Theme.adapt("§f" + Lang.tr("citybuildmenu.search.title"));
        } else if (openGroup != null || (!tabTopLevel.get(currentTab) && tabSection.get(currentTab) >= 0)) {
            // Pfad: Hauptpunkt › Unterseite › Ordner
            String path = "";
            if (tabSection.get(currentTab) >= 0 && !tabTopLevel.get(currentTab)) {
                path = "§7" + strip(sectionList.get(tabSection.get(currentTab)).name) + " › ";
            }
            if (openGroup != null) {
                path += "§7" + strip(tab.title.isBlank() ? tab.name : tab.title) + " › ";
                heading = color("§f" + strip(openGroup.label));
            }
            heading = Theme.adapt(path + "§r") + heading;
        }
        boolean hasBack = backButton != null;
        g.pose().pushPose();
        g.pose().translate(contentX + (hasBack ? 18 : 0) + (1 - tin) * 10f, top + HEADER_H + 10, 0);
        g.pose().scale(1.2f, 1.2f, 1f);
        Ui.draw(g, this.font, WinView.fit(this.font, heading, (int) ((contentW - 10 - (hasBack ? 18 : 0)) / 1.2f)), 0, 0, Ui.textAlpha(t.btnText, tin), false);
        g.pose().popPose();
        g.fill(contentX, top + HEADER_H + 23, contentX + (int) (28 * tin), top + HEADER_H + 25, 0xFF000000 | accent);

        // Text – weich gescrollt
        int lineH = this.font.lineHeight + 2;
        int visible = Math.max(1, textH / lineH);
        scrollAnim = Ui.approach(scrollAnim, scroll, 14f, dt);
        int firstLine = (int) Math.floor(scrollAnim);
        int offset = Math.round((scrollAnim - firstLine) * lineH);
        g.enableScissor(contentX - 2, textY - 1, contentX + contentW, textY + visible * lineH);
        for (int i = 0; i <= visible && i + firstLine < lines.size(); i++) {
            Ui.draw(g, this.font, lines.get(i + firstLine), contentX, textY + i * lineH - offset, Ui.textAlpha(t.text, tin), false);
        }
        g.disableScissor();
        // Scrollbalken
        if (lines.size() > visible) {
            int trackX = contentX + contentW - 2;
            int trackH = visible * lineH;
            g.fill(trackX, textY, trackX + 2, textY + trackH, t.highlight);
            int maxScroll = lines.size() - visible;
            int thumbH = Math.max(12, trackH * visible / lines.size());
            int thumbY = textY + (int) ((trackH - thumbH) * scrollAnim / Math.max(1, maxScroll));
            Ui.round(g, trackX, thumbY, 2, thumbH, 1, 0xFF000000 | accent);
        }

        // Spieler-Tab: Hinweise
        if ("players".equalsIgnoreCase(tab.type)) {
            if (players.isEmpty()) {
                Ui.draw(g, this.font, Theme.adapt(Lang.tr("citybuildmenu.nobody")), contentX, listY + 4, t.muted, false);
            } else if (selectedPlayer != null) {
                String sel = Theme.adapt(Lang.tr("citybuildmenu.selected", selectedPlayer));
                Ui.draw(g, this.font, sel, contentX + contentW - this.font.width(sel), top + HEADER_H + 12, t.btnText, false);
            }
        }

        // Fußzeile
        if (!config.footer.isBlank()) {
            String footer = colorRaw(config.footer).replace("%key%", CityBuildMenu.keyName());
            int fx = (this.width - this.font.width(footer)) / 2;
            Ui.outside(g, this.font, footer, Math.max(4, Math.min(fx, hintX - 6 - this.font.width(footer))), top + panelH + 6);
        }
        if (favLabelY > 0 && win == null && reply == null) {
            Ui.draw(g, this.font, Theme.adapt("§e★ §l" + Lang.tr("citybuildmenu.fav.title")), contentX, favLabelY, t.tabSelected, false);
        }
        Ui.end(g);
        buttonTooltip(g, mouseX, mouseY);
    }

    private boolean bellOpen;
    private static final int BELL_W = 190, BELL_ROW = 18;

    private int bellX() {
        return Math.max(left + 4, badgeX + badgeW - BELL_W);
    }

    /** Aufgeklappte Glocke: eine Zeile pro Art, Klick führt hin. */
    private void renderBell(GuiGraphics g, int mouseX, int mouseY) {
        Theme t = Theme.c();
        List<Object[]> e = Badges.entries();
        int x = bellX(), y = top + 24, h = 6 + Math.max(1, e.size()) * BELL_ROW + 4;
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        Ui.shadow(g, x, y, BELL_W, h, 0.8f);
        Ui.round(g, x, y, BELL_W, h, 3, Ui.mix(t.panel, 0xFF000000, 0.1f) | 0xFF000000);
        Ui.outline(g, x, y, BELL_W, h, 3, t.border);
        if (e.isEmpty()) {
            Ui.draw(g, this.font, Theme.adapt("§7" + Lang.tr("citybuildmenu.bell.empty")), x + 8, y + 10, t.muted, false);
        }
        int yy = y + 5;
        for (Object[] it : e) {
            boolean hov = mouseX >= x && mouseX < x + BELL_W && mouseY >= yy && mouseY < yy + BELL_ROW;
            if (hov) {
                Ui.round(g, x + 2, yy, BELL_W - 4, BELL_ROW, 2, t.btnHover);
            }
            g.renderItem(itemOf((String) it[3]), x + 5, yy + 1);
            Ui.draw(g, this.font, Theme.adapt(Lang.tr((String) it[0])), x + 25, yy + 5, t.btnText, false);
            String n = String.valueOf(it[1]);
            int nw = this.font.width(n) + 8;
            Ui.pill(g, x + BELL_W - 8 - nw, yy + 3, nw, 12, 0xFFE0453A);
            Ui.draw(g, this.font, n, x + BELL_W - 4 - nw, yy + 5, 0xFFFFFFFF, false);
            yy += BELL_ROW;
        }
        g.pose().popPose();
    }

    /** Klick in die aufgeklappte Glocke. true = verbraucht. */
    private boolean bellClick(double mx, double my) {
        List<Object[]> e = Badges.entries();
        int x = bellX(), y = top + 24 + 5;
        bellOpen = false;
        for (int i = 0; i < e.size(); i++) {
            int yy = y + i * BELL_ROW;
            if (mx >= x && mx < x + BELL_W && my >= yy && my < yy + BELL_ROW) {
                runCaptured((String) e.get(i)[2]);
                return true;
            }
        }
        return mx >= x && mx < x + BELL_W && my >= top + 24 && my < top + 24 + 10 + Math.max(1, e.size()) * BELL_ROW;
    }

    // Einführungs-Tour: dunkelt alles ab außer dem erklärten Bereich
    private int tourStep = -1;
    private static final String[] TOUR = {"welcome", "sidebar", "search", "bell", "content", "palette", "end"};
    private int tourNextX, tourSkipX, tourBtnY;

    /** Bereich, den der aktuelle Schritt hervorhebt: {x, y, w, h}, oder null = ganze Mitte. */
    private int[] tourRect(String step) {
        return switch (step) {
            case "sidebar", "end" -> new int[]{left + 2, tabTop - 3, sideW() - 2, sideRows.size() * tabStep + 6};
            case "search" -> menuSearch != null ? new int[]{menuSearch.getX() - 3, menuSearch.getY() - 3, menuSearch.getWidth() + 6, menuSearch.getHeight() + 6} : null;
            case "bell" -> badgeW > 0 ? new int[]{badgeX - 3, top + 5, badgeW + 6, 20} : null;
            case "content" -> new int[]{contentX - 4, top + HEADER_H, contentW + 8, panelH - HEADER_H - 4};
            default -> null;
        };
    }

    /** Die Tour wartet, solange ein Server-Fenster (z. B. die Regeln) oder eine Antwort offen ist. */
    private boolean tourActive() {
        return tourStep >= 0 && win == null && reply == null;
    }

    private void tourAdvance(int dir) {
        tourStep += dir;
        // Schritte ohne Ziel (z. B. keine Suche) überspringen
        while (tourStep > 0 && tourStep < TOUR.length - 1 && tourRect(TOUR[tourStep]) == null && !"palette".equals(TOUR[tourStep])) {
            tourStep += dir >= 0 ? 1 : -1;
        }
        if (tourStep < 0) {
            tourStep = 0;
        }
        if (tourStep >= TOUR.length) {
            tourEnd();
        }
    }

    private void tourEnd() {
        tourStep = -1;
        Theme.settings().tourDone = true;
        Theme.save();
    }

    private void renderTour(GuiGraphics g, int mouseX, int mouseY) {
        Theme t = Theme.c();
        String step = TOUR[tourStep];
        int[] r = tourRect(step);
        g.pose().pushPose();
        g.pose().translate(0, 0, 500);
        int dim = 0xB0000000;
        if (r == null) {
            g.fill(0, 0, this.width, this.height, dim);
        } else {
            g.fill(0, 0, this.width, r[1], dim);
            g.fill(0, r[1] + r[3], this.width, this.height, dim);
            g.fill(0, r[1], r[0], r[1] + r[3], dim);
            g.fill(r[0] + r[2], r[1], this.width, r[1] + r[3], dim);
            float pulse = Ui.animated() ? 0.6f + 0.4f * (float) Math.sin(System.currentTimeMillis() / 300.0) : 1f;
            Ui.outline(g, r[0], r[1], r[2], r[3], 3, Ui.rgba(accent & 0xFFFFFF, pulse));
        }
        // Erklärkasten
        int bw = 210;
        List<net.minecraft.util.FormattedCharSequence> lines = this.font.split(
                Component.literal(Theme.adapt(Lang.tr("citybuildmenu.tour." + step + ".text"))), bw - 16);
        int bh = 22 + lines.size() * 10 + 26;
        int bx, by;
        if (r == null) {
            bx = (this.width - bw) / 2;
            by = (this.height - bh) / 2;
        } else if (r[0] + r[2] + 8 + bw <= this.width - 4) {
            bx = r[0] + r[2] + 8;
            by = r[1] + Math.min(20, r[3] / 3);
        } else if (r[1] + r[3] + 8 + bh <= this.height - 4) {
            bx = r[0] + r[2] - bw;
            by = r[1] + r[3] + 8;
        } else {
            bx = r[0] - 8 - bw;
            by = r[1];
        }
        bx = Math.max(4, Math.min(bx, this.width - bw - 4));
        by = Math.max(4, Math.min(by, this.height - bh - 4));
        Ui.shadow(g, bx, by, bw, bh, 0.9f);
        Ui.round(g, bx, by, bw, bh, 4, Ui.mix(t.panel, 0xFF000000, 0.05f) | 0xFF000000);
        Ui.outline(g, bx, by, bw, bh, 4, accent | 0xFF000000);
        String head = Lang.tr("citybuildmenu.tour." + step + ".title");
        String count = (tourStep + 1) + "/" + TOUR.length;
        Ui.draw(g, this.font, Theme.adapt("§l" + head), bx + 8, by + 7, t.tabSelected, false);
        Ui.draw(g, this.font, count, bx + bw - 8 - this.font.width(count), by + 7, t.muted, false);
        int ly = by + 21;
        for (var l : lines) {
            Ui.draw(g, this.font, l, bx + 8, ly, t.btnText, false);
            ly += 10;
        }
        // Knöpfe: Überspringen links, Weiter/Fertig rechts
        tourBtnY = by + bh - 22;
        String next = Lang.tr(tourStep == TOUR.length - 1 ? "citybuildmenu.tour.done" : "citybuildmenu.tour.next");
        String skip = Lang.tr("citybuildmenu.tour.skip");
        int nw = this.font.width(next) + 16, sw = this.font.width(skip) + 12;
        tourNextX = bx + bw - 8 - nw;
        tourSkipX = bx + 8;
        boolean hn = mouseX >= tourNextX && mouseX < tourNextX + nw && mouseY >= tourBtnY && mouseY < tourBtnY + 16;
        boolean hs = mouseX >= tourSkipX && mouseX < tourSkipX + sw && mouseY >= tourBtnY && mouseY < tourBtnY + 16;
        Ui.round(g, tourNextX, tourBtnY, nw, 16, 3, Theme.safe(hn ? 0xFF3FAE4F : 0xFF2E8B3E));
        Ui.center(g, this.font, next, tourNextX + nw / 2, tourBtnY + 4, 0xFFFFFFFF);
        if (tourStep < TOUR.length - 1) {
            Ui.round(g, tourSkipX, tourBtnY, sw, 16, 3, hs ? t.btnHover : t.highlight);
            Ui.center(g, this.font, skip, tourSkipX + sw / 2, tourBtnY + 4, t.muted);
        }
        g.pose().popPose();
    }

    /** Klick während der Tour: nur die eigenen Knöpfe zählen. */
    private boolean tourClick(double mx, double my) {
        if (my >= tourBtnY && my < tourBtnY + 16) {
            String next = Lang.tr(tourStep == TOUR.length - 1 ? "citybuildmenu.tour.done" : "citybuildmenu.tour.next");
            int nw = this.font.width(next) + 16;
            int sw = this.font.width(Lang.tr("citybuildmenu.tour.skip")) + 12;
            if (mx >= tourNextX && mx < tourNextX + nw) {
                tourAdvance(1);
            } else if (tourStep < TOUR.length - 1 && mx >= tourSkipX && mx < tourSkipX + sw) {
                tourEnd();
            }
        }
        return true;
    }

    /** Eigene Tooltips im Menü-Design statt der Minecraft-Kästen. */
    private void buttonTooltip(GuiGraphics g, int mouseX, int mouseY) {
        if (tourActive()) {
            renderTour(g, mouseX, mouseY);
            return;
        }
        if (bellOpen) {
            renderBell(g, mouseX, mouseY);
            badgeHover = false;
            return;
        }
        if (badgeHover) {
            badgeHover = false;
            Ui.tooltip(g, this.font, List.of(Component.literal(Lang.tr("citybuildmenu.bell.tip"))), mouseX, mouseY, accent);
            return;
        }
        for (var child : this.children()) {
            if (child instanceof FlatButton fb && fb.isHovered() && fb.tipText() != null && !fb.tipText().isBlank()) {
                List<Component> tl = new ArrayList<>();
                for (String line : fb.tipText().split("\n")) {
                    tl.add(Component.literal(line));
                }
                Ui.tooltip(g, this.font, tl, mouseX, mouseY, accent);
                return;
            }
        }
    }

    private void renderReply(GuiGraphics g, int mouseX, int mouseY, float dt, Theme t) {
        float tin = Ui.since(tabChangedAt, 260);
        g.pose().pushPose();
        g.pose().translate(contentX + 18 + (1 - tin) * 10f, top + HEADER_H + 10, 0);
        g.pose().scale(1.2f, 1.2f, 1f);
        String ti = "§7▶ §f/" + reply.cmd;
        Ui.draw(g, this.font, WinView.fit(this.font, ti, (int) ((contentW - 100) / 1.2f)), 0, 0, Ui.textAlpha(t.btnText, tin), false);
        g.pose().popPose();
        g.fill(contentX, top + HEADER_H + 23, contentX + (int) (28 * tin), top + HEADER_H + 25, 0xFF000000 | accent);
        reply.render(g, t, accent, dt);
        Ui.end(g);
        net.minecraft.network.chat.Style st = reply.styleAt(mouseX, mouseY);
        if (st != null && st.getHoverEvent() != null) {
            g.renderComponentHoverEffect(this.font, st, mouseX, mouseY);
        } else {
            buttonTooltip(g, mouseX, mouseY);
        }
    }

    private void renderWindow(GuiGraphics g, int mouseX, int mouseY, float dt, Theme t) {
        float tin = Ui.since(tabChangedAt, 260);
        String ti = Theme.adapt(crumbPath(openGroup == null && !"overview".equals(tabs.get(currentTab).type)) + "§r") + win.title.replaceAll("§[08]", "");
        g.pose().pushPose();
        g.pose().translate(contentX + 18 + (1 - tin) * 10f, top + HEADER_H + 10, 0);
        g.pose().scale(1.2f, 1.2f, 1f);
        Ui.draw(g, this.font, WinView.fit(this.font, ti, (int) ((contentW - 28) / 1.2f)), 0, 0, Ui.textAlpha(t.btnText, tin), false);
        g.pose().popPose();
        g.fill(contentX, top + HEADER_H + 23, contentX + (int) (28 * tin), top + HEADER_H + 25, 0xFF000000 | accent);
        ItemStack hoverStack = win.render(g, this.font, mouseX, mouseY, dt);
        // Info-Symbol oben in der Kopfzeile
        boolean infoHover = false;
        if (!win.info.isEmpty()) {
            int ix = winSearch != null ? winSearch.getX() - 20 : left + panelW - 120;
            int iy = top + 7;
            infoHover = mouseX >= ix && mouseX < ix + 16 && mouseY >= iy && mouseY < iy + 16;
            Ui.round(g, ix, iy, 16, 16, 3, infoHover ? t.btnHover : t.highlight);
            Ui.center(g, this.font, "i", ix + 8, iy + 4, 0xFF000000 | accent);
        }
        Ui.end(g);
        if (infoHover) {
            Ui.tooltip(g, this.font, WinView.tooltip(win.info), mouseX, mouseY, accent);
        } else if (!hoverStack.isEmpty()) {
            Ui.tooltip(g, this.font, WinView.tooltip(hoverStack), mouseX, mouseY, accent);
        } else {
            buttonTooltip(g, mouseX, mouseY);
        }
    }

    // Eingaben
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        boolean inContent = mouseX >= contentX && mouseX <= contentX + contentW;
        if (win != null && inContent) {
            return win.mouseScrolled(scrollY);
        }
        if (reply != null && inContent) {
            reply.mouseScrolled(scrollY);
            return true;
        }
        if (inContent && "players".equalsIgnoreCase(tabs.get(currentTab).type) && mouseY >= listY && mouseY <= listY + listH) {
            playerScroll = Math.max(0, playerScroll - (int) Math.signum(scrollY));
            animateContent = false;
            rebuildWidgets();
            return true;
        }
        if (inContent && mouseY >= textY - 12 && mouseY <= textY + textH) {
            scroll -= (int) Math.signum(scrollY) * 2;
            clampScroll();
            return true;
        }
        if (mouseX >= left && mouseX <= left + sideW()) {
            stepInSection(-(int) Math.signum(scrollY));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (tourActive()) {
            return tourClick(mx, my);
        }
        if (button == 1 && win == null) {
            for (var e : btnOf.entrySet()) {
                if (e.getKey().isMouseOver(mx, my) && e.getKey().visible) {
                    toggleFavorite(e.getValue());
                    return true;
                }
            }
        }
        if (badgeW > 0 && button == 0 && mx >= badgeX && mx < badgeX + badgeW && my >= top + 8 && my < top + 22) {
            bellOpen = !bellOpen;
            return true;
        }
        if (bellOpen && bellClick(mx, my)) {
            return true;
        }
        if (win != null && win.contains(mx, my) && win.mouseClicked(mx, my, button)) {
            return true;
        }
        if (reply != null && win == null && button == 0 && reply.contains(mx, my)) {
            net.minecraft.network.chat.Style st = reply.styleAt(mx, my);
            if (st != null && st.getClickEvent() != null) {
                return handleComponentClicked(st);
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (tourActive()) {
            switch (keyCode) {
                case InputConstants.KEY_RETURN, InputConstants.KEY_NUMPADENTER, InputConstants.KEY_RIGHT, InputConstants.KEY_SPACE -> tourAdvance(1);
                case InputConstants.KEY_LEFT, InputConstants.KEY_BACKSPACE -> tourAdvance(-1);
                case InputConstants.KEY_ESCAPE -> tourEnd();
                default -> { }
            }
            return true;
        }
        // Strg + K: Befehls-Palette
        if (keyCode == InputConstants.KEY_K && Screen.hasControlDown()) {
            Minecraft.getInstance().setScreen(new PaletteWindow(this));
            return true;
        }
        if (winSearch != null && winSearch.isFocused()) {
            if (keyCode == InputConstants.KEY_RETURN || keyCode == InputConstants.KEY_NUMPADENTER) {
                win.search(winSearch.getValue());
                return true;
            }
            if (keyCode != InputConstants.KEY_ESCAPE) {
                return super.keyPressed(keyCode, scanCode, modifiers);
            }
        }
        if (menuSearch != null && menuSearch.isFocused() && keyCode != InputConstants.KEY_ESCAPE) {
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
        if (win != null && keyCode == InputConstants.KEY_BACKSPACE) {
            closeWindow();
            return true;
        }
        if (reply != null && keyCode == InputConstants.KEY_BACKSPACE) {
            closeReply();
            return true;
        }
        if (CityBuildMenu.OPEN_KEY.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        if (win != null && keyCode >= InputConstants.KEY_1 && keyCode <= InputConstants.KEY_9) {
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
        if (keyCode == InputConstants.KEY_BACKSPACE && (menuSearch == null || !menuSearch.isFocused()) && goBack()) {
            return true;
        }
        if (keyCode >= InputConstants.KEY_1 && keyCode <= InputConstants.KEY_9) {
            int wanted = keyCode - InputConstants.KEY_1;
            int n = 0;
            for (int i = 0; i < tabs.size(); i++) {
                if (tabTopLevel.get(i) && n++ == wanted) {
                    selectTab(i);
                    break;
                }
            }
            return true;
        }
        if (keyCode == InputConstants.KEY_DOWN || keyCode == InputConstants.KEY_PAGEDOWN) {
            stepRow(1);
            return true;
        }
        if (keyCode == InputConstants.KEY_UP || keyCode == InputConstants.KEY_PAGEUP) {
            stepRow(-1);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    /** Mausrad über der Seitenleiste: nur innerhalb des geöffneten Hauptpunkts blättern, nichts anderes aufklappen. */
    private void stepInSection(int dir) {
        int sec = tabSection.get(currentTab);
        if (!sectionMode || sec < 0) {
            return;
        }
        List<Integer> inSection = new ArrayList<>();
        for (int i = 0; i < tabs.size(); i++) {
            if (tabSection.get(i) == sec) {
                inSection.add(i);
            }
        }
        int pos = inSection.indexOf(currentTab);
        int next = Math.max(0, Math.min(inSection.size() - 1, pos + dir));
        if (pos >= 0 && next != pos) {
            selectTab(inSection.get(next));
        }
    }

    /** Übersichtsseite des Hauptpunkts, zu dem die aktuelle Seite gehört (oder -1). */
    private int overviewOf(int index) {
        int sec = tabSection.get(index);
        for (int i = 0; sec >= 0 && i < tabs.size(); i++) {
            if (tabSection.get(i) == sec && tabTopLevel.get(i)) {
                return i;
            }
        }
        return -1;
    }

    /** Eine Ebene zurück: Ordner schließen, sonst zur Übersicht des Hauptpunkts. */
    private boolean goBack() {
        if (openGroup != null) {
            tabChangedAt = System.currentTimeMillis();
            openGroup = null;
            buttonPage = 0;
            scroll = 0;
            rebuildWidgets();
            return true;
        }
        int ov = overviewOf(currentTab);
        if (ov >= 0 && ov != currentTab) {
            selectTab(ov);
            return true;
        }
        return false;
    }

    /** Eine Zeile in der Seitenleiste weiter (+1) oder zurück (-1). */
    private void stepRow(int dir) {
        computeSideRows();
        int pos = sideRows.indexOf(currentTab);
        int next = Math.max(0, Math.min(sideRows.size() - 1, pos + dir));
        if (pos >= 0 && next != pos) {
            selectTab(sideRows.get(next));
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void clampScroll() {
        int lineH = this.font.lineHeight + 2;
        int visible = Math.max(1, textH / lineH);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, lines.size() - visible)));
    }

    // Hilfen
    /** Erlaubt &-Farbcodes in der Config (&6 = gold, &l = fett, ...). */
    static String color(String s) {
        return Theme.adapt(colorRaw(s));
    }

    static String colorRaw(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder out = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '&' && i + 1 < s.length() && "0123456789abcdefklmnorABCDEFKLMNOR".indexOf(s.charAt(i + 1)) >= 0) {
                out.append('§');
            } else {
                out.append(c);
            }
        }
        String r = out.toString();
        if (r.contains("%key%")) {
            r = r.replace("%key%", CityBuildMenu.keyName());
        }
        return r;
    }

    private static String strip(String s) {
        return color(s).replaceAll("§.", "").trim();
    }

    /** Eigenes Menü-Icon: "citybuildmenu:icons/name" → Bild im gewählten Icon-Stil (null bei "Minecraft-Items"). */
    private static ResourceLocation texOf(String id) {
        return Icons.tex(id);
    }

    /** Farbe des Hauptpunkts, zu dem die Seite gehört (0 = keine). */
    private int sectionColor(int index) {
        int sec = tabSection.get(index);
        if (sec < 0 || sectionList.get(sec).color == null || sectionList.get(sec).color.isBlank()) {
            return 0;
        }
        try {
            return Integer.parseInt(sectionList.get(sec).color.replace("#", ""), 16) & 0xFFFFFF;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static ItemStack itemOf(String id) {
        if (id == null || id.isBlank()) {
            return ItemStack.EMPTY;
        }
        try {
            ResourceLocation rl = ResourceLocation.tryParse(id);
            if (rl != null && BuiltInRegistries.ITEM.containsKey(rl)) {
                return new ItemStack(BuiltInRegistries.ITEM.get(rl));
            }
        } catch (Exception ignored) {
            // ungültige ID
        }
        return new ItemStack(Items.PAPER);
    }
}
