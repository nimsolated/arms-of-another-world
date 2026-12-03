package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import io.github.nimsolated.armsofanotherworld.config.ServerConfig;
import io.github.nimsolated.armsofanotherworld.framework.mastery.PickOption;
import io.github.nimsolated.armsofanotherworld.framework.stats.CooldownReduction;
import io.github.nimsolated.armsofanotherworld.stats.ClassStatSource;
import net.minecraft.world.entity.player.Player;

/**
 * The Crimson Reaper's part of the stats: its combo interval, the Attack Speed of Agile Reaper (level 8 B), and the Cooldown Reduction
 * of Stabilized Pact (5 A), Quicker Bloom (6 A), Reaching Verdict (7 A) and Objective Verdict (7 B), which multiply with each other.
 */
public final class ReaperStats implements ClassStatSource {

    public static final ReaperStats INSTANCE = new ReaperStats();

    private ReaperStats() {
    }

    @Override
    public long baseAttackIntervalTicks() {
        return ServerConfig.reaperComboTimings().intervalTicks();
    }

    @Override
    public double attackSpeedPercent(Player player) {
        return ReaperPicks.isPicked(player, ReaperPicks.ATTACKS_LEVEL, PickOption.B) ? AttackPickMath.AGILE_ATTACK_SPEED_PERCENT : 0.0;
    }

    @Override
    public double cooldownFactor(Player player) {
        double factor = 1.0;
        if (ReaperPicks.isPicked(player, ReaperPicks.PACT_LEVEL, PickOption.A)) {
            factor = CooldownReduction.withReduction(factor, CrimsonPactMath.STABILIZED_COOLDOWN_REDUCTION_PERCENT);
        }
        if (ReaperPicks.isPicked(player, ReaperPicks.FLOWER_LEVEL, PickOption.A)) {
            factor = CooldownReduction.withReduction(factor, CrimsonFlowerMath.QUICKER_COOLDOWN_REDUCTION_PERCENT);
        }
        if (ReaperPicks.isPicked(player, ReaperPicks.VERDICT_LEVEL, PickOption.A)) {
            factor = CooldownReduction.withReduction(factor, VerdictMath.REACHING_COOLDOWN_REDUCTION_PERCENT);
        }
        if (ReaperPicks.isPicked(player, ReaperPicks.VERDICT_LEVEL, PickOption.B)) {
            factor = CooldownReduction.withReduction(factor, VerdictMath.OBJECTIVE_COOLDOWN_REDUCTION_PERCENT);
        }
        return factor;
    }
}
