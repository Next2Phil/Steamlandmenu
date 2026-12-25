package de.citybuild.menu;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Schnellrad: Taste halten, mit der Maus auf ein Feld zeigen, loslassen. Kurz getippt bleibt es offen,
 * dann wählt ein Klick (oder die Tasten 1 bis 8). Welche acht Funktionen darauf liegen, stellt jeder selbst ein.
 */
public class WheelScreen extends Screen {
    static final int SLOTS = 8;
    static final String[] DEFAULT = {"command|abholen", "command|shop", "command|ah", "command|job", "command|gs", "command|bank", "command|wegweiser", "command|post"};
    private static final int RADIUS = 80, BOX_W = 92, BOX_H = 34, DEAD = 16;

    private final MenuScreen menu;
    private final List<MenuConfig.Btn> slots;
    private final long openedAt = System.currentTimeMillis();
    private boolean sticky;
    private int hover = -1;

    WheelScreen() {
        super(Component.literal(Lang.tr("citybuildmenu.wheel.title")));
        menu = new MenuScreen(CityBuildMenu.config(), null);
        slots = slots(menu);
    }

    /** Aus dem Menü geöffnet: niemand hält die Taste, also bleibt das Rad offen. */
    WheelScreen sticky() {
        sticky = true;
        return this;
    }

    static String key(MenuConfig.Btn b) {
        return b.type + "|" + b.value;
    }

    /** Belegung der acht Felder (null = frei oder Funktion gibt es nicht mehr). */
    static List<MenuConfig.Btn> slots(MenuScreen menu) {
        List<MenuConfig.Btn> known = menu.allButtons(), out = new ArrayList<>();
        List<String> keys = Theme.settings().wheel;
        for (int i = 0; i < SLOTS; i++) {
            String k = keys != null && i < keys.size() ? keys.get(i) : "";
            out.add(known.stream().filter(b -> key(b).equals(k)).findFirst().orElse(null));
        }
        return out;
    }

    static void set(int slot, MenuConfig.Btn b) {
        List<String> keys = new ArrayList<>(Theme.settings().wheel == null ? List.of() : Theme.settings().wheel);
        while (keys.size() < SLOTS) {
            keys.add("");
        }
        keys.set(slot, b == null ? "" : key(b));
        Theme.settings().wheel = keys;
        Theme.save();
    }

    /** Breiter als hoch, damit sich die breiten Felder nicht überdecken (auf schmalen Bildschirmen so weit es geht). */
    private double stretch() {
        return Math.max(1, Math.min(1.75, (this.width - BOX_W - 8) / 2.0 / RADIUS));
    }

    private int slotX(int i) {
        return this.width / 2 + (int) Math.round(Math.sin(Math.PI * 2 * i / SLOTS) * RADIUS * stretch());
    }

    private int slotY(int i) {
        return this.height / 2 - (int) Math.round(Math.cos(Math.PI * 2 * i / SLOTS) * RADIUS);
    }

    /** Feld unter der Maus: genau getroffen, sonst die Richtung vom Mittelpunkt aus. */
    private int slotAt(double mx, double my) {
        for (int i = 0; i < SLOTS; i++) {
            if (Math.abs(mx - slotX(i)) <= BOX_W / 2.0 && Math.abs(my - slotY(i)) <= BOX_H / 2.0) {
                return i;
            }
        }
        double dx = (mx - this.width / 2.0) / stretch(), dy = my - this.height / 2.0;
        if (Math.hypot(dx, dy) < DEAD) {
            return -1;
        }
        return Math.floorMod((int) Math.round(Math.atan2(dx, -dy) / (Math.PI * 2) * SLOTS), SLOTS);
    }

    private static boolean held() {
        InputConstants.Key k = CityBuildMenu.WHEEL_KEY.getKey();
        long win = Minecraft.getInstance().getWindow().getWindow();
        if (k.getType() == InputConstants.Type.MOUSE) {
            return GLFW.glfwGetMouseButton(win, k.getValue()) == GLFW.GLFW_PRESS;
        }
        return k.getValue() >= 0 && InputConstants.isKeyDown(win, k.getValue());
    }

    @Override
    public void tick() {
        if (sticky || held()) {
            return;
        }
        if (System.currentTimeMillis() - openedAt < 250 && hover < 0) {
            sticky = true; // nur kurz getippt
        } else {
            choose(hover);
        }
    }

    private void choose(int slot) {
        Minecraft mc = Minecraft.getInstance();
        MenuConfig.Btn b = slot < 0 ? null : slots.get(slot);
        if (b == null) {
            mc.setScreen(slot < 0 ? null : new WheelWindow(null));
            return;
        }
        mc.setScreen(menu.instant());
        menu.quick(b);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        choose(slotAt(mx, my));
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key >= 49 && key < 49 + SLOTS) {
            choose(key - 49);
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        g.fill(0, 0, this.width, this.height, 0x60000000);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g, mx, my, pt);
        Theme t = Theme.c();
        int acc = Theme.accent(CityBuildMenu.config().accent());
        hover = slotAt(mx, my);
        float in = Theme.settings().uiAnim ? Ui.since(openedAt, 140) : 1f;
        int cx = this.width / 2, cy = this.height / 2;
        for (int i = 0; i < SLOTS; i++) {
            MenuConfig.Btn b = slots.get(i);
            int x = cx + Math.round((slotX(i) - cx) * in) - BOX_W / 2, y = cy + Math.round((slotY(i) - cy) * in) - BOX_H / 2;
            boolean hov = i == hover;
            Ui.round(g, x, y, BOX_W, BOX_H, 4, Ui.fade(hov ? t.btnHover : t.panel, hov ? 1f : 0.92f));
            Ui.outline(g, x, y, BOX_W, BOX_H, 4, hov ? 0xFF000000 | acc : t.border | 0xFF000000);
            if (b == null) {
                Ui.center(g, this.font, "§8+", x + BOX_W / 2, y + BOX_H / 2 - 4, t.muted);
                continue;
            }
            var tex = Icons.action(b);
            if (tex != null) {
                Icons.smooth(tex);
                com.mojang.blaze3d.systems.RenderSystem.enableBlend();
                g.blit(tex, x + BOX_W / 2 - 8, y + 3, 16, 16, 0, 0, 64, 64, 64, 64);
            } else {
                ItemStack st = HudOverlay.icon(b.icon);
                g.renderItem(st, x + BOX_W / 2 - 8, y + 3);
            }
            String name = WinView.fit(this.font, MenuScreen.plain(b.label), BOX_W - 8);
            Ui.center(g, this.font, name, x + BOX_W / 2, y + 22, hov ? t.tabSelected : t.btnText);
        }
        // Mitte: was passiert beim Loslassen?
        MenuConfig.Btn h = hover < 0 ? null : slots.get(hover);
        String line = h != null ? MenuScreen.plain(h.tooltip) : hover >= 0 ? Lang.tr("citybuildmenu.wheel.free")
                : Lang.tr(sticky ? "citybuildmenu.wheel.click" : "citybuildmenu.wheel.hold");
        int y = cy + RADIUS + BOX_H / 2 + 10;
        for (var l : this.font.split(Component.literal(line), 300)) {
            g.drawString(this.font, l, cx - this.font.width(l) / 2, y, 0xFFE8E4EE, true);
            y += 10;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
