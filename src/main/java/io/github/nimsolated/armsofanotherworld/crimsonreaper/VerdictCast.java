package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.config.ServerConfig;
import io.github.nimsolated.armsofanotherworld.framework.ability.CooldownTracker;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryService;
import io.github.nimsolated.armsofanotherworld.stats.PowerSources;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

/** Ability 4, the ultimate: a scythe that follows the target for a few seconds and then lands on them. */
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

        LivingEntity target = ReaperCombat.pickTarget(reaper, ServerConfig.verdictCastRangeBlocks());
        if (target == null) {
            reaper.displayClientMessage(Component.translatable("message.armsofanotherworld.no_target"), true);
            return;
        }

        ServerLevel level = reaper.serverLevel();
        VerdictScytheEntity scythe = new VerdictScytheEntity(ModEntities.VERDICT_SCYTHE.get(), level);
        // The power is read now, so a Crimson Pact that is running at the cast counts for the landing.
        scythe.start(reaper, target, PowerSources.of(reaper, ModClasses.CRIMSON_REAPER), ServerConfig.verdictDelayTicks());
        level.addFreshEntity(scythe);
        ScytheSwingSync.play(reaper, ScytheAnimations.VERDICT);
        level.playSound(null, reaper.getX(), reaper.getY(), reaper.getZ(), ModSounds.VERDICT_CAST.get(), SoundSource.PLAYERS, 1.0f, 1.0f);

        reaper.setData(ReaperAttachments.ABILITY_COOLDOWNS,
                cooldowns.pruned(now).started(ReaperAbilities.VERDICT_OF_THE_BLOOD_GOD, now, ServerConfig.verdictCooldownTicks()));
    }
}
