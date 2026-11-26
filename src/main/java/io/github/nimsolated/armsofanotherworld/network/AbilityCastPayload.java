package io.github.nimsolated.armsofanotherworld.network;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** An ability key was pressed. Slots 1 to 3 are the abilities and 4 is the ultimate; anything else is 0, which does nothing. */
public record AbilityCastPayload(int slot) implements CustomPacketPayload {

    public static final int NO_SLOT = 0;
    public static final int FIRST_SLOT = 1;
    public static final int LAST_SLOT = 4;

    public static final Type<AbilityCastPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "ability_cast"));

    public static final StreamCodec<ByteBuf, AbilityCastPayload> CODEC =
            ByteBufCodecs.VAR_INT.map(AbilityCastPayload::new, AbilityCastPayload::slot);

    /** A slot this version does not know becomes {@link #NO_SLOT}, so a bad message can never reach an ability. */
    public AbilityCastPayload {
        if (slot < FIRST_SLOT || slot > LAST_SLOT) {
            slot = NO_SLOT;
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
