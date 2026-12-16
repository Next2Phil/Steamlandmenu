package de.citybuild.menu;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** HUD-Panel-Daten vom Steamland-Server (JSON: Zeilen mit Symbol, Text, Wert, Balken). */
public record HudPayload(String data) implements CustomPacketPayload {
    public static final Type<HudPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("citybuildmenu", "hud"));
    public static final StreamCodec<ByteBuf, HudPayload> CODEC =
            ByteBufCodecs.stringUtf8(1 << 16).map(HudPayload::new, HudPayload::data);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
