package io.github.nimsolated.armsofanotherworld.network;

import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAbilities;
import io.github.nimsolated.armsofanotherworld.hud.ComboHudStore;
import io.github.nimsolated.armsofanotherworld.hud.DeepWoundsHudStore;
import io.github.nimsolated.armsofanotherworld.hud.HudStore;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperInput;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Every message of the mod. All of them go from the client to the server and are handled on the server's main thread. */
public final class ModNetwork {

    private static final String PROTOCOL_VERSION = "1";

    private ModNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar(PROTOCOL_VERSION)
                .playToServer(AttackInputPayload.TYPE, AttackInputPayload.CODEC, (payload, context) -> {
                    if (context.player() instanceof ServerPlayer player) {
                        ReaperInput.onAction(player, payload.action(), player.level().getGameTime());
                    }
                })
                .playToServer(AbilityCastPayload.TYPE, AbilityCastPayload.CODEC, (payload, context) -> {
                    if (context.player() instanceof ServerPlayer player) {
                        ReaperAbilities.cast(player, payload.slot(), player.level().getGameTime());
                    }
                })
                .playToClient(HudStatePayload.TYPE, HudStatePayload.CODEC, (payload, context) -> HudStore.set(payload.state()))
                .playToClient(ComboStatePayload.TYPE, ComboStatePayload.CODEC, (payload, context) -> ComboHudStore.set(payload.hitNumber(), payload.endsAt()))
                .playToClient(DeepWoundsStacksPayload.TYPE, DeepWoundsStacksPayload.CODEC, (payload, context) -> DeepWoundsHudStore.record(
                        payload.targetId(), payload.stacks(), payload.max(), payload.expiresAt(), context.player().level().getGameTime()));
    }
}
