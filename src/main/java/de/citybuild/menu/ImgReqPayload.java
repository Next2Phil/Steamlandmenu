package de.citybuild.menu;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Bitte um ein hochgeladenes News-Bild (Hash). */
public record ImgReqPayload(String hash) implements CustomPacketPayload {
    public static final Type<ImgReqPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("citybuildmenu", "img_req"));
    public static final StreamCodec<ByteBuf, ImgReqPayload> CODEC = ByteBufCodecs.stringUtf8(64).map(ImgReqPayload::new, ImgReqPayload::hash);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
