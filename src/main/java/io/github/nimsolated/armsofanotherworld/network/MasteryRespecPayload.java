package io.github.nimsolated.armsofanotherworld.network;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** A player's client asking to reset all picks of a class. The server checks the cooldown. */
public record MasteryRespecPayload(ResourceLocation classId) implements CustomPacketPayload {

    public static final Type<MasteryRespecPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "mastery_respec"));

    public static final StreamCodec<ByteBuf, MasteryRespecPayload> CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, MasteryRespecPayload::classId,
            MasteryRespecPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
