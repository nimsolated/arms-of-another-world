package io.github.nimsolated.armsofanotherworld.mastery;

import io.github.nimsolated.armsofanotherworld.framework.mastery.MasteryPicks;
import java.util.HashMap;
import java.util.Map;

/**
 * What a player has chosen in one class, the game time from which they may respec it again (a time in the past, or 0, means they may respec now), and the
 * class's counters, which are permanent progress that a respec never touches (for example how many kills a class's ultimate has made).
 */
public record ClassPicks(MasteryPicks picks, long respecReadyAt, Map<String, Integer> counters) {

    public static final ClassPicks EMPTY = new ClassPicks(MasteryPicks.EMPTY, 0L, Map.of());

    public ClassPicks {
        counters = Map.copyOf(counters);
    }

    public ClassPicks(MasteryPicks picks, long respecReadyAt) {
        this(picks, respecReadyAt, Map.of());
    }

    public int counter(String name) {
        return counters.getOrDefault(name, 0);
    }

    public ClassPicks withPicks(MasteryPicks newPicks) {
        return new ClassPicks(newPicks, respecReadyAt, counters);
    }

    public ClassPicks withRespecReadyAt(long newReadyAt) {
        return new ClassPicks(picks, newReadyAt, counters);
    }

    /** The same with this counter set, never below nothing. */
    public ClassPicks withCounter(String name, int value) {
        Map<String, Integer> updated = new HashMap<>(counters);
        updated.put(name, Math.max(0, value));
        return new ClassPicks(picks, respecReadyAt, updated);
    }
}
