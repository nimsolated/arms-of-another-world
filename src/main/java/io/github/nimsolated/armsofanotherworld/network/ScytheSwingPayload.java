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
 * @param speedPercent how fast it plays, 100 being as written (the Agile Reaper pick plays the combo at 200)
 */
public record ScytheSwingPayload(int entityId, int animation, int speedPercent) implements CustomPacketPayload {

    public static final int STOP = -1;

    /** A swing at the usual speed. */
    public ScytheSwingPayload(int entityId, int animation) {
        this(entityId, animation, 100);
    }

    public static final Type<ScytheSwingPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "scythe_swing"));

    public static final StreamCodec<ByteBuf, ScytheSwingPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ScytheSwingPayload::entityId,
            ByteBufCodecs.VAR_INT, ScytheSwingPayload::animation,
            ByteBufCodecs.VAR_INT, ScytheSwingPayload::speedPercent,
            ScytheSwingPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
