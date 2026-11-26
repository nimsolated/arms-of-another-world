package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import io.github.nimsolated.armsofanotherworld.classes.ClassSwitching;
import io.github.nimsolated.armsofanotherworld.classes.ClassWeaponItem;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.config.ServerConfig;
import io.github.nimsolated.armsofanotherworld.framework.combat.AttackHold;
import io.github.nimsolated.armsofanotherworld.network.AttackInputPayload.Action;
import net.minecraft.server.level.ServerPlayer;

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
            case PRESS -> {
                hold.press(now);
                ScytheAnimationSync.play(player, ScytheAnimations.CHARGE);
            }
            case CANCEL -> {
                hold.cancel();
                ScytheAnimationSync.stop(player, ScytheAnimations.CHARGE);
            }
            case RELEASE -> {
                switch (hold.release(now, ServerConfig.reaperHoldTimings())) {
                    case TAP -> ReaperCombat.comboHit(player, ReaperCombat.pickTarget(player), now);
                    case CHARGED -> ReaperCombat.reap(player, now);
                    case NONE -> ScytheAnimationSync.stop(player, ScytheAnimations.CHARGE);
                }
            }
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
