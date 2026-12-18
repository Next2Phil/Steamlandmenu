package de.citybuild.menu;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Sagt dem Server beim Joinen, welche Menü-Version installiert ist (für den Update-Hinweis). */
public record HelloPayload(String version) implements CustomPacketPayload {
    public static final Type<HelloPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("citybuildmenu", "hello"));
    public static final StreamCodec<ByteBuf, HelloPayload> CODEC =
            ByteBufCodecs.stringUtf8(64).map(HelloPayload::new, HelloPayload::version);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
