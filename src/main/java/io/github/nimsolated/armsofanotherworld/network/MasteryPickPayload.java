package io.github.nimsolated.armsofanotherworld.network;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * A player's client asking to pick an option of a mastery level. The server checks it all (the class, the level reached, the one pick
 * per level), so this only says what the player clicked.
 *
 * @param option the id of the option, see {@code PickOption.id()}
 */
public record MasteryPickPayload(ResourceLocation classId, int level, int option) implements CustomPacketPayload {

    public static final Type<MasteryPickPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "mastery_pick"));

    public static final StreamCodec<ByteBuf, MasteryPickPayload> CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, MasteryPickPayload::classId,
            ByteBufCodecs.VAR_INT, MasteryPickPayload::level,
            ByteBufCodecs.VAR_INT, MasteryPickPayload::option,
            MasteryPickPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
