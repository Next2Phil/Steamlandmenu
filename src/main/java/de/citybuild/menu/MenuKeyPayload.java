package de.citybuild.menu;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Teilt dem Steamland-Server mit, auf welcher Taste das Menü liegt (für Scoreboard-Tipps & Hinweise). */
public record MenuKeyPayload(String key) implements CustomPacketPayload {
    public static final Type<MenuKeyPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("citybuildmenu", "menu_key"));
    public static final StreamCodec<ByteBuf, MenuKeyPayload> CODEC =
            ByteBufCodecs.STRING_UTF8.map(MenuKeyPayload::new, MenuKeyPayload::key);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
