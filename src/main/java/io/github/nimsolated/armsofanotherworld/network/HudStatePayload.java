package io.github.nimsolated.armsofanotherworld.network;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.hud.HudState;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** The server telling a player's client what its HUD needs to draw. Sent only when it changes. */
public record HudStatePayload(HudState state) implements CustomPacketPayload {

    public static final Type<HudStatePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "hud_state"));

    public static final StreamCodec<ByteBuf, HudStatePayload> CODEC =
            HudState.STREAM_CODEC.map(HudStatePayload::new, HudStatePayload::state);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
