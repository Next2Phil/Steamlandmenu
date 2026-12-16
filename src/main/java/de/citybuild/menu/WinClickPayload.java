package de.citybuild.menu;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Klick im Steamland-Fenster. slot -1 = geschlossen; button Bit0 = rechts, Bit1 = Shift. */
public record WinClickPayload(int id, int slot, int button) implements CustomPacketPayload {
    public static final Type<WinClickPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("citybuildmenu", "winclick"));
    public static final StreamCodec<ByteBuf, WinClickPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, WinClickPayload::id, ByteBufCodecs.VAR_INT, WinClickPayload::slot, ByteBufCodecs.VAR_INT, WinClickPayload::button,
            WinClickPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
