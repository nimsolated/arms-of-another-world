package io.github.nimsolated.armsofanotherworld.network;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperInput;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * What the client tells the server about the attack button. Only the edges are sent, never a time, so the server is the
 * one that measures how long the button was held.
 */
public record AttackInputPayload(Action action) implements CustomPacketPayload {

    public enum Action {
        PRESS,
        RELEASE,
        /** A hold that must not count: a screen opened, or the weapon was put away. */
        CANCEL;

        /** An id this version does not know becomes a cancel, so a bad message can never start or end a hold. */
        static Action byId(int id) {
            Action[] all = values();
            return id >= 0 && id < all.length ? all[id] : CANCEL;
        }
    }

    public static final Type<AttackInputPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "attack_input"));

    public static final StreamCodec<ByteBuf, AttackInputPayload> CODEC =
            ByteBufCodecs.idMapper(Action::byId, Action::ordinal).map(AttackInputPayload::new, AttackInputPayload::action);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** The handler runs on the server's main thread, which is the registrar's default. */
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                ReaperInput.onAction(player, payload.action(), player.level().getGameTime());
            }
        });
    }
}
