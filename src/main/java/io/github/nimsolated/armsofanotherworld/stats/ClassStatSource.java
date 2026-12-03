package io.github.nimsolated.armsofanotherworld.stats;

import net.minecraft.server.level.ServerPlayer;

/** What a class adds to the stats beyond the attributes: its own timings and its picks. Each class registers one. */
public interface ClassStatSource {

    /** Ticks between two basic attacks for this player right now, exactly as the class's combo uses them. */
    long attackIntervalTicks(ServerPlayer player);

    /** The class's own cooldown multiplier (from its picks), 1 for none; the attribute's factor is multiplied in elsewhere. */
    default double cooldownFactor(ServerPlayer player) {
        return 1.0;
    }
}
