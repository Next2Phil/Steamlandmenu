package de.citybuild.menu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

/**
 * Einstellungen von Simple Voice Chat im Steamland-Stil. Der Voice-Chat ist keine Pflicht-Abhängigkeit:
 * alles läuft über Reflection, fehlt die Mod (oder ändert sie sich), zeigt das Fenster einen Hinweis
 * und bietet die Original-Einstellungen an, soweit vorhanden.
 */
public class VoiceSettingsScreen extends Screen {
    private final Screen parent;
    private int left, top, panelW, panelH;
    private String msg = "";
    private long msgAt;

    public VoiceSettingsScreen(Screen parent) {
        super(Component.literal(Lang.tr("citybuildmenu.voice.title")));
        this.parent = parent;
    }

    // ------------------------------------------------------------ Zugriff auf Simple Voice Chat

    /** Kleine Hülle um die Konfiguration von Simple Voice Chat (de.maxhenkel.voicechat). */
    static final class Vc {
        private Vc() {
        }

        static boolean present() {
            return config() != null;
        }

        static Object config() {
            try {
                return Class.forName("de.maxhenkel.voicechat.VoicechatClient").getField("CLIENT_CONFIG").get(null);
            } catch (Throwable t) {
                return null;
            }
        }

        static Object entry(String name) {
            try {
                Object c = config();
                if (c == null) {
                    return null;
                }
                Field f = c.getClass().getField(name);
                return f.get(c);
            } catch (Throwable t) {
                return null;
            }
        }

        private static Method m(Object o, String name, Class<?>... args) throws ReflectiveOperationException {
            Method mm = Class.forName("de.maxhenkel.voicechat.configbuilder.entry.ConfigEntry", false, o.getClass().getClassLoader())
                    .getMethod(name, args);
            return mm;
        }

        static Object get(String name) {
            Object e = entry(name);
            if (e == null) {
                return null;
            }
            try {
                return m(e, "get").invoke(e);
            } catch (Throwable t) {
                return null;
            }
        }

        static boolean set(String name, Object value) {
            Object e = entry(name);
            if (e == null) {
                return false;
            }
            try {
                m(e, "set", Object.class).invoke(e, value);
                m(e, "save").invoke(e);
                return true;
            } catch (Throwable t) {
                CityBuildMenu.LOGGER.warn("Voice-Chat-Einstellung {} nicht setzbar", name, t);
                return false;
            }
        }

        static Object range(String name, boolean max) {
            Object e = entry(name);
            if (e == null) {
                return null;
            }
            try {
                return e.getClass().getMethod(max ? "getMax" : "getMin").invoke(e);
            } catch (Throwable t) {
                return null;
            }
        }

        static boolean bool(String name) {
            return Boolean.TRUE.equals(get(name));
        }

        /** Stumm / Voice-Chat aus über den Zustand (meldet es auch dem Server), sonst direkt in der Datei. */
        static Object state() {
            try {
                return Class.forName("de.maxhenkel.voicechat.voice.client.ClientManager").getMethod("getPlayerStateManager").invoke(null);
            } catch (Throwable t) {
                return null;
            }
        }

        static boolean stateFlag(String getter, String entry) {
            Object s = state();
            if (s != null) {
                try {
                    return (Boolean) s.getClass().getMethod(getter).invoke(s);
                } catch (Throwable ignored) {
                }
            }
            return bool(entry);
        }

        static void setStateFlag(String setter, String entry, boolean v) {
            Object s = state();
            if (s != null) {
                try {
                    s.getClass().getMethod(setter, boolean.class).invoke(s, v);
                    return;
                } catch (Throwable ignored) {
                }
            }
            set(entry, v);
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        static boolean cycleEnum(String name) {
            Object cur = get(name);
            if (!(cur instanceof Enum<?> en)) {
                return false;
            }
            Object[] all = en.getDeclaringClass().getEnumConstants();
            Object next = all[(en.ordinal() + 1) % all.length];
            boolean ok = set(name, next);
            if (ok && name.equals("audioType")) {
                try {
                    Object client = Class.forName("de.maxhenkel.voicechat.voice.client.ClientManager").getMethod("getClient").invoke(null);
                    if (client != null) {
                        client.getClass().getMethod("reloadAudio").invoke(client);
                    }
                } catch (Throwable ignored) {
                }
            }
            return ok;
        }

        /** Öffnet einen Bildschirm von Simple Voice Chat; mit parent-Argument wenn möglich. */
        static boolean open(String cls, Screen parent) {
            try {
                Class<?> c = Class.forName("de.maxhenkel.voicechat.gui." + cls);
                Object s;
                try {
                    s = c.getConstructor(Screen.class).newInstance(parent);
                } catch (NoSuchMethodException e) {
                    s = c.getConstructor().newInstance();
                }
                Minecraft.getInstance().setScreen((Screen) s);
                return true;
            } catch (Throwable t) {
                CityBuildMenu.LOGGER.warn("Voice-Chat-Fenster {} nicht verfügbar", cls, t);
                return false;
            }
        }

        static boolean openGroups() {
            Object s = state();
            try {
                Object group = s == null ? null : s.getClass().getMethod("getGroup").invoke(s);
                if (group != null) {
                    Class<?> gc = Class.forName("de.maxhenkel.voicechat.gui.group.GroupScreen");
                    Minecraft.getInstance().setScreen((Screen) gc.getConstructor(group.getClass()).newInstance(group));
                    return true;
                }
            } catch (Throwable ignored) {
            }
            return open("group.JoinGroupScreen", null);
        }
    }

    // ------------------------------------------------------------ Fenster

    private static String onOff(boolean b) {
        return b ? "§a" + Lang.tr("citybuildmenu.hudset.on") : "§c" + Lang.tr("citybuildmenu.hudset.off");
    }

    private static double num(String name, double def) {
        Object v = Vc.get(name);
        return v instanceof Number n ? n.doubleValue() : def;
    }

    private static double clamp(String name, double v, double lo, double hi) {
        Object mn = Vc.range(name, false), mx = Vc.range(name, true);
        double a = mn instanceof Number n ? n.doubleValue() : lo;
        double b = mx instanceof Number n ? n.doubleValue() : hi;
        return Math.max(a, Math.min(b, v));
    }

    private void stepDouble(String name, double step, double lo, double hi) {
        double v = Math.round(clamp(name, num(name, 0) + step, lo, hi) * 100) / 100.0;
        Vc.set(name, v);
    }

    private void note(String m) {
        msg = m;
        msgAt = System.currentTimeMillis();
    }

    @Override
    protected void init() {
        panelW = Math.min(300, this.width - 16);
        int accent = 0xE0A54A;
        int x0 = (this.width - panelW) / 2;
        left = x0;
        int x = x0 + 8, bw = panelW - 16, half = (bw - 4) / 2, third = (bw - 8) / 3, bh = 16, gap = 3;
        if (!Vc.present()) {
            panelH = 110;
            top = Math.max(8, (this.height - panelH) / 2);
            addRenderableWidget(new FlatButton(x, top + panelH - 24, bw, bh, Component.literal("§a" + Lang.tr("citybuildmenu.hudset.done")),
                    new ItemStack(Items.LIME_DYE), FlatButton.Style.ACTION, accent, this::onClose));
            return;
        }
        // Höhe vorab schätzen, damit das Fenster mittig sitzt
        top = Math.max(8, (this.height - (26 + 15 * (bh + gap) + 18)) / 2);
        int y = top + 26;

        // Grundschalter
        boolean disabled = Vc.stateFlag("isDisabled", "disabled");
        boolean muted = Vc.stateFlag("isMuted", "muted");
        add(x, y, half, bh, Lang.tr("citybuildmenu.voice.enabled") + ": " + onOff(!disabled), Items.NOTE_BLOCK, accent,
                () -> Vc.setStateFlag("setDisabled", "disabled", !disabled), "citybuildmenu.voice.enabled.tip");
        add(x + half + 4, y, half, bh, Lang.tr("citybuildmenu.voice.mic") + ": " + (muted ? "§c" + Lang.tr("citybuildmenu.voice.muted") : "§a" + Lang.tr("citybuildmenu.voice.open")),
                muted ? Items.GRAY_DYE : Items.LIME_DYE, accent, () -> Vc.setStateFlag("setMuted", "muted", !muted), "citybuildmenu.voice.mic.tip");
        y += bh + gap;

        // Sprechen: Taste oder Stimme
        Object type = Vc.get("microphoneActivationType");
        boolean ptt = type != null && type.toString().equals("PTT");
        add(x, y, bw, bh, Lang.tr("citybuildmenu.voice.activation") + ": §f" + Lang.tr(ptt ? "citybuildmenu.voice.ptt" : "citybuildmenu.voice.vad"),
                Items.LEVER, accent, () -> Vc.cycleEnum("microphoneActivationType"), "citybuildmenu.voice.activation.tip");
        y += bh + gap;
        if (!ptt) {
            double th = num("voiceActivationThreshold", -50);
            stepper(x, y, third, bh, accent, Lang.tr("citybuildmenu.voice.threshold") + " §f" + Math.round(th) + " dB", Items.SCULK_SENSOR,
                    () -> stepDouble("voiceActivationThreshold", -5, -127, 0), () -> stepDouble("voiceActivationThreshold", 5, -127, 0),
                    () -> Vc.set("voiceActivationThreshold", -50.0), "citybuildmenu.voice.threshold.tip");
            y += bh + gap;
        }

        // Lautstärken
        double vol = num("voiceChatVolume", 1);
        stepper(x, y, third, bh, accent, Lang.tr("citybuildmenu.voice.volume") + " §f" + Math.round(vol * 100) + "%", Items.JUKEBOX,
                () -> stepDouble("voiceChatVolume", -0.1, 0, 2), () -> stepDouble("voiceChatVolume", 0.1, 0, 2),
                () -> Vc.set("voiceChatVolume", 1.0), "citybuildmenu.voice.volume.tip");
        y += bh + gap;
        double gain = num("microphoneGain", 1);
        stepper(x, y, third, bh, accent, Lang.tr("citybuildmenu.voice.gain") + " §f" + Math.round(gain * 100) + "%", Items.GOAT_HORN,
                () -> stepDouble("microphoneGain", -0.1, 0, 10), () -> stepDouble("microphoneGain", 0.1, 0, 10),
                () -> Vc.set("microphoneGain", 1.0), "citybuildmenu.voice.gain.tip");
        y += bh + gap;

        // Klang
        add(x, y, half, bh, Lang.tr("citybuildmenu.voice.denoiser") + ": " + onOff(Vc.bool("denoiser")), Items.WHITE_WOOL, accent,
                () -> Vc.set("denoiser", !Vc.bool("denoiser")), "citybuildmenu.voice.denoiser.tip");
        add(x + half + 4, y, half, bh, Lang.tr("citybuildmenu.voice.agc") + ": " + onOff(Vc.bool("agc")), Items.COMPARATOR, accent,
                () -> Vc.set("agc", !Vc.bool("agc")), "citybuildmenu.voice.agc.tip");
        y += bh + gap;
        Object at = Vc.get("audioType");
        String atName = at == null ? "?" : Lang.tr("citybuildmenu.voice.audio." + at.toString().toLowerCase(java.util.Locale.ROOT));
        add(x, y, bw, bh, Lang.tr("citybuildmenu.voice.audio") + ": §f" + atName, Items.BELL, accent,
                () -> Vc.cycleEnum("audioType"), "citybuildmenu.voice.audio.tip");
        y += bh + gap;

        // Anzeige
        add(x, y, half, bh, Lang.tr("citybuildmenu.voice.icons") + ": " + onOff(!Vc.bool("hideIcons")), Items.ITEM_FRAME, accent,
                () -> Vc.set("hideIcons", !Vc.bool("hideIcons")), "citybuildmenu.voice.icons.tip");
        add(x + half + 4, y, half, bh, Lang.tr("citybuildmenu.voice.nametag") + ": " + onOff(Vc.bool("showNametagIcons")), Items.NAME_TAG, accent,
                () -> Vc.set("showNametagIcons", !Vc.bool("showNametagIcons")), null);
        y += bh + gap;
        add(x, y, half, bh, Lang.tr("citybuildmenu.voice.hud") + ": " + onOff(Vc.bool("showHudIcons")), Items.SPYGLASS, accent,
                () -> Vc.set("showHudIcons", !Vc.bool("showHudIcons")), null);
        add(x + half + 4, y, half, bh, Lang.tr("citybuildmenu.voice.grouphud") + ": " + onOff(Vc.bool("showGroupHud")), Items.PLAYER_HEAD, accent,
                () -> Vc.set("showGroupHud", !Vc.bool("showGroupHud")), null);
        y += bh + gap;
        add(x, y, bw, bh, Lang.tr("citybuildmenu.voice.mutejoin") + ": " + onOff(Vc.bool("muteOnJoin")), Items.OAK_DOOR, accent,
                () -> Vc.set("muteOnJoin", !Vc.bool("muteOnJoin")), "citybuildmenu.voice.mutejoin.tip");
        y += bh + gap + 10;

        // Original-Fenster (Geräte, einzelne Spieler, Gruppen)
        open(x, y, half, bh, accent, "citybuildmenu.voice.micdevice", Items.REDSTONE_TORCH, () -> Vc.open("audiodevice.SelectMicrophoneScreen", this));
        open(x + half + 4, y, half, bh, accent, "citybuildmenu.voice.speaker", Items.NOTE_BLOCK, () -> Vc.open("audiodevice.SelectSpeakerScreen", this));
        y += bh + gap;
        open(x, y, half, bh, accent, "citybuildmenu.voice.players", Items.PLAYER_HEAD, () -> Vc.open("volume.AdjustVolumesScreen", this));
        open(x + half + 4, y, half, bh, accent, "citybuildmenu.voice.groups", Items.CAMPFIRE, Vc::openGroups);
        y += bh + gap;
        open(x, y, half, bh, accent, "citybuildmenu.voice.original", Items.BOOK, () -> Vc.open("VoiceChatSettingsScreen", this));
        addRenderableWidget(new FlatButton(x + half + 4, y, half, bh, Component.literal("§a" + Lang.tr("citybuildmenu.hudset.done")),
                new ItemStack(Items.LIME_DYE), FlatButton.Style.ACTION, accent, this::onClose));
        panelH = y + bh + 8 - top;
    }

    private void add(int x, int y, int w, int h, String label, net.minecraft.world.item.Item icon, int accent, Runnable change, String tip) {
        FlatButton b = new FlatButton(x, y, w, h, Component.literal(label), new ItemStack(icon), FlatButton.Style.ACTION, accent, () -> {
            change.run();
            rebuildWidgets();
        });
        if (tip != null) {
            b.setTooltip(Tooltip.create(Component.literal(Lang.tr(tip))));
        }
        addRenderableWidget(b);
    }

    private void stepper(int x, int y, int third, int h, int accent, String label, net.minecraft.world.item.Item icon,
                         Runnable minus, Runnable plus, Runnable reset, String tip) {
        add(x, y, third, h, "§f−", Items.AIR, accent, minus, null);
        FlatButton mid = new FlatButton(x + third + 4, y, third, h, Component.literal(label), new ItemStack(icon), FlatButton.Style.ACTION, accent, () -> {
            reset.run();
            rebuildWidgets();
        });
        mid.setTooltip(Tooltip.create(Component.literal(Lang.tr(tip) + "\n§8" + Lang.tr("citybuildmenu.voice.clickreset"))));
        addRenderableWidget(mid);
        add(x + 2 * (third + 4), y, third, h, "§f+", Items.AIR, accent, plus, null);
    }

    private void open(int x, int y, int w, int h, int accent, String key, net.minecraft.world.item.Item icon, java.util.function.BooleanSupplier action) {
        addRenderableWidget(new FlatButton(x, y, w, h, Component.literal(Lang.tr(key) + " §8↗"), new ItemStack(icon), FlatButton.Style.ACTION, accent, () -> {
            if (!action.getAsBoolean()) {
                note("§c" + Lang.tr("citybuildmenu.voice.unavailable"));
            }
        }));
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
        Ui.panel(g, left, top, panelW, panelH, 20, 0, Theme.c(), Theme.accent(0xE0A54A));
        super.render(g, mouseX, mouseY, partialTick);
        Theme t = Theme.c();
        g.drawString(this.font, "♪ " + this.title.getString(), left + 8, top + 6, t.tabSelected, !t.light);
        if (!Vc.present()) {
            List<net.minecraft.util.FormattedCharSequence> l = this.font.split(Component.literal(Lang.tr("citybuildmenu.voice.missing")), panelW - 16);
            int yy = top + 30;
            for (var line : l) {
                g.drawString(this.font, line, left + 8, yy, t.text, false);
                yy += 10;
            }
        }
        if (!msg.isEmpty() && System.currentTimeMillis() - msgAt < 4000) {
            g.drawString(this.font, Theme.adapt(msg), left + 8, top + panelH + 4, t.text, false);
        }
        Ui.end(g);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(parent);
    }
}
