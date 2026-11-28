package io.github.nimsolated.armsofanotherworld.framework.mastery;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** The options a player has picked in one class, by the mastery level of the pick. Immutable, so a change is a new value. */
public record MasteryPicks(Map<Integer, PickOption> byLevel) {

    public static final MasteryPicks EMPTY = new MasteryPicks(Map.of());

    public MasteryPicks {
        byLevel = Map.copyOf(byLevel);
    }

    public Optional<PickOption> get(int level) {
        return Optional.ofNullable(byLevel.get(level));
    }

    public boolean isEmpty() {
        return byLevel.isEmpty();
    }

    /** The same picks with this level's pick set (replacing an earlier one at that level). */
    public MasteryPicks with(int level, PickOption option) {
        if (level < 1) {
            throw new IllegalArgumentException("a pick level is at least 1: " + level);
        }
        Map<Integer, PickOption> updated = new HashMap<>(byLevel);
        updated.put(level, option);
        return new MasteryPicks(updated);
    }

    /**
     * Whether this option is picked at this level and counts: a pick stays stored when the player's level is lowered below it (an
     * operator can do that), but it does nothing until the level is back.
     */
    public boolean isActive(int level, PickOption option, int currentLevel) {
        return currentLevel >= level && byLevel.get(level) == option;
    }
}
