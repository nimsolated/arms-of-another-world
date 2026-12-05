package io.github.nimsolated.armsofanotherworld.stats;

import net.minecraft.world.entity.player.Player;

/**
 * What a class adds to the stats beyond the attributes: its own timings and its picks. Each class registers one. The attributes are
 * added in {@link ClassStats}, which is the one place gameplay and the stat sheet read a class's attack interval and cooldowns from.
 */
public interface ClassStatSource {

    /** Ticks between two basic attacks of this class before any Attack Speed. */
    long baseAttackIntervalTicks();

    /** The class's own Attack Speed bonus in percent (from its picks), 0 for none. */
    default double attackSpeedPercent(Player player) {
        return 0.0;
    }

    /** The class's own cooldown multiplier (from its picks, say), 1 for none. */
    default double cooldownFactor(Player player) {
        return 1.0;
    }
}
