package io.github.nimsolated.armsofanotherworld.network;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * The server telling a Reaper how far into the combo they are, for the HUD's combo counter.
 *
 * @param hitNumber the hit just done, from 1, or 0 when a charged attack reset the string
 * @param endsAt the last world tick that still continues the string
 */
public record ComboStatePayload(int hitNumber, long endsAt) implements CustomPacketPayload {

    public static final Type<ComboStatePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "combo_state"));

    public static final StreamCodec<ByteBuf, ComboStatePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ComboStatePayload::hitNumber,
            ByteBufCodecs.VAR_LONG, ComboStatePayload::endsAt,
            ComboStatePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
