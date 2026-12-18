package de.citybuild.menu;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Neuigkeiten-Fenster vom Server (JSON). */
public record NewsPayload(String data) implements CustomPacketPayload {
    public static final Type<NewsPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("citybuildmenu", "news"));
    public static final StreamCodec<ByteBuf, NewsPayload> CODEC = ByteBufCodecs.stringUtf8(1 << 18).map(NewsPayload::new, NewsPayload::data);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
