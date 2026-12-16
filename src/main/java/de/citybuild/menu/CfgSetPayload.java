package de.citybuild.menu;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Einstellungs-Fenster (cfgset). */
public record CfgSetPayload(String data) implements CustomPacketPayload {
    public static final Type<CfgSetPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("citybuildmenu", "cfgset"));
    public static final StreamCodec<ByteBuf, CfgSetPayload> CODEC =
            ByteBufCodecs.stringUtf8(1 << 16).map(CfgSetPayload::new, CfgSetPayload::data);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
