package io.github.nimsolated.armsofanotherworld.framework.mastery;

import java.util.Collection;

/** What may be picked and when a respec may be done. No game classes, so it is the same for every class. */
public final class PickRules {

    public enum PickResult {
        OK,
        NOT_A_PICK_LEVEL,
        LEVEL_NOT_REACHED,
        ALREADY_PICKED
    }

    public enum RespecResult {
        OK,
        NOTHING_TO_RESET,
        ON_COOLDOWN
    }

    private PickRules() {
    }

    /** A pick is made at a pick level of the class that the player has reached, once: changing it takes a respec. */
    public static PickResult checkPick(int level, Collection<Integer> pickLevels, int currentLevel, MasteryPicks picks) {
        if (!pickLevels.contains(level)) {
            return PickResult.NOT_A_PICK_LEVEL;
        }
        if (currentLevel < level) {
            return PickResult.LEVEL_NOT_REACHED;
        }
        if (picks.get(level).isPresent()) {
            return PickResult.ALREADY_PICKED;
        }
        return PickResult.OK;
    }

    /** A respec with no picks does nothing, so it is refused before the cooldown is looked at and never starts one. */
    public static RespecResult checkRespec(long now, long readyAt, MasteryPicks picks) {
        if (picks.isEmpty()) {
            return RespecResult.NOTHING_TO_RESET;
        }
        return now < readyAt ? RespecResult.ON_COOLDOWN : RespecResult.OK;
    }

    public static long remainingTicks(long now, long readyAt) {
        return Math.max(0L, readyAt - now);
    }
}
