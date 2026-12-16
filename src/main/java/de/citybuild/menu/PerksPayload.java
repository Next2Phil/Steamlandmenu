package de.citybuild.menu;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Freigeschaltete Vorteile vom Steamland-Server (z. B. "supporter,team"). */
public record PerksPayload(String data) implements CustomPacketPayload {
    public static final Type<PerksPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("citybuildmenu", "perks"));
    public static final StreamCodec<ByteBuf, PerksPayload> CODEC =
            ByteBufCodecs.stringUtf8(256).map(PerksPayload::new, PerksPayload::data);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
