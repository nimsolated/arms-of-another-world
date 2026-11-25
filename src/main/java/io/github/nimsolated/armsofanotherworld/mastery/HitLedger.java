package io.github.nimsolated.armsofanotherworld.mastery;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Who hit something, with which class, and when they last did. A player victim keeps one for assists (hits in the last
 * few seconds), and a boss keeps one for everyone who ever hit it. Immutable.
 *
 * @param <K> the key a class is known by
 */
public final class HitLedger<K> {

    public record Hit<K>(K classKey, long tick) {
    }

    private static final HitLedger<?> EMPTY = new HitLedger<>(Map.of());

    private final Map<UUID, Hit<K>> hits;

    public HitLedger(Map<UUID, Hit<K>> hits) {
        this.hits = Map.copyOf(hits);
    }

    @SuppressWarnings("unchecked")
    public static <K> HitLedger<K> empty() {
        return (HitLedger<K>) EMPTY;
    }

    /** A newer hit by the same attacker replaces the older one. */
    public HitLedger<K> with(UUID attacker, K classKey, long now) {
        Map<UUID, Hit<K>> updated = new HashMap<>(hits);
        updated.put(attacker, new Hit<>(classKey, now));
        return new HitLedger<>(updated);
    }

    /** The attackers whose last hit was at most {@code windowTicks} before {@code now}, with the class they used. */
    public Map<UUID, K> within(long now, long windowTicks) {
        Map<UUID, K> recent = new HashMap<>();
        hits.forEach((attacker, hit) -> {
            if (now - hit.tick() <= windowTicks) {
                recent.put(attacker, hit.classKey());
            }
        });
        return recent;
    }

    public Map<UUID, K> all() {
        Map<UUID, K> everyone = new HashMap<>();
        hits.forEach((attacker, hit) -> everyone.put(attacker, hit.classKey()));
        return everyone;
    }

    public Map<UUID, Hit<K>> hits() {
        return hits;
    }

    public boolean isEmpty() {
        return hits.isEmpty();
    }
}
