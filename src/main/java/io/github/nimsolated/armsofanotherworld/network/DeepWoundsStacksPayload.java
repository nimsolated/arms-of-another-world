package io.github.nimsolated.armsofanotherworld.network;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * The server telling a Reaper how many Deep Wounds stacks of theirs a target has just got, for the HUD's passive slot. It
 * carries the tick the stacks run out at, so the client can tell by itself when they are gone.
 *
 * @param targetId the id of the entity the stacks are on, as the client knows it
 * @param stacks the Reaper's own stacks on that target now
 * @param max the most stacks one Reaper can have on a target
 * @param expiresAt the world tick the stacks run out at
 */
public record DeepWoundsStacksPayload(int targetId, int stacks, int max, long expiresAt) implements CustomPacketPayload {

    public static final Type<DeepWoundsStacksPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "deep_wounds_stacks"));

    public static final StreamCodec<ByteBuf, DeepWoundsStacksPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, DeepWoundsStacksPayload::targetId,
            ByteBufCodecs.VAR_INT, DeepWoundsStacksPayload::stacks,
            ByteBufCodecs.VAR_INT, DeepWoundsStacksPayload::max,
            ByteBufCodecs.VAR_LONG, DeepWoundsStacksPayload::expiresAt,
            DeepWoundsStacksPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
