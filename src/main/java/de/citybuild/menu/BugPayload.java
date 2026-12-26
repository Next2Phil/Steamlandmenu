package de.citybuild.menu;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Fehler-Meldung an den Server (Beschreibung, Rechner und Mod-Liste als JSON). */
public record BugPayload(String data) implements CustomPacketPayload {
    public static final int MAX = 32_000;
    public static final Type<BugPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("citybuildmenu", "bug"));
    public static final StreamCodec<ByteBuf, BugPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(MAX), BugPayload::data, BugPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
