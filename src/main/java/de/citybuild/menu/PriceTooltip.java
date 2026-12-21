package de.citybuild.menu;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.HashMap;
import java.util.Map;

/** Zeigt Shop- und Auktionshaus-Preise im Item-Tooltip (Daten kommen vom Steamland-Server). */
public final class PriceTooltip {
    private PriceTooltip() {
    }

    private static volatile Map<String, String[]> prices = Map.of();

    public static void receive(String data) {
        Map<String, String[]> map = new HashMap<>();
        for (String line : data.split("\n")) {
            String[] p = line.split("\t", -1);
            if (p.length >= 4 && !p[0].isEmpty()) {
                map.put(p[0], new String[]{p[1], p[2], p[3], p.length > 4 ? p[4] : "", p.length > 5 ? p[5] : ""});
            }
        }
        prices = map;
    }

    public static void clear() {
        prices = Map.of();
    }

    public static void onTooltip(ItemTooltipEvent event) {
        if (prices.isEmpty() || event.getItemStack().isEmpty() || !Theme.settings().priceTooltip) {
            return;
        }
        String id = BuiltInRegistries.ITEM.getKey(event.getItemStack().getItem()).toString();
        String[] p = prices.get(id);
        if (p == null) {
            return;
        }
        MutableComponent line = Component.empty();
        boolean any = false;
        if (!p[0].isEmpty()) {
            line.append(Component.translatable("citybuildmenu.price.sell", p[0]).withStyle(ChatFormatting.GREEN));
            any = true;
        }
        if (!p[1].isEmpty()) {
            if (any) {
                line.append(Component.literal("  ").withStyle(ChatFormatting.DARK_GRAY));
            }
            line.append(Component.translatable("citybuildmenu.price.buy", p[1]).withStyle(ChatFormatting.GOLD));
            any = true;
        }
        if (any) {
            event.getToolTip().add(line);
        }
        if (!p[2].isEmpty()) {
            event.getToolTip().add(Component.translatable("citybuildmenu.price.ah", p[2]).withStyle(ChatFormatting.AQUA));
        }
        // Preisverlauf der letzten Tage als kleine Linie
        String spark = spark(p[3]);
        if (!spark.isEmpty()) {
            event.getToolTip().add(Component.literal(Lang.tr("citybuildmenu.price.trend") + " " + spark));
        }
        String ahSpark = spark(p[4]);
        if (!ahSpark.isEmpty()) {
            event.getToolTip().add(Component.literal(Lang.tr("citybuildmenu.price.ahtrend") + " " + ahSpark));
        }
    }

    private static final char[] BARS = {'▁', '▂', '▃', '▄', '▅', '▆', '▇', '█'};

    /** "100,120,90" → "§7▃▅▁ §a+12 %" (Vergleich erster/letzter Tag). Nullen = kein Angebot. */
    static String spark(String csv) {
        if (csv == null || csv.isEmpty()) {
            return "";
        }
        String[] parts = csv.split(",");
        long[] v = new long[parts.length];
        long min = Long.MAX_VALUE, max = 0;
        int n = 0;
        for (int i = 0; i < parts.length; i++) {
            try {
                v[i] = Long.parseLong(parts[i].trim());
            } catch (NumberFormatException e) {
                v[i] = 0;
            }
            if (v[i] > 0) {
                min = Math.min(min, v[i]);
                max = Math.max(max, v[i]);
                n++;
            }
        }
        if (n < 2) {
            return "";
        }
        StringBuilder sb = new StringBuilder("§7");
        long first = 0, last = 0;
        for (long x : v) {
            if (x <= 0) {
                sb.append("§8·§7");
                continue;
            }
            if (first == 0) {
                first = x;
            }
            last = x;
            int idx = max == min ? 3 : (int) Math.round((x - min) * 7.0 / (max - min));
            sb.append(BARS[Math.max(0, Math.min(7, idx))]);
        }
        long pct = Math.round((last - first) * 100.0 / first);
        sb.append(pct > 0 ? " §a+" + pct + " %" : pct < 0 ? " §c" + pct + " %" : " §70 %");
        return Theme.settings().colorBlind ? sb.toString().replace("§a", "§9").replace("§c", "§6") : sb.toString();
    }
}
