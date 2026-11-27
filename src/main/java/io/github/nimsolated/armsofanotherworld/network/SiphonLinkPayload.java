package io.github.nimsolated.armsofanotherworld.network;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * The server telling the players near a Reaper that a Blood Siphon link is running (or over), so each of them draws the stream of
 * blood between the two. It carries the tick the link ends at, so a client ends the stream by itself if the message that says it is
 * over is lost. An {@code endsAt} of 0 means the link is over.
 *
 * @param casterId the id of the Reaper, as the client knows it
 * @param targetId the id of the entity the link drains, as the client knows it
 * @param endsAt the world tick the link ends at, or 0 when it is over
 */
public record SiphonLinkPayload(int casterId, int targetId, long endsAt) implements CustomPacketPayload {

    public static final Type<SiphonLinkPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "siphon_link"));

    public static final StreamCodec<ByteBuf, SiphonLinkPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SiphonLinkPayload::casterId,
            ByteBufCodecs.VAR_INT, SiphonLinkPayload::targetId,
            ByteBufCodecs.VAR_LONG, SiphonLinkPayload::endsAt,
            SiphonLinkPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
