package io.github.nimsolated.armsofanotherworld.network;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * The server telling players that a player's scythe started a swing, so everyone who can see them draws the same one.
 *
 * @param entityId the swinging player
 * @param animation the place of the animation in {@code ScytheAnimations.ALL}, or {@link #STOP} to end a held one
 */
public record ScytheSwingPayload(int entityId, int animation) implements CustomPacketPayload {

    public static final int STOP = -1;

    public static final Type<ScytheSwingPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "scythe_swing"));

    public static final StreamCodec<ByteBuf, ScytheSwingPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ScytheSwingPayload::entityId,
            ByteBufCodecs.VAR_INT, ScytheSwingPayload::animation,
            ScytheSwingPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
