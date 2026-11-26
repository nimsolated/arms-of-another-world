package io.github.nimsolated.armsofanotherworld.hud;

import io.github.nimsolated.armsofanotherworld.classes.ClassAttachments;
import io.github.nimsolated.armsofanotherworld.network.HudStatePayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Keeps each player's client up to date with the state its HUD draws, sending a message only when something changed. */
public final class HudSync {

    private HudSync() {
    }

    /** Runs for every player every tick, so a player who never held a class weapon must cost next to nothing. */
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.hasData(ClassAttachments.CLASS_STATE)) {
            sync(player, player.level().getGameTime());
        }
    }

    /** @return whether a message was sent */
    public static boolean sync(ServerPlayer player, long now) {
        HudState state = HudStateBuilder.of(player, now);
        if (state == null || state.equals(player.getExistingDataOrNull(HudAttachments.LAST_SENT))) {
            return false;
        }
        if (!canReceive(player)) {
            return false;
        }
        PacketDistributor.sendToPlayer(player, new HudStatePayload(state));
        player.setData(HudAttachments.LAST_SENT, state);
        return true;
    }

    /**
     * A fake player or a test's mock player has a connection with no network channel behind it, and asking such a
     * connection about channels fails, so it is skipped. So is a real connection that never agreed to the message.
     */
    private static boolean canReceive(ServerPlayer player) {
        return player.connection.getConnection().channel() != null && player.connection.hasChannel(HudStatePayload.TYPE);
    }
}
