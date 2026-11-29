package io.github.nimsolated.armsofanotherworld.framework.mastery;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class MasteryLooksTest {

    private static final List<Integer> REAPER = List.of(8, 10);

    @Test
    void theLookChangesAtEachLookLevelAndNowhereElse() {
        assertEquals(0, MasteryLooks.tier(REAPER, 0));
        assertEquals(0, MasteryLooks.tier(REAPER, 7));
        assertEquals(1, MasteryLooks.tier(REAPER, 8));
        assertEquals(1, MasteryLooks.tier(REAPER, 9));
        assertEquals(2, MasteryLooks.tier(REAPER, 10));
    }

    @Test
    void aClassWithNoLookLevelsKeepsItsBaseLook() {
        assertEquals(0, MasteryLooks.tier(List.of(), 10));
    }
}
