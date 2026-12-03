package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import io.github.nimsolated.armsofanotherworld.config.ServerConfig;
import io.github.nimsolated.armsofanotherworld.framework.mastery.PickOption;
import io.github.nimsolated.armsofanotherworld.stats.ClassStatSource;
import net.minecraft.server.level.ServerPlayer;

/** The Crimson Reaper's part of the stats: its combo interval, which Agile Reaper (level 8 B) shortens. */
public final class ReaperStats implements ClassStatSource {

    public static final ReaperStats INSTANCE = new ReaperStats();

    private ReaperStats() {
    }

    /** The same timings {@link ReaperCombat} hits with. */
    @Override
    public long attackIntervalTicks(ServerPlayer player) {
        boolean agile = ReaperPicks.isPicked(player, ReaperPicks.ATTACKS_LEVEL, PickOption.B);
        return AttackPickMath.comboTimings(ServerConfig.reaperComboTimings(), agile).intervalTicks();
    }
}
