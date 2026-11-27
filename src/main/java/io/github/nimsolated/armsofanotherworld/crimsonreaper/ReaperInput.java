package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import io.github.nimsolated.armsofanotherworld.classes.ClassSwitching;
import io.github.nimsolated.armsofanotherworld.classes.ClassWeaponItem;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.config.ServerConfig;
import io.github.nimsolated.armsofanotherworld.framework.combat.AttackHold;
import io.github.nimsolated.armsofanotherworld.network.AttackInputPayload.Action;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Turns the attack button's press and release into a combo hit or a charged attack. The client only reports the edges, and
 * every time is measured here, so a client cannot shorten a charge or skip a cooldown.
 */
public final class ReaperInput {

    private ReaperInput() {
    }

    public static void onAction(ServerPlayer player, Action action, long now) {
        if (!isActiveReaper(player)) {
            // Putting the weapon away or still attuning ends a hold. Nothing is created for a player who never held one.
            AttackHold existing = player.getExistingDataOrNull(ReaperAttachments.ATTACK_HOLD);
            if (existing != null) {
                existing.cancel();
            }
            return;
        }
        AttackHold hold = player.getData(ReaperAttachments.ATTACK_HOLD);
        switch (action) {
            case PRESS -> hold.press(now);
            case CANCEL -> {
                hold.cancel();
                ScytheSwingSync.stop(player);
            }
            case RELEASE -> {
                switch (hold.release(now, ServerConfig.reaperHoldTimings())) {
                    case TAP -> ReaperCombat.comboHit(player, ReaperCombat.pickTarget(player), now);
                    case CHARGED -> ReaperCombat.reap(player, now);
                    case NONE -> ScytheSwingSync.stop(player);
                }
            }
        }
    }

    /**
     * Shows the charge pose once a hold has lasted longer than a tap. A press shows nothing by itself, because a tap is over
     * before that and clicking during a swing must not disturb the swing's animation.
     */
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            tickHold(player, player.level().getGameTime());
        }
    }

    /** The check of {@link #onPlayerTick}, at a time of the caller's choosing. */
    public static void tickHold(ServerPlayer player, long now) {
        AttackHold hold = player.getExistingDataOrNull(ReaperAttachments.ATTACK_HOLD);
        if (hold != null && isActiveReaper(player) && hold.startedCharging(now, ServerConfig.reaperHoldTimings())) {
            ScytheSwingSync.play(player, ScytheAnimations.CHARGE);
        }
    }

    /** Holding the scythe with the Reaper class active, which every Reaper input needs. */
    static boolean isActiveReaper(ServerPlayer player) {
        return player.isAlive()
                && !player.isSpectator()
                && player.getMainHandItem().getItem() instanceof ClassWeaponItem
                && ModClasses.CRIMSON_REAPER.equals(ClassSwitching.activeClass(player));
    }
}
