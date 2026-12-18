package de.citybuild.menu;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Ein Stück eines Bild-Uploads (nur Team). */
public record ImgUpPayload(String id, int part, int total, byte[] data) implements CustomPacketPayload {
    public static final Type<ImgUpPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("citybuildmenu", "img_up"));
    public static final StreamCodec<ByteBuf, ImgUpPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(64), ImgUpPayload::id, ByteBufCodecs.VAR_INT, ImgUpPayload::part, ByteBufCodecs.VAR_INT, ImgUpPayload::total,
            ByteBufCodecs.byteArray(30_000), ImgUpPayload::data, ImgUpPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
