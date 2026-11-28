package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.config.ServerConfig;
import io.github.nimsolated.armsofanotherworld.framework.ability.CooldownTracker;
import io.github.nimsolated.armsofanotherworld.framework.damage.DamageResistance;
import io.github.nimsolated.armsofanotherworld.framework.mastery.PickOption;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryService;
import io.github.nimsolated.armsofanotherworld.ModTags;
import io.github.nimsolated.armsofanotherworld.stats.ModAttributes;
import io.github.nimsolated.armsofanotherworld.stats.ModDamageTypes;
import io.github.nimsolated.armsofanotherworld.stats.PowerSources;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Ability 1: a link that drains the target once a second for six seconds (nine with the Longer Siphon pick) and heals the Reaper for what it
 * takes. With the Deeper Siphon pick each drain also puts a Deep Wounds stack on the target.
 */
public final class BloodSiphonCast {

    private static final long TICKS_PER_SECOND = 20;
    static final long DRAIN_INTERVAL_TICKS = TICKS_PER_SECOND;

    private BloodSiphonCast() {
    }

    /**
     * Starts the link on what the player is looking at. A cast that fails, because the ability is cooling down, a link
     * is already running or there is no target in range, costs no cooldown.
     */
    public static void cast(ServerPlayer reaper, long now) {
        CooldownTracker<ResourceLocation> cooldowns = reaper.getData(ReaperAttachments.ABILITY_COOLDOWNS);
        long remaining = cooldowns.remainingTicks(ReaperAbilities.BLOOD_SIPHON, now);
        if (remaining > 0) {
            long seconds = (remaining + TICKS_PER_SECOND - 1) / TICKS_PER_SECOND;
            reaper.displayClientMessage(Component.translatable("message.armsofanotherworld.ability_cooldown",
                    Component.translatable("ability.armsofanotherworld.blood_siphon"), seconds), true);
            return;
        }
        if (reaper.getExistingDataOrNull(ReaperAttachments.SIPHON_LINK) != null) {
            return;
        }
        LivingEntity target = ReaperCombat.pickTarget(reaper, ServerConfig.bloodSiphonCastRangeBlocks());
        if (target == null) {
            reaper.displayClientMessage(Component.translatable("message.armsofanotherworld.no_target"), true);
            return;
        }
        // Pruning here keeps finished entries from piling up in what is saved.
        reaper.setData(ReaperAttachments.ABILITY_COOLDOWNS,
                cooldowns.pruned(now).started(ReaperAbilities.BLOOD_SIPHON, now, ServerConfig.bloodSiphonCooldownTicks()));
        // The picks are read now and kept in the link, so a reset while it runs does not change it.
        int instances = BloodSiphon.instances(ReaperPicks.isPicked(reaper, ReaperPicks.SIPHON_LEVEL, PickOption.A));
        boolean stacksDeepWounds = ReaperPicks.isPicked(reaper, ReaperPicks.SIPHON_LEVEL, PickOption.B);
        // The level 10 enhancement: no end but the target dying or the link breaking, and it breaks 6 blocks farther away.
        boolean endless = ReaperPicks.isCapstone(reaper);
        double breakBlocks = ServerConfig.bloodSiphonBreakDistanceBlocks() + (endless ? BloodSiphon.CAPSTONE_BREAK_BONUS_BLOCKS : 0.0);
        reaper.setData(ReaperAttachments.SIPHON_LINK, SiphonLink.start(target.getUUID(), now, instances, DRAIN_INTERVAL_TICKS, stacksDeepWounds, endless, breakBlocks));
        // An endless link tells the clients only about its next drain, and again after each one.
        BloodSiphonSync.started(reaper, target, endless ? now + DRAIN_INTERVAL_TICKS : now + instances * DRAIN_INTERVAL_TICKS);
    }

    /** Ends the link, whether it ran out or broke, and tells the players near it. */
    public static void endLink(ServerPlayer reaper) {
        reaper.removeData(ReaperAttachments.SIPHON_LINK);
        BloodSiphonSync.ended(reaper);
    }

    /** Runs for every player every tick, so a player with no link must cost next to nothing. */
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer reaper && reaper.hasData(ReaperAttachments.SIPHON_LINK)) {
            tick(reaper, reaper.level().getGameTime());
        }
    }

    /** Breaks the link when it should end, and otherwise lands the drain that is due. */
    public static void tick(ServerPlayer reaper, long now) {
        SiphonLink link = reaper.getExistingDataOrNull(ReaperAttachments.SIPHON_LINK);
        if (link == null) {
            return;
        }
        // Only the same dimension is searched, so a target that went through a portal ends the link too.
        Entity found = reaper.serverLevel().getEntity(link.target());
        double breakDistance = link.breakBlocks();
        if (!ReaperInput.isActiveReaper(reaper)
                || !(found instanceof LivingEntity target)
                || !target.isAlive()
                || target.distanceToSqr(reaper) > breakDistance * breakDistance) {
            endLink(reaper);
            return;
        }
        if (!link.due(now)) {
            return;
        }

        drain(reaper, target, link.stacksDeepWounds(), now);
        SiphonLink next = link.afterDrain(now, DRAIN_INTERVAL_TICKS);
        if (next == null) {
            endLink(reaper);
        } else {
            reaper.setData(ReaperAttachments.SIPHON_LINK, next);
            if (next.endless()) {
                BloodSiphonSync.extended(reaper, target, next.nextDrainAt());
            }
        }
    }

    private static void drain(ServerPlayer reaper, LivingEntity target, boolean stacksDeepWounds, long now) {
        ServerLevel level = reaper.serverLevel();
        double drain = BloodSiphon.healthPerInstance(MasteryService.levelOf(reaper, ModClasses.CRIMSON_REAPER));
        boolean landed = target.hurt(ModDamageTypes.source(level, ModDamageTypes.OTHERWORLDLY_DAMAGE, reaper), (float) drain);
        if (!landed) {
            return;
        }
        // Not capped by the target's health: the link heals the full drain even from a target that was nearly dead.
        double dealt = DamageResistance.apply(drain, target.getAttributeValue(ModAttributes.OTHERWORLDLY_RESISTANCE));
        reaper.heal((float) dealt);
        BloodSiphonSync.drained(reaper, target, dealt);
        // The same rule as the attack button: a bloodless target can be drained but does not bleed.
        if (stacksDeepWounds && target.isAlive() && !target.getType().is(ModTags.BLOODLESS)) {
            DeepWounds.apply(reaper, target, 1, now, PowerSources.weaponPower(reaper, ModClasses.CRIMSON_REAPER), PowerSources.of(reaper, ModClasses.CRIMSON_REAPER));
        }
    }
}
