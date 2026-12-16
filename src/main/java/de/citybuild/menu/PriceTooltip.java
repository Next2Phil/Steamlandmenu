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
                map.put(p[0], new String[]{p[1], p[2], p[3]});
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
    }
}
