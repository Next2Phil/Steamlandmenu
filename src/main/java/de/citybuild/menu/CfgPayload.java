package de.citybuild.menu;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Einstellungs-Fenster (cfg). */
public record CfgPayload(String data) implements CustomPacketPayload {
    public static final Type<CfgPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("citybuildmenu", "cfg"));
    public static final StreamCodec<ByteBuf, CfgPayload> CODEC =
            ByteBufCodecs.stringUtf8(1 << 21).map(CfgPayload::new, CfgPayload::data);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
