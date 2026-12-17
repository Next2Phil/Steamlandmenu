package de.citybuild.menu;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Abgeschicktes Eingabe-Fenster (JSON). */
public record FormSendPayload(String data) implements CustomPacketPayload {
    public static final Type<FormSendPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("citybuildmenu", "formsend"));
    public static final StreamCodec<ByteBuf, FormSendPayload> CODEC = ByteBufCodecs.stringUtf8(1 << 16).map(FormSendPayload::new, FormSendPayload::data);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
