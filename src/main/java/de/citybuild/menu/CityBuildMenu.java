package de.citybuild.menu;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.logging.LogUtils;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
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
            "key.citybuildmenu.open", InputConstants.Type.KEYSYM, InputConstants.KEY_B, "key.categories.citybuildmenu");

    /** Schnelltasten (standardmäßig nicht belegt – unter Steuerung einstellbar). */
    private static final String[][] QUICK = {
            {"shop", "shop"}, {"sellall", "verkaufen"}, {"auction", "ah"}, {"job", "job"},
            {"plot", "gs"}, {"mail", "post"}, {"notes", "nachrichten"}, {"collect", "abholen"}, {"bug", "fehler"}};
    /** Schnellrad: die Taste „<“ links neben Y ist im Modpack frei und gut zu halten. */
    static final KeyMapping WHEEL_KEY = new KeyMapping(
            "key.citybuildmenu.wheel", InputConstants.Type.KEYSYM, net.minecraft.Util.getPlatform() == net.minecraft.Util.OS.WINDOWS
                    ? org.lwjgl.glfw.GLFW.GLFW_KEY_WORLD_2 : org.lwjgl.glfw.GLFW.GLFW_KEY_WORLD_1, "key.categories.citybuildmenu");
    private static final KeyMapping[] QUICK_KEYS = new KeyMapping[QUICK.length];

    static {
        for (int i = 0; i < QUICK.length; i++) {
            QUICK_KEYS[i] = new KeyMapping("key.citybuildmenu.quick." + QUICK[i][0], InputConstants.Type.KEYSYM,
                    InputConstants.UNKNOWN.getValue(), "key.categories.citybuildmenu");
        }
    }

    private static MenuConfig config;
    /** Ticks bis das Menü nach dem ersten Join automatisch aufgeht (-1 = aus). */
    private static int autoOpenDelay = -1;
    private static String autoOpenTab = null;

    public CityBuildMenu(IEventBus modBus, ModContainer container) {
        modBus.addListener(this::onRegisterKeys);
        modBus.addListener(this::onRegisterPayloads);
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterGuiLayersEvent e) -> e.registerAbove(
                net.neoforged.neoforge.client.gui.VanillaGuiLayers.SCOREBOARD_SIDEBAR,
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(MODID, "hud"), (g, delta) -> {
            HudOverlay.render(g, delta);
            if (Minecraft.getInstance().screen == null) {
                BugWindow.renderCountdown(g);
                Camera.render(g);
            }
        }));
        NeoForge.EVENT_BUS.addListener(this::onClientTick);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderLevelStageEvent e) -> {
            if (e.getStage() == net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage.AFTER_LEVEL) {
                Camera.world(Minecraft.getInstance());
            }
            Ghost.render(e);
        });
        NeoForge.EVENT_BUS.addListener(this::onScreenInit);
        NeoForge.EVENT_BUS.addListener(CityBuildMenu::onScreenPre);
        NeoForge.EVENT_BUS.addListener(this::onLogin);
        // Antworten auf Menü-Klicks im Menü zeigen statt im Chat
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientChatReceivedEvent.System e) -> {
            if (!e.isOverlay() && MenuScreen.capture(e.getMessage())) {
                e.setCanceled(true);
            }
        });
        // Anklickbare Befehle im Questbuch: laufen über das Menü, dort erscheint auch die Antwort
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RegisterClientCommandsEvent e) -> e.getDispatcher().register(
                net.minecraft.commands.Commands.literal("smenu").then(net.minecraft.commands.Commands.argument("befehl",
                        com.mojang.brigadier.arguments.StringArgumentType.greedyString()).executes(c -> {
                    String cmd = com.mojang.brigadier.arguments.StringArgumentType.getString(c, "befehl");
                    Minecraft mc = Minecraft.getInstance();
                    net.minecraft.client.gui.screens.Screen from = mc.screen;
                    // /smenu seite <Name> öffnet eine Menü-Seite, alles andere ist ein Server-Befehl
                    mc.execute(() -> {
                        if (cmd.startsWith("seite ")) {
                            openMenu(cmd.substring(6).trim());
                        } else {
                            MenuScreen.openWith(cmd, from);
                        }
                    });
                    return 1;
                }))));
        NeoForge.EVENT_BUS.addListener(PriceTooltip::onTooltip);
        NeoForge.EVENT_BUS.addListener(TabOverlay::onLayer);
        NeoForge.EVENT_BUS.addListener(Figures::onRender);
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Render.Post e) -> {
            BugWindow.renderCountdown(e.getGuiGraphics());
            if (e.getScreen() instanceof InventoryScreen && config().inventoryButton && Badges.total() > 0) {
                drawBadge(e.getGuiGraphics(), 4 + 64 - 4, 4 - 3, Badges.total());
            }
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut e) -> {
            PriceTooltip.clear();
            HudOverlay.clear();
            Badges.clear();
            TabOverlay.clear();
            Live.clear();
            BugWindow.clear();
            Camera.clear();
            Ghost.clear();
        });
    }

    private static String configLang = "";

    public static MenuConfig config() {
        // Sprache gewechselt? Dann das passende Menü (Deutsch/Englisch) laden
        boolean de = Lang.german();
        String want = de ? "de" : "en";
        if (config == null || !want.equals(configLang)) {
            config = MenuConfig.load();
            configLang = want;
        }
        return config;
    }

    /** Öffnet das Menü. Die Config wird dabei jedes Mal neu gelesen, damit Änderungen sofort greifen. */
    public static void openMenu(String tabName) {
        config = MenuConfig.load();
        Minecraft.getInstance().setScreen(new MenuScreen(config, tabName));
    }

    private static void onScreenPre(net.neoforged.neoforge.client.event.ScreenEvent.Init.Pre event) {
        if (event.getScreen() instanceof net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen) {
            ServerEntry.ensure();
        }
    }

    private void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(OPEN_KEY);
        event.register(WHEEL_KEY);
        for (KeyMapping k : QUICK_KEYS) {
            event.register(k);
        }
    }

    private void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        // optional: Server ohne Steamland Core stört das nicht
        event.registrar("1").optional().playToServer(HelloPayload.TYPE, HelloPayload.CODEC, (payload, ctx) -> {
        });
        event.registrar("1").optional().playToServer(ImgUpPayload.TYPE, ImgUpPayload.CODEC, (payload, ctx) -> {
        });
        event.registrar("1").optional().playToServer(BugPayload.TYPE, BugPayload.CODEC, (payload, ctx) -> {
        });
        event.registrar("1").optional().playToServer(ImgReqPayload.TYPE, ImgReqPayload.CODEC, (payload, ctx) -> {
        });
        event.registrar("1").optional().playToClient(ImgDataPayload.TYPE, ImgDataPayload.CODEC, (payload, ctx) -> ctx.enqueueWork(() ->
                RemoteImage.receive(payload.hash(), payload.part(), payload.total(), payload.data())));
        event.registrar("1").optional().playToClient(SchemPayload.TYPE, SchemPayload.CODEC, (payload, ctx) -> ctx.enqueueWork(() ->
                SchemFiles.receive(payload.name(), payload.part(), payload.total(), payload.data())));
        event.registrar("1").optional().playToClient(InfoPayload.TYPE, InfoPayload.CODEC, (payload, ctx) -> ctx.enqueueWork(() -> {
            com.google.gson.JsonObject o;
            try {
                o = com.google.gson.JsonParser.parseString(payload.data()).getAsJsonObject();
            } catch (Exception e) {
                return;
            }
            String type = o.has("type") ? o.get("type").getAsString() : "";
            switch (type) {
                case "version" -> VersionScreen.show(o);
                case "badges" -> Badges.read(o);
                case "tab" -> TabOverlay.read(o);
                case "card" -> PlayerCard.show(o);
                case "ledger" -> LedgerWindow.show(o);
                case "calendar" -> CalendarWindow.show(o);
                case "plotmap" -> PlotMapWindow.show(o);
                case "modcenter" -> ModCenterWindow.show(o);
                case "trophies" -> TrophyWindow.show(o);
                case "dash" -> Live.read(o);
                case "chronicle" -> ChronicleWindow.show(o);
                case "plans" -> PlanWindow.show(o);
                case "bug" -> BugWindow.start();
                case "camera" -> Camera.start();
                case "ghost" -> Ghost.read(o);
                case "diary" -> DiaryWindow.show(o);
                case "palette" -> ColorWindow.show();
                case "sound" -> Sounds.play(o.has("id") ? o.get("id").getAsString() : "");
                case "uploaded" -> UploadScreen.uploaded(o.has("ref") ? o.get("ref").getAsString() : "", o.has("msg") ? o.get("msg").getAsString() : "");
                default -> {
                }
            }
        }));
        event.registrar("1").optional().playToServer(MenuKeyPayload.TYPE, MenuKeyPayload.CODEC, (payload, ctx) -> {
        });
        event.registrar("1").optional().playToServer(DashPayload.TYPE, DashPayload.CODEC, (payload, ctx) -> {
        });
        event.registrar("1").optional().playToClient(PricesPayload.TYPE, PricesPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> PriceTooltip.receive(payload.data())));
        event.registrar("1").optional().playToServer(CfgSetPayload.TYPE, CfgSetPayload.CODEC, (payload, ctx) -> {
        });
        event.registrar("1").optional().playToClient(CfgPayload.TYPE, CfgPayload.CODEC, (payload, ctx) -> ctx.enqueueWork(() -> {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            if (mc.screen instanceof ConfigScreen cs) {
                cs.update(payload.data());
            } else {
                mc.setScreen(new ConfigScreen(payload.data()));
            }
        }));
        event.registrar("1").optional().playToServer(WinClickPayload.TYPE, WinClickPayload.CODEC, (payload, ctx) -> {
        });
        event.registrar("1").optional().playToClient(WinPayload.TYPE, WinPayload.CODEC, (payload, ctx) -> ctx.enqueueWork(() -> {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            // Server-Fenster erscheinen immer im Steamland-Menü, nicht als eigenes Fenster
            MenuScreen host = mc.screen instanceof MenuScreen m ? m
                    : mc.screen instanceof FormScreen f && f.parent() instanceof MenuScreen m2 ? m2 : null;
            if (host == null) {
                config = MenuConfig.load();
                host = new MenuScreen(config, MenuScreen.justClosed() ? MenuScreen.lastTab() : null);
                if (MenuScreen.justClosed()) {
                    host.instant();
                }
            }
            if (mc.screen != host) {
                mc.setScreen(host);
            }
            host.showWin(payload);
        }));
        event.registrar("1").optional().playToServer(FormSendPayload.TYPE, FormSendPayload.CODEC, (payload, ctx) -> {
        });
        event.registrar("1").optional().playToClient(FormPayload.TYPE, FormPayload.CODEC, (payload, ctx) -> ctx.enqueueWork(() -> {
            try {
                net.minecraft.client.Minecraft.getInstance().setScreen(FormScreen.fromServer(payload.data()));
            } catch (Exception e) {
                LOGGER.warn("Eingabe-Fenster vom Server unlesbar", e);
            }
        }));
        event.registrar("1").optional().playToClient(NewsPayload.TYPE, NewsPayload.CODEC, (payload, ctx) -> ctx.enqueueWork(() -> {
            var mc = net.minecraft.client.Minecraft.getInstance();
            if (mc.screen instanceof NewsScreen ns) {
                ns.update(payload.data());
            } else {
                mc.setScreen(new NewsScreen(payload.data()));
            }
        }));
        event.registrar("1").optional().playToClient(RestartPayload.TYPE, RestartPayload.CODEC, (payload, ctx) -> ctx.enqueueWork(() -> {
            if (payload.millis() < 0) {
                RestartScreen.cancel();
            } else {
                net.minecraft.client.Minecraft.getInstance().setScreen(new RestartScreen(payload.millis()));
            }
        }));
        event.registrar("1").optional().playToClient(PerksPayload.TYPE, PerksPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> Theme.setPerks(payload.data())));
        event.registrar("1").optional().playToClient(HudPayload.TYPE, HudPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> HudOverlay.receive(payload.data())));
    }

    /** Name der aktuell eingestellten Menütaste, z. B. "B" oder "M". */
    public static String keyName() {
        return OPEN_KEY.getTranslatedKeyMessage().getString();
    }

    /** Eigene Mod-Version aus der mods.toml (über Reflection, die Versionsklasse liegt nicht im Compile-Pfad). */
    static String version() {
        return net.neoforged.fml.ModList.get().getModContainerById(MODID).map(c -> versionOf(c.getModInfo())).orElse("?");
    }

    static String versionOf(net.neoforged.neoforgespi.language.IModInfo info) {
        try {
            return String.valueOf(net.neoforged.neoforgespi.language.IModInfo.class.getMethod("getVersion").invoke(info));
        } catch (Exception e) {
            return "?";
        }
    }

    private static String sentKey = null;
    private static int keyCheck = 0;

    /** Schickt dem Server die Menütaste, sobald sie sich ändert (Scoreboard & Tipps zeigen dann die richtige Taste). */
    private static void syncKey(Minecraft mc) {
        if (++keyCheck < 40) {
            return;
        }
        keyCheck = 0;
        String key = keyName();
        if (key.equals(sentKey) || mc.getConnection() == null) {
            return;
        }
        try {
            if (sentKey == null && mc.getConnection().hasChannel(HelloPayload.TYPE)) {
                // einmal pro Verbindung: eigene Version melden
                PacketDistributor.sendToServer(new HelloPayload(version()));
            }
            if (mc.getConnection().hasChannel(MenuKeyPayload.TYPE)) {
                PacketDistributor.sendToServer(new MenuKeyPayload(key));
            }
            sentKey = key;
        } catch (Exception e) {
            LOGGER.debug("Menütaste nicht gesendet", e);
            sentKey = key;
        }
    }

    private void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        syncKey(mc);
        BugWindow.tick(mc);
        Camera.tick(mc);
        while (WHEEL_KEY.consumeClick()) {
            if (mc.screen == null) {
                mc.setScreen(new WheelScreen());
            }
        }
        if (mc.player.tickCount % 20 == 0) {
            Perf.second(mc);
        }
        while (OPEN_KEY.consumeClick()) {
            if (mc.screen == null) {
                openMenu(null);
            }
        }
        for (int i = 0; i < QUICK_KEYS.length; i++) {
            while (QUICK_KEYS[i].consumeClick()) {
                if (mc.screen == null && mc.getConnection() != null) {
                    mc.player.connection.sendCommand(QUICK[i][1]);
                }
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

    /** Kleine rote Zahl (z. B. am Menü-Knopf im Inventar). */
    static void drawBadge(net.minecraft.client.gui.GuiGraphics g, int x, int y, int n) {
        var font = Minecraft.getInstance().font;
        String t = n > 99 ? "99+" : String.valueOf(n);
        int w = Math.max(9, font.width(t) + 4);
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        Ui.pill(g, x - w / 2, y, w, 9, 0xFFE0453A);
        g.drawString(font, t, x - font.width(t) / 2, y + 1, 0xFFFFFFFF, false);
        g.pose().popPose();
    }

    private void onScreenInit(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof InventoryScreen && config().inventoryButton) {
            Button button = Button.builder(Component.translatable("citybuildmenu.inventory.button"), b -> openMenu(null))
                    .bounds(4, 4, 64, 20)
                    .tooltip(Tooltip.create(Component.translatable("citybuildmenu.inventory.tooltip", keyName())))
                    .build();
            event.addListener(button);
        }
        if (event.getScreen() instanceof TitleScreen) {
            ServerEntry.ensure();
        }
        if (event.getScreen() instanceof TitleScreen title) {
            String address = Theme.settings().joinAddress;
            if (address == null || address.isBlank()) {
                address = config().serverAddress;
            }
            if (address != null && !address.isBlank()) {
                final String addr = address.trim();
                String name = config().serverName == null || config().serverName.isBlank() ? "Steamland" : config().serverName;
                // Position relativ zur echten Knopfreihe (auch wenn andere Mods sie verschieben):
                // mit deutlichem Abstand ÜBER "Einzelspieler", sonst UNTER der ganzen Reihe.
                int top = -1;
                int bottom = -1;
                int cx = title.width / 2;
                for (var w : event.getListenersList()) {
                    if (w instanceof net.minecraft.client.gui.components.AbstractWidget aw && aw.visible
                            && aw.getX() <= cx && aw.getX() + aw.getWidth() >= cx && aw.getY() > 40) {
                        if (top < 0 || aw.getY() < top) {
                            top = aw.getY();
                        }
                        bottom = Math.max(bottom, aw.getY() + aw.getHeight());
                    }
                    if (w instanceof Button btn && btn.getMessage().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents tc
                            && tc.getKey().equals("menu.singleplayer")) {
                        top = btn.getY();
                    }
                }
                if (top < 0) {
                    top = title.height / 4 + 48;
                }
                int y = top - 20 - 14;
                int bx = cx - 100;
                int bw = 200;
                if (fancyLayout()) {
                    // Steamland-Startmenü (FancyMenu): erster Knopf der Messing-Leiste unten links
                    SteamButton join = new SteamButton(18, title.height - 62, 144, 20, Component.translatable("citybuildmenu.join", name), b -> {
                        ServerData data = new ServerData(name, addr, ServerData.Type.OTHER);
                        ConnectScreen.startConnecting(title, Minecraft.getInstance(), ServerAddress.parseString(addr), data, false, null);
                    });
                    join.setTooltip(Tooltip.create(Component.translatable("citybuildmenu.join.tooltip", addr)));
                    event.addListener(join);
                    return;
                }
                if (y < 78) {
                    // zu wenig Platz unter dem Logo -> unter die Knopfreihe
                    y = (bottom > 0 ? bottom : top + 96) + 10;
                    if (y + 20 > title.height - 12) {
                        y = Math.max(4, top - 24);
                    }
                }
                Button join = Button.builder(Component.translatable("citybuildmenu.join", name).withStyle(net.minecraft.ChatFormatting.GOLD), b -> {
                            ServerData data = new ServerData(name, addr, ServerData.Type.OTHER);
                            ConnectScreen.startConnecting(title, Minecraft.getInstance(), ServerAddress.parseString(addr), data, false, null);
                        })
                        .bounds(bx, y, bw, 20)
                        .tooltip(Tooltip.create(Component.translatable("citybuildmenu.join.tooltip", addr)))
                        .build();
                event.addListener(join);
            }
        }
    }

    /** Knopf im Stil der Steamland-Startmenü-Leiste (Pflaume/Messing, wie die FancyMenu-Texturen). */
    static final class SteamButton extends Button {
        SteamButton(int x, int y, int w, int h, Component msg, OnPress press) {
            super(x, y, w, h, msg, press, DEFAULT_NARRATION);
        }

        @Override
        protected void renderWidget(net.minecraft.client.gui.GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            boolean hov = isHoveredOrFocused() && this.active;
            int x = getX(), y = getY(), w = getWidth(), h = getHeight();
            int top = hov ? 0xFFE3A64E : 0xFF5B3550, bot = hov ? 0xFFA9652A : 0xFF3E2238;
            int hi = hov ? 0xFFFFE6A6 : 0xFFD9A24C, lo = hov ? 0xFF6E3A18 : 0xFF7A4A24, ol = 0xFF1E0F22;
            g.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, top, bot);
            g.fill(x + 1, y, x + w - 1, y + 1, ol);
            g.fill(x + 1, y + h - 1, x + w - 1, y + h, ol);
            g.fill(x, y + 1, x + 1, y + h - 1, ol);
            g.fill(x + w - 1, y + 1, x + w, y + h - 1, ol);
            g.fill(x + 1, y + 1, x + w - 1, y + 2, hi);
            g.fill(x + 1, y + 1, x + 2, y + h - 1, hi);
            g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, lo);
            g.fill(x + w - 2, y + 1, x + w - 1, y + h - 1, lo);
            net.minecraft.client.gui.Font font = Minecraft.getInstance().font;
            String label = getMessage().getString();
            int tw = font.width(label);
            int tx = x + (w - tw) / 2, ty = y + (h - 8) / 2;
            if (hov) {
                g.drawString(font, label, tx, ty, 0xFF2A1530, false);
            } else {
                g.drawString(font, label, tx, ty, 0xFFFFD66E, true);
            }
        }
    }

    private static Boolean fancyLayout;

    /** Ist FancyMenu da und unser Steamland-Startmenü-Layout aktiv? */
    static boolean fancyLayout() {
        if (fancyLayout == null) {
            java.nio.file.Path f = net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get().resolve("fancymenu/customization/steamland_titlescreen.txt");
            boolean on = false;
            if (net.neoforged.fml.ModList.get().isLoaded("fancymenu") && java.nio.file.Files.exists(f)) {
                try {
                    on = java.nio.file.Files.readString(f).contains("is_enabled = true");
                } catch (Exception e) {
                    on = false;
                }
            }
            fancyLayout = on;
        }
        return fancyLayout;
    }

    private void onLogin(ClientPlayerNetworkEvent.LoggingIn event) {
        Perf.distantHorizons();
        sentKey = null;
        keyCheck = 35;
        config = MenuConfig.load();
        configLang = Lang.german() ? "de" : "en";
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
