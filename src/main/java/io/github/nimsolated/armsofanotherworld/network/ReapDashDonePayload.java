package io.github.nimsolated.armsofanotherworld.network;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * A player's client telling the server that the dash of their charged attack is over. It carries nothing: the client's position reports of
 * every push were sent before it on the same connection, so the server already knows where the dash ended, and it never takes a position
 * from this message. It only lets the sweep come then, and never earlier than the server's own time for it.
 */
public record ReapDashDonePayload() implements CustomPacketPayload {

    public static final Type<ReapDashDonePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "reap_dash_done"));

    public static final StreamCodec<ByteBuf, ReapDashDonePayload> CODEC = StreamCodec.unit(new ReapDashDonePayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
