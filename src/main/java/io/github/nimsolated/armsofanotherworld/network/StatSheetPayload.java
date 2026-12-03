package io.github.nimsolated.armsofanotherworld.network;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.stats.StatSheet;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** The server telling a player's client the stats its panel shows. Sent only when they change. */
public record StatSheetPayload(StatSheet sheet) implements CustomPacketPayload {

    public static final Type<StatSheetPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "stat_sheet"));

    public static final StreamCodec<ByteBuf, StatSheetPayload> CODEC =
            StatSheet.STREAM_CODEC.map(StatSheetPayload::new, StatSheetPayload::sheet);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
