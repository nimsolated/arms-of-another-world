package io.github.nimsolated.armsofanotherworld.framework.ability;

import java.util.HashMap;
import java.util.Map;

/**
 * When each ability is ready again. It stores the tick an ability is ready at rather than a countdown, so cooldowns keep
 * running while nobody ticks them, such as while the class is unequipped or the player is offline. Immutable, and times
 * are game ticks passed in by the caller.
 *
 * <p>shortcut: assumes the clock only moves forward, as a world's game time does; a clock set back would lengthen cooldowns.
 */
public final class CooldownTracker<K> {

    private static final CooldownTracker<?> EMPTY = new CooldownTracker<>(Map.of());

    private final Map<K, Long> readyAt;

    /** Copies the map, so later changes to the caller's map cannot change a tracker that is already stored somewhere. */
    public CooldownTracker(Map<K, Long> readyAt) {
        this.readyAt = Map.copyOf(readyAt);
    }

    @SuppressWarnings("unchecked")
    public static <K> CooldownTracker<K> empty() {
        return (CooldownTracker<K>) EMPTY;
    }

    public CooldownTracker<K> started(K ability, long now, long durationTicks) {
        if (durationTicks < 0) {
            throw new IllegalArgumentException("a cooldown cannot be negative: " + durationTicks);
        }
        Map<K, Long> updated = new HashMap<>(readyAt);
        updated.put(ability, now + durationTicks);
        return new CooldownTracker<>(updated);
    }

    /** Ready at once, for an ability whose cooldown is given back. */
    public CooldownTracker<K> cleared(K ability) {
        Map<K, Long> updated = new HashMap<>(readyAt);
        updated.remove(ability);
        return new CooldownTracker<>(updated);
    }

    public long remainingTicks(K ability, long now) {
        Long ready = readyAt.get(ability);
        return ready == null ? 0 : Math.max(0, ready - now);
    }

    public boolean isReady(K ability, long now) {
        return remainingTicks(ability, now) == 0;
    }

    /** Without the cooldowns that are over, so only what still matters is saved. */
    public CooldownTracker<K> pruned(long now) {
        Map<K, Long> running = new HashMap<>();
        readyAt.forEach((ability, ready) -> {
            if (ready > now) {
                running.put(ability, ready);
            }
        });
        return new CooldownTracker<>(running);
    }

    /** Each ability and the tick it is ready at, for saving. */
    public Map<K, Long> entries() {
        return readyAt;
    }
}
