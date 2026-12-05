package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import io.github.nimsolated.armsofanotherworld.config.ServerConfig;
import io.github.nimsolated.armsofanotherworld.framework.mastery.PickOption;
import io.github.nimsolated.armsofanotherworld.stats.ClassStatSource;
import net.minecraft.world.entity.player.Player;

/** The Crimson Reaper's part of the stats: its combo interval and the Attack Speed of Agile Reaper (level 8 B). */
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
}
