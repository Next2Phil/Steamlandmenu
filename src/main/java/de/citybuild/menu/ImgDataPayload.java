package de.citybuild.menu;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Ein Stück eines News-Bilds vom Server. total 0 = gibt es nicht. */
public record ImgDataPayload(String hash, int part, int total, byte[] data) implements CustomPacketPayload {
    public static final Type<ImgDataPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("citybuildmenu", "img_data"));
    public static final StreamCodec<ByteBuf, ImgDataPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(64), ImgDataPayload::hash, ByteBufCodecs.VAR_INT, ImgDataPayload::part, ByteBufCodecs.VAR_INT, ImgDataPayload::total,
            ByteBufCodecs.byteArray(300_000), ImgDataPayload::data, ImgDataPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
