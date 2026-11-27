package io.github.nimsolated.armsofanotherworld.network;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * The server telling the players near a Reaper that a Crimson Pact is running (or over), so each of them draws the aura and the
 * scythe's teal glow. It carries the tick the Pact ends at, so a client ends the aura by itself if the message that says it is over is
 * lost. An {@code endsAt} of 0 means the Pact is over.
 *
 * @param reaperId the id of the Reaper, as the client knows it
 * @param endsAt the world tick the Pact ends at, or 0 when it is over
 */
public record PactAuraPayload(int reaperId, long endsAt) implements CustomPacketPayload {

    public static final Type<PactAuraPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "pact_aura"));

    public static final StreamCodec<ByteBuf, PactAuraPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PactAuraPayload::reaperId,
            ByteBufCodecs.VAR_LONG, PactAuraPayload::endsAt,
            PactAuraPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
