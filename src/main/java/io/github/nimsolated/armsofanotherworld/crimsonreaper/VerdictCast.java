package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.config.ServerConfig;
import io.github.nimsolated.armsofanotherworld.framework.ability.CooldownTracker;
import io.github.nimsolated.armsofanotherworld.framework.mastery.PickOption;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryPickService;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryService;
import io.github.nimsolated.armsofanotherworld.stats.PowerSources;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * Ability 4, the ultimate: a scythe that follows the target for a few seconds and then lands on them. The Reaching Verdict pick makes it reach twice as
 * far and land for 200% of the Otherworldly Power, and the Objective Verdict pick makes the landing Weapon Damage from the Weapon Power that fills the
 * target with Deep Wounds stacks. Both shorten its cooldown by 30 seconds.
 */
public final class VerdictCast {

    private static final long TICKS_PER_SECOND = 20;

    private VerdictCast() {
    }

    /**
     * A cast that fails, because the ultimate is cooling down or has no target in range, costs no cooldown. Whether it is still
     * locked is checked before this, for every ability, by {@link ReaperAbilities#cast}.
     */
    public static void cast(ServerPlayer reaper, long now) {
        Component name = Component.translatable("ability.armsofanotherworld.verdict_of_the_blood_god");

        CooldownTracker<ResourceLocation> cooldowns = reaper.getData(ReaperAttachments.ABILITY_COOLDOWNS);
        long remaining = cooldowns.remainingTicks(ReaperAbilities.VERDICT_OF_THE_BLOOD_GOD, now);
        if (remaining > 0) {
            long seconds = (remaining + TICKS_PER_SECOND - 1) / TICKS_PER_SECOND;
            reaper.displayClientMessage(Component.translatable("message.armsofanotherworld.ability_cooldown", name, seconds), true);
            return;
        }

        // The picks are read now and kept in the scythe, so a reset while it hovers changes nothing.
        boolean reaching = ReaperPicks.isPicked(reaper, ReaperPicks.VERDICT_LEVEL, PickOption.A);
        boolean objective = ReaperPicks.isPicked(reaper, ReaperPicks.VERDICT_LEVEL, PickOption.B);
        LivingEntity target = ReaperCombat.pickTarget(reaper, VerdictMath.castRange(ServerConfig.verdictCastRangeBlocks(), reaching));
        if (target == null) {
            reaper.displayClientMessage(Component.translatable("message.armsofanotherworld.no_target"), true);
            return;
        }

        ServerLevel level = reaper.serverLevel();
        VerdictScytheEntity scythe = new VerdictScytheEntity(ModEntities.VERDICT_SCYTHE.get(), level);
        // The power is read now, so a Crimson Pact that is running at the cast counts for the landing.
        double power = objective ? PowerSources.weaponPower(reaper, ModClasses.CRIMSON_REAPER) : PowerSources.of(reaper, ModClasses.CRIMSON_REAPER);
        double share = reaching ? VerdictMath.REACHING_POWER_SHARE : ServerConfig.verdictOpShare();
        scythe.start(reaper, target, power, PowerSources.of(reaper, ModClasses.CRIMSON_REAPER), share, objective, objective, ServerConfig.verdictDelayTicks());
        // The level 10 enhancement: the missing health share grows with the Verdict's kills, and a kill by this landing counts.
        if (ReaperPicks.isCapstone(reaper)) {
            int kills = MasteryPickService.counter(reaper, ModClasses.CRIMSON_REAPER, ReaperPicks.COUNTER_VERDICT_KILLS);
            scythe.rememberCapstone(VerdictMath.missingShare(ServerConfig.verdictMissingHealthShare(), kills));
        }
        level.addFreshEntity(scythe);
        ScytheSwingSync.play(reaper, ScytheAnimations.VERDICT);
        level.playSound(null, reaper.getX(), reaper.getY(), reaper.getZ(), ModSounds.VERDICT_CAST.get(), SoundSource.PLAYERS, 1.0f, 1.0f);

        reaper.setData(ReaperAttachments.ABILITY_COOLDOWNS,
                cooldowns.pruned(now).started(ReaperAbilities.VERDICT_OF_THE_BLOOD_GOD, now, ReaperAbilities.cooldownTicks(reaper, ReaperAbilities.VERDICT_OF_THE_BLOOD_GOD)));
    }
}
