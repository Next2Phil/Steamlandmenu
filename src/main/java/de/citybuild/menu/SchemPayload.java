package de.citybuild.menu;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Ein Stück einer Bauplan-Datei vom Server (Create-Schematic für /bauplaene). */
public record SchemPayload(String name, int part, int total, byte[] data) implements CustomPacketPayload {
    public static final Type<SchemPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("citybuildmenu", "schem"));
    public static final StreamCodec<ByteBuf, SchemPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(64), SchemPayload::name, ByteBufCodecs.VAR_INT, SchemPayload::part, ByteBufCodecs.VAR_INT, SchemPayload::total,
            ByteBufCodecs.byteArray(300_000), SchemPayload::data, SchemPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
