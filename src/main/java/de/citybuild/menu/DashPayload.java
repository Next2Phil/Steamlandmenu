package de.citybuild.menu;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Fragt den Steamland-Server nach den Live-Werten für die Übersichtsseiten (Antwort kommt als Info "dash"). */
public record DashPayload(String unused) implements CustomPacketPayload {
    public static final Type<DashPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("citybuildmenu", "dash"));
    public static final StreamCodec<ByteBuf, DashPayload> CODEC =
            ByteBufCodecs.stringUtf8(16).map(DashPayload::new, DashPayload::unused);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
