package de.citybuild.menu;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.logging.LogUtils;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;

/**
 * CityBuild Menü – reine Client-Mod.
 * Öffnet ein Fenster mit Tabs, Buttons und Tutorials. Alle Inhalte kommen aus config/citybuild-menu.json.
 * Buttons schicken ganz normale Befehle an den Server, deshalb muss auf dem Server nichts installiert werden.
 */
@Mod(value = CityBuildMenu.MODID, dist = Dist.CLIENT)
public class CityBuildMenu {
    public static final String MODID = "citybuildmenu";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final KeyMapping OPEN_KEY = new KeyMapping(
            "key.citybuildmenu.open", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, "key.categories.citybuildmenu");

    private static MenuConfig config;
    /** Ticks bis das Menü nach dem ersten Join automatisch aufgeht (-1 = aus). */
    private static int autoOpenDelay = -1;
    private static String autoOpenTab = null;

    public CityBuildMenu(IEventBus modBus, ModContainer container) {
        modBus.addListener(this::onRegisterKeys);
        NeoForge.EVENT_BUS.addListener(this::onClientTick);
        NeoForge.EVENT_BUS.addListener(this::onScreenInit);
        NeoForge.EVENT_BUS.addListener(this::onLogin);
    }

    public static MenuConfig config() {
        if (config == null) {
            config = MenuConfig.load();
        }
        return config;
    }

    /** Öffnet das Menü. Die Config wird dabei jedes Mal neu gelesen, damit Änderungen sofort greifen. */
    public static void openMenu(String tabName) {
        config = MenuConfig.load();
        Minecraft.getInstance().setScreen(new MenuScreen(config, tabName));
    }

    private void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(OPEN_KEY);
    }

    private void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        while (OPEN_KEY.consumeClick()) {
            if (mc.screen == null) {
                openMenu(null);
            }
        }
        if (autoOpenDelay > 0) {
            autoOpenDelay--;
            if (autoOpenDelay == 0) {
                if (mc.screen == null) {
                    openMenu(autoOpenTab);
                    autoOpenDelay = -1;
                } else {
                    autoOpenDelay = 20; // gerade ist ein anderes Fenster offen – später nochmal versuchen
                }
            }
        }
    }

    private void onScreenInit(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof InventoryScreen && config().inventoryButton) {
            Button button = Button.builder(Component.literal("☰ Menü"), b -> openMenu(null))
                    .bounds(4, 4, 64, 20)
                    .tooltip(Tooltip.create(Component.literal("CityBuild-Menü öffnen (Taste " + OPEN_KEY.getTranslatedKeyMessage().getString() + ")")))
                    .build();
            event.addListener(button);
        }
    }

    private void onLogin(ClientPlayerNetworkEvent.LoggingIn event) {
        config = MenuConfig.load();
        String server = MenuState.currentServerKey();
        if (!config.serverMatches(server)) {
            return;
        }
        if (config.showOnFirstJoin && !MenuState.wasShown(server)) {
            MenuState.markShown(server);
            autoOpenTab = config.firstJoinTab;
            autoOpenDelay = 60;
        }
    }
}
