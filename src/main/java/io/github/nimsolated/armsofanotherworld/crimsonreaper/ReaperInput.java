package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import io.github.nimsolated.armsofanotherworld.classes.ClassSwitching;
import io.github.nimsolated.armsofanotherworld.classes.ClassWeaponItem;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.config.ServerConfig;
import io.github.nimsolated.armsofanotherworld.framework.combat.AttackHold;
import io.github.nimsolated.armsofanotherworld.framework.combat.ComboTracker;
import io.github.nimsolated.armsofanotherworld.framework.mastery.PickOption;
import io.github.nimsolated.armsofanotherworld.hud.ComboHudSync;
import io.github.nimsolated.armsofanotherworld.hud.Connections;
import io.github.nimsolated.armsofanotherworld.network.AttackInputPayload.Action;
import io.github.nimsolated.armsofanotherworld.network.ReapDashPayload;
import java.util.function.BiConsumer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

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
        if (isDashing(player)) {
            // The charged attack is under way: nothing else the button does counts until its sweep is over.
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
                    case CHARGED -> startDash(player, now);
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
            long now = player.level().getGameTime();
            forgetTheStringWhenTheClassIsLeft(player);
            tickHold(player, now);
            tickDash(player, now);
        }
    }

    /**
     * The design document: the combo resets when the class is switched away, when the weapon is dropped and on death. A short attunement can bring
     * the class back inside the combo window, so the string and any hold are forgotten as soon as the Reaper is not active.
     */
    private static void forgetTheStringWhenTheClassIsLeft(ServerPlayer player) {
        ComboTracker combo = player.getExistingDataOrNull(ReaperAttachments.COMBO);
        AttackHold hold = player.getExistingDataOrNull(ReaperAttachments.ATTACK_HOLD);
        // A player who never swung the scythe has neither, which keeps the common tick free.
        if ((combo == null && hold == null) || isActiveReaper(player)) {
            return;
        }
        if (combo != null && combo.reset()) {
            ComboHudSync.send(player, 0, 0);
        }
        if (hold != null) {
            hold.cancel();
        }
    }

    /**
     * Starts the dash that comes first in a charged attack: the player is pushed forward, the way they face, and the sweep follows
     * when the dash is over. The first step is taken at once, so the lunge begins with the release.
     */
    static void startDash(ServerPlayer player, long now) {
        // The Agile Reaper pick doubles the distance of the dash, over the same time.
        double blocks = AttackPickMath.dashBlocks(ServerConfig.reaperChargedDashBlocks(), ReaperPicks.isPicked(player, ReaperPicks.ATTACKS_LEVEL, PickOption.B));
        ReapDash dash = new ReapDash(now, ServerConfig.reaperChargedDashTicks(), blocks, player.getYRot(), ServerConfig.reaperChargedSweepWaitTicks());
        player.setData(ReaperAttachments.REAP_DASH, dash);
        // The player's movement belongs to their client, which counts its own ticks so that a stutter cannot cut the dash short. The server
        // keeps the timing, the cancel and the sweep.
        ReapDashPayload payload = new ReapDashPayload(dash.ticks(), blocks, player.getYRot());
        dashObserver.accept(player, payload);
        if (Connections.canReceive(player, ReapDashPayload.TYPE)) {
            PacketDistributor.sendToPlayer(player, payload);
        }
        tickDash(player, now);
    }

    /** Hears every dash that begins, before its message is sent. For tests, which have no client to receive it. */
    private static volatile BiConsumer<ServerPlayer, ReapDashPayload> dashObserver = (player, payload) -> {
    };

    /** For tests only: listens to the dashes that begin. Always put it back with {@link #stopObservingDashes()}. */
    public static void observeDashes(BiConsumer<ServerPlayer, ReapDashPayload> replacement) {
        dashObserver = replacement;
    }

    public static void stopObservingDashes() {
        dashObserver = (player, payload) -> {
        };
    }

    /**
     * Carries a dash on by one tick: once the dash is over and the player's client has said so (or a short wait has passed) it does the sweep
     * where the player stands (the pushes themselves are given by the player's own client). A player who died or put the scythe away loses the dash and the sweep with it. Whatever the pose of the
     * charge was, it holds until the sweep plays its own.
     */
    public static void tickDash(ServerPlayer player, long now) {
        ReapDash dash = player.getExistingDataOrNull(ReaperAttachments.REAP_DASH);
        if (dash == null) {
            return;
        }
        if (!isActiveReaper(player)) {
            player.removeData(ReaperAttachments.REAP_DASH);
            ScytheSwingSync.stop(player);
            return;
        }
        if (dash.sweepDue(now)) {
            player.removeData(ReaperAttachments.REAP_DASH);
            ReaperCombat.reap(player, now);
        }
    }

    /**
     * The player's client says its dash is over: the sweep may come now, from where the server sees the player, which is where the dash ended
     * because the position reports of the pushes came before this message. A report with no dash running is ignored, and one that comes early
     * does not bring the sweep before its time.
     */
    public static void onDashDone(ServerPlayer player, long now) {
        ReapDash dash = player.getExistingDataOrNull(ReaperAttachments.REAP_DASH);
        if (dash != null) {
            dash.clientDone();
            tickDash(player, now);
        }
    }

    /** Whether a charged attack's dash is running for this player. */
    public static boolean isDashing(ServerPlayer player) {
        return player.getExistingDataOrNull(ReaperAttachments.REAP_DASH) != null;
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
