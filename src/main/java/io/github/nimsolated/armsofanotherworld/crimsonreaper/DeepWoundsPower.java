package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import io.github.nimsolated.armsofanotherworld.stats.PowerMultipliers;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The level 10 enhancement of Deep Wounds: while any target has this Reaper's maximum stacks (six, or twelve with the Deeper Wounds pick) the Reaper's
 * Weapon Power and Otherworldly Power are 30% higher, until no target does. The targets that have them are kept on the Reaper and looked at again every
 * few ticks, so a target that died, left, or whose stacks ran out or dropped below the maximum stops counting.
 */
public final class DeepWoundsPower {

    /** How often the targets are looked at again. Stacks expire only by the second, so this is more often than anything changes. */
    private static final int CHECK_INTERVAL_TICKS = 5;

    private DeepWoundsPower() {
    }

    /** Called when stacks have just been applied to {@code target}: if the Reaper now has the maximum there, the boost is on. */
    static void onApplied(ServerPlayer owner, LivingEntity target, DeepWoundsStacks state, int cap) {
        if (!ReaperPicks.isCapstone(owner)) {
            return;
        }
        DeepWoundsStacks.OwnerStacks own = state.owners().get(owner.getUUID());
        if (own == null || own.stacks().size() < cap) {
            return;
        }
        Set<UUID> capped = new HashSet<>(owner.getData(ReaperAttachments.CAPPED_TARGETS));
        if (capped.add(target.getUUID())) {
            owner.setData(ReaperAttachments.CAPPED_TARGETS, Set.copyOf(capped));
        }
        PowerMultipliers.set(owner, ReaperPicks.DEEP_WOUNDS_POWER_ID, DeepWoundsMath.CAPSTONE_POWER_FACTOR);
    }

    /** Runs for every player every tick, so a player with no target at the maximum must cost next to nothing. */
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer owner && owner.hasData(ReaperAttachments.CAPPED_TARGETS)) {
            long now = owner.level().getGameTime();
            if (now % CHECK_INTERVAL_TICKS == 0) {
                check(owner, now);
            }
        }
    }

    /** Drops the targets that no longer have the maximum, and the boost with the last of them. Public so a test can run it at a tick of its choosing. */
    public static void check(ServerPlayer owner, long now) {
        Set<UUID> capped = owner.getExistingDataOrNull(ReaperAttachments.CAPPED_TARGETS);
        if (capped == null) {
            return;
        }
        int cap = DeepWounds.maxStacks(owner);
        Set<UUID> still = new HashSet<>();
        if (ReaperPicks.isCapstone(owner)) {
            for (UUID id : capped) {
                // Only the Reaper's own dimension is searched, so a target that went through a portal stops counting.
                Entity found = owner.serverLevel().getEntity(id);
                if (found instanceof LivingEntity target && target.isAlive() && hasTheMaximum(target, owner, cap, now)) {
                    still.add(id);
                }
            }
        }
        if (still.isEmpty()) {
            owner.removeData(ReaperAttachments.CAPPED_TARGETS);
            PowerMultipliers.remove(owner, ReaperPicks.DEEP_WOUNDS_POWER_ID);
        } else if (still.size() != capped.size()) {
            owner.setData(ReaperAttachments.CAPPED_TARGETS, Set.copyOf(still));
        }
    }

    private static boolean hasTheMaximum(LivingEntity target, ServerPlayer owner, int cap, long now) {
        DeepWoundsStacks state = target.getExistingDataOrNull(ReaperAttachments.DEEP_WOUNDS);
        DeepWoundsStacks.OwnerStacks own = state == null ? null : state.owners().get(owner.getUUID());
        return own != null && own.expiresAt() >= now && own.stacks().size() >= cap;
    }
}
