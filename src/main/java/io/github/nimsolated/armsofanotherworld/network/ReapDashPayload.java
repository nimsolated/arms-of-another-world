package io.github.nimsolated.armsofanotherworld.network;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * The server telling a player that their charged attack's dash has begun, so that their own client runs it, step by step, counting its own
 * ticks. The player's movement belongs to their client, so a push the server gave from its own clock could be cut short by a stutter.
 *
 * @param ticks how many client ticks the dash takes
 * @param blocks how far it takes the player in all
 * @param yawDegrees the way the player faces, in the game's yaw: 0 is south and 90 is west
 */
public record ReapDashPayload(int ticks, double blocks, float yawDegrees) implements CustomPacketPayload {

    public static final Type<ReapDashPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "reap_dash"));

    public static final StreamCodec<ByteBuf, ReapDashPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ReapDashPayload::ticks,
            ByteBufCodecs.DOUBLE, ReapDashPayload::blocks,
            ByteBufCodecs.FLOAT, ReapDashPayload::yawDegrees,
            ReapDashPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
