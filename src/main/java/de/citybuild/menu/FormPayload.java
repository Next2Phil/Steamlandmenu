package de.citybuild.menu;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Eingabe-Fenster vom Server (JSON). */
public record FormPayload(String data) implements CustomPacketPayload {
    public static final Type<FormPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("citybuildmenu", "form"));
    public static final StreamCodec<ByteBuf, FormPayload> CODEC = ByteBufCodecs.stringUtf8(1 << 16).map(FormPayload::new, FormPayload::data);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
