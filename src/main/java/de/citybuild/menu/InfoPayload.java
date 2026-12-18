package de.citybuild.menu;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Kleine Infos vom Server (JSON mit "type"): version, badges, uploaded. */
public record InfoPayload(String data) implements CustomPacketPayload {
    public static final Type<InfoPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("citybuildmenu", "info"));
    public static final StreamCodec<ByteBuf, InfoPayload> CODEC = ByteBufCodecs.stringUtf8(1 << 16).map(InfoPayload::new, InfoPayload::data);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
