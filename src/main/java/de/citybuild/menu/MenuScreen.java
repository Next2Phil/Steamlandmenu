package de.citybuild.menu;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Das eigentliche Menüfenster: Tabs links, Text oben rechts (scrollbar), Buttons unten rechts. */
public class MenuScreen extends Screen {
    private static final int TAB_W = 110;
    private static final int HEADER_H = 24;
    private static final int COLOR_PANEL = 0xE6101018;
    private static final int COLOR_HEADER = 0xFF2B1D08;
    private static final int COLOR_BORDER = 0xFFC8962E;
    private static final int COLOR_TEXT = 0xFFE6E6E6;
    private static final int COLOR_TITLE = 0xFFFFC94D;

    private static int lastTab = 0;

    private final MenuConfig config;
    private final List<MenuConfig.Tab> tabs = new ArrayList<>();
    private final List<ItemStack> tabIcons = new ArrayList<>();
    private int currentTab;
    private int scroll;

    private int left;
    private int top;
    private int panelW;
    private int panelH;
    private int tabH;
    private int textX;
    private int textY;
    private int textW;
    private int textH;
    private List<FormattedCharSequence> lines = new ArrayList<>();

    public MenuScreen(MenuConfig config, String openTab) {
        super(Component.literal(color(config.title)));
        this.config = config;
        Minecraft mc = Minecraft.getInstance();
        boolean admin = mc.player != null && mc.player.hasPermissions(2);
        for (MenuConfig.Tab tab : config.tabs) {
            if (!tab.adminOnly || admin) {
                tabs.add(tab);
                tabIcons.add(iconOf(tab.icon));
            }
        }
        if (tabs.isEmpty()) {
            MenuConfig.Tab info = new MenuConfig.Tab();
            info.name = "Info";
            info.title = "Info";
            info.text.add("Keine Tabs verfügbar.");
            tabs.add(info);
            tabIcons.add(new ItemStack(Items.PAPER));
        }
        int wanted = indexOf(openTab);
        this.currentTab = wanted >= 0 ? wanted : Math.min(lastTab, tabs.size() - 1);
    }

    // ------------------------------------------------------------------ Aufbau

    @Override
    protected void init() {
        panelW = Math.min(440, this.width - 16);
        panelH = Math.min(270, this.height - 16);
        left = (this.width - panelW) / 2;
        top = (this.height - panelH) / 2;

        // Tabs links
        int tabAreaTop = top + HEADER_H + 4;
        int tabAreaH = panelH - HEADER_H - 10;
        tabH = Math.max(12, Math.min(20, tabAreaH / Math.max(1, tabs.size())));
        for (int i = 0; i < tabs.size(); i++) {
            final int index = i;
            String label = (tabH >= 18 ? "     " : "") + color(tabs.get(i).name);
            Button tabButton = Button.builder(Component.literal(label), b -> selectTab(index))
                    .bounds(left + 6, tabAreaTop + i * tabH, TAB_W, tabH - 1)
                    .build();
            tabButton.active = i != currentTab; // aktiver Tab erscheint "gedrückt"
            addRenderableWidget(tabButton);
        }

        // Schließen-Button oben rechts
        addRenderableWidget(Button.builder(Component.literal("✕"), b -> onClose())
                .bounds(left + panelW - 22, top + 4, 16, 16)
                .tooltip(Tooltip.create(Component.literal("Schließen")))
                .build());

        // Inhalt rechts
        MenuConfig.Tab tab = tabs.get(currentTab);
        int contentX = left + TAB_W + 16;
        int contentW = panelW - TAB_W - 24;
        int cols = contentW >= 270 ? 3 : 2;
        int gap = 4;
        int bw = (contentW - (cols - 1) * gap) / cols;
        int maxButtons = cols * 4;
        int count = Math.min(tab.buttons.size(), maxButtons);
        int rows = (count + cols - 1) / cols;
        int buttonsTop = top + panelH - 8 - rows * 22;

        for (int i = 0; i < count; i++) {
            MenuConfig.Btn btn = tab.buttons.get(i);
            int x = contentX + (i % cols) * (bw + gap);
            int y = buttonsTop + (i / cols) * 22;
            Button.Builder builder = Button.builder(Component.literal(color(btn.label)), b -> runAction(btn))
                    .bounds(x, y, bw, 20);
            if (!btn.tooltip.isBlank()) {
                builder.tooltip(Tooltip.create(Component.literal(color(btn.tooltip))));
            }
            addRenderableWidget(builder.build());
        }

        textX = contentX;
        textY = top + HEADER_H + 20;
        textW = contentW;
        textH = Math.max(10, buttonsTop - 6 - textY);
        lines = new ArrayList<>();
        for (String raw : tab.text) {
            if (raw == null || raw.isEmpty()) {
                lines.add(FormattedCharSequence.EMPTY);
            } else {
                lines.addAll(this.font.split(Component.literal(color(raw)), textW));
            }
        }
        clampScroll();
    }

    private void selectTab(int index) {
        if (index < 0 || index >= tabs.size()) {
            return;
        }
        currentTab = index;
        lastTab = index;
        scroll = 0;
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
        return -1;
    }

    // ------------------------------------------------------------------ Aktionen

    private void runAction(MenuConfig.Btn btn) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        String type = btn.type.toLowerCase(Locale.ROOT);
        String value = btn.value;
        switch (type) {
            case "chat" -> mc.setScreen(new ChatScreen(value));
            case "url" -> {
                if (!value.isBlank()) {
                    Util.getPlatform().openUri(value);
                }
            }
            case "tab" -> selectTab(indexOf(value));
            case "advancements" -> mc.setScreen(new AdvancementsScreen(mc.player.connection.getAdvancements()));
            case "close" -> onClose();
            default -> {
                String command = value.startsWith("/") ? value.substring(1) : value;
                if (!command.isBlank()) {
                    mc.player.connection.sendCommand(command);
                }
                if (btn.close) {
                    onClose();
                }
            }
        }
    }

    // ------------------------------------------------------------------ Zeichnen

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        g.fill(left, top, left + panelW, top + panelH, COLOR_PANEL);
        g.fill(left + 1, top + 1, left + panelW - 1, top + HEADER_H, COLOR_HEADER);
        g.renderOutline(left, top, panelW, panelH, COLOR_BORDER);
        g.fill(left + TAB_W + 10, top + HEADER_H + 4, left + TAB_W + 11, top + panelH - 6, 0x60FFFFFF);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        Minecraft mc = Minecraft.getInstance();

        // Kopfzeile
        g.drawString(this.font, this.title, left + 8, top + 8, 0xFFFFFFFF);
        if (!config.subtitle.isBlank()) {
            int tw = this.font.width(this.title);
            g.drawString(this.font, Component.literal(color(config.subtitle)), left + 14 + tw, top + 8, 0xFFAAAAAA);
        }
        if (mc.getConnection() != null) {
            String online = "§7Online: §a" + mc.getConnection().getOnlinePlayers().size();
            g.drawString(this.font, online, left + panelW - 28 - this.font.width(online), top + 8, 0xFFFFFFFF);
        }

        // Tab-Icons
        if (tabH >= 18) {
            int tabAreaTop = top + HEADER_H + 4;
            for (int i = 0; i < tabs.size(); i++) {
                g.renderItem(tabIcons.get(i), left + 9, tabAreaTop + i * tabH + (tabH - 1 - 16) / 2);
            }
        }

        // Inhalt
        MenuConfig.Tab tab = tabs.get(currentTab);
        g.drawString(this.font, Component.literal(color(tab.title)), textX, top + HEADER_H + 6, COLOR_TITLE);
        int lineH = this.font.lineHeight + 2;
        int visible = Math.max(1, textH / lineH);
        for (int i = 0; i < visible && i + scroll < lines.size(); i++) {
            g.drawString(this.font, lines.get(i + scroll), textX, textY + i * lineH, COLOR_TEXT, false);
        }
        if (lines.size() > visible) {
            String hint = "§8Mausrad ▲▼ (" + (scroll + 1) + "/" + (lines.size() - visible + 1) + ")";
            g.drawString(this.font, hint, left + panelW - 10 - this.font.width(hint), top + HEADER_H + 6, 0xFFFFFFFF);
        }

        // Fußzeile
        if (!config.footer.isBlank()) {
            String footer = color(config.footer).replace("%key%", CityBuildMenu.OPEN_KEY.getTranslatedKeyMessage().getString());
            g.drawCenteredString(this.font, footer, this.width / 2, top + panelH + 3, 0xFFAAAAAA);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (mouseX >= textX && mouseX <= textX + textW && mouseY >= textY - 12 && mouseY <= textY + textH) {
            scroll -= (int) Math.signum(scrollY) * 2;
            clampScroll();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (CityBuildMenu.OPEN_KEY.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void clampScroll() {
        int lineH = this.font.lineHeight + 2;
        int visible = Math.max(1, textH / lineH);
        int max = Math.max(0, lines.size() - visible);
        scroll = Math.max(0, Math.min(scroll, max));
    }

    // ------------------------------------------------------------------ Hilfen

    /** Erlaubt &-Farbcodes in der Config (&6 = gold, &l = fett, ...). */
    static String color(String s) {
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
        return out.toString();
    }

    private static String strip(String s) {
        return color(s).replaceAll("§.", "").trim();
    }

    private static ItemStack iconOf(String id) {
        try {
            ResourceLocation rl = ResourceLocation.tryParse(id);
            if (rl != null && BuiltInRegistries.ITEM.containsKey(rl)) {
                Item item = BuiltInRegistries.ITEM.get(rl);
                return new ItemStack(item);
            }
        } catch (Exception ignored) {
            // ungültige ID -> Ersatz-Icon
        }
        return new ItemStack(Items.PAPER);
    }
}
