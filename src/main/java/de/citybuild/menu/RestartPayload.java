package de.citybuild.menu;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Neustart-Countdown: Millisekunden bis zum Neustart, -1 = abgebrochen. */
public record RestartPayload(long millis) implements CustomPacketPayload {
    public static final Type<RestartPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("citybuildmenu", "restart"));
    public static final StreamCodec<ByteBuf, RestartPayload> CODEC = ByteBufCodecs.VAR_LONG.map(RestartPayload::new, RestartPayload::millis);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
