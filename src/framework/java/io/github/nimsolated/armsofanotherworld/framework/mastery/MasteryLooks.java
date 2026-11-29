package io.github.nimsolated.armsofanotherworld.framework.mastery;

import java.util.List;

/** The looks a class weapon earns with mastery: the levels at which its look changes, and which look a level has (0 is the base look). */
public final class MasteryLooks {

    private MasteryLooks() {
    }

    /** How many of {@code lookLevels} the level has reached: 0 below the first, 1 from the first, 2 from the second, and so on. */
    public static int tier(List<Integer> lookLevels, int level) {
        int tier = 0;
        for (int lookLevel : lookLevels) {
            if (level >= lookLevel) {
                tier++;
            }
        }
        return tier;
    }
}
