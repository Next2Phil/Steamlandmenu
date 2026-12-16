package de.citybuild.menu;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Preisliste vom Steamland-Server für die Anzeige im Item-Tooltip. Zeilen: id\tVerkauf\tKauf\tAH-ab */
public record PricesPayload(String data) implements CustomPacketPayload {
    public static final Type<PricesPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("citybuildmenu", "prices"));
    public static final StreamCodec<ByteBuf, PricesPayload> CODEC =
            ByteBufCodecs.stringUtf8(1 << 20).map(PricesPayload::new, PricesPayload::data);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
