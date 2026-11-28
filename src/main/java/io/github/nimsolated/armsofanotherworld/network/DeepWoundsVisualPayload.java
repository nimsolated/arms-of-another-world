package io.github.nimsolated.armsofanotherworld.network;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * The server telling the players near a bleeding entity how many Deep Wounds stacks it carries in all (from every Reaper), so each of
 * them can draw the blood drops over its head and the dripping. It carries the tick the last of them runs out at, so a client can
 * tell by itself when they are gone. Zero stacks means the entity has stopped bleeding.
 *
 * @param targetId the id of the entity, as the client knows it
 * @param stacks how many stacks it carries, at most the most that is drawn (twelve, in two rows of six drops)
 * @param expiresAt the world tick the last of its stacks runs out at
 */
public record DeepWoundsVisualPayload(int targetId, int stacks, long expiresAt) implements CustomPacketPayload {

    public static final Type<DeepWoundsVisualPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "deep_wounds_visual"));

    public static final StreamCodec<ByteBuf, DeepWoundsVisualPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, DeepWoundsVisualPayload::targetId,
            ByteBufCodecs.VAR_INT, DeepWoundsVisualPayload::stacks,
            ByteBufCodecs.VAR_LONG, DeepWoundsVisualPayload::expiresAt,
            DeepWoundsVisualPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
