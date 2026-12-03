package io.github.nimsolated.armsofanotherworld.network;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * The server telling a player how much damage one of their hits dealt and where, for a floating damage number.
 *
 * @param x where the number starts, in the world
 * @param amount the damage dealt, after resistance
 * @param kind the id of a {@code DamageNumberKind}, which gives its color. An id the client does not know is ignored.
 * @param critical whether the hit was a critical hit, which is drawn bigger
 */
public record DamageNumberPayload(double x, double y, double z, float amount, int kind, boolean critical) implements CustomPacketPayload {

    public static final Type<DamageNumberPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "damage_number"));

    public static final StreamCodec<ByteBuf, DamageNumberPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.DOUBLE, DamageNumberPayload::x,
            ByteBufCodecs.DOUBLE, DamageNumberPayload::y,
            ByteBufCodecs.DOUBLE, DamageNumberPayload::z,
            ByteBufCodecs.FLOAT, DamageNumberPayload::amount,
            ByteBufCodecs.VAR_INT, DamageNumberPayload::kind,
            ByteBufCodecs.BOOL, DamageNumberPayload::critical,
            DamageNumberPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
