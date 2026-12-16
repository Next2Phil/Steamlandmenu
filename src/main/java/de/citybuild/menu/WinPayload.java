package de.citybuild.menu;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Server-Menü als Steamland-Fenster (statt Truhe): alle Slots, Bitmaske = klickbar. */
public record WinPayload(int id, String title, int rows, List<ItemStack> items, long clickable) implements CustomPacketPayload {
    public static final Type<WinPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("citybuildmenu", "win"));
    public static final StreamCodec<RegistryFriendlyByteBuf, WinPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, WinPayload::id, ByteBufCodecs.stringUtf8(4096), WinPayload::title, ByteBufCodecs.VAR_INT, WinPayload::rows,
            ItemStack.OPTIONAL_LIST_STREAM_CODEC, WinPayload::items, ByteBufCodecs.VAR_LONG, WinPayload::clickable, WinPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
