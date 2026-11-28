package io.github.nimsolated.armsofanotherworld.framework.mastery;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class PickRulesTest {

    private static final List<Integer> LEVELS = List.of(1, 5, 6, 7, 8, 9);

    @Test
    void aReachedPickLevelWithNoPickIsAllowed() {
        assertEquals(PickRules.PickResult.OK, PickRules.checkPick(5, LEVELS, 5, MasteryPicks.EMPTY), "exactly at the level");
        assertEquals(PickRules.PickResult.OK, PickRules.checkPick(1, LEVELS, 10, MasteryPicks.EMPTY), "an earlier level can be picked late");
    }

    @Test
    void aLevelWithoutAPickIsRefusedBeforeAnythingElse() {
        assertEquals(PickRules.PickResult.NOT_A_PICK_LEVEL, PickRules.checkPick(2, LEVELS, 10, MasteryPicks.EMPTY));
        assertEquals(PickRules.PickResult.NOT_A_PICK_LEVEL, PickRules.checkPick(10, LEVELS, 10, MasteryPicks.EMPTY), "the capstone level has no pick");
        assertEquals(PickRules.PickResult.NOT_A_PICK_LEVEL, PickRules.checkPick(2, LEVELS, 0, MasteryPicks.EMPTY), "even when it is not reached either");
    }

    @Test
    void aLevelNotReachedYetIsRefused() {
        assertEquals(PickRules.PickResult.LEVEL_NOT_REACHED, PickRules.checkPick(5, LEVELS, 4, MasteryPicks.EMPTY));
        assertEquals(PickRules.PickResult.LEVEL_NOT_REACHED, PickRules.checkPick(1, LEVELS, 0, MasteryPicks.EMPTY));
    }

    @Test
    void aSecondPickAtTheSameLevelIsRefusedWhicheverOptionItIs() {
        MasteryPicks picks = MasteryPicks.EMPTY.with(5, PickOption.A);

        assertEquals(PickRules.PickResult.ALREADY_PICKED, PickRules.checkPick(5, LEVELS, 10, picks));
        assertEquals(PickRules.PickResult.OK, PickRules.checkPick(6, LEVELS, 10, picks), "another level is still free");
    }

    @Test
    void aRespecWithNothingPickedIsRefusedEvenWhenTheCooldownIsOver() {
        assertEquals(PickRules.RespecResult.NOTHING_TO_RESET, PickRules.checkRespec(1_000, 0, MasteryPicks.EMPTY));
        assertEquals(PickRules.RespecResult.NOTHING_TO_RESET, PickRules.checkRespec(1_000, 5_000, MasteryPicks.EMPTY), "and it does not matter what the cooldown says");
    }

    @Test
    void aRespecWaitsForTheCooldownAndIsAllowedFromTheTickItEnds() {
        MasteryPicks picks = MasteryPicks.EMPTY.with(1, PickOption.B);

        assertEquals(PickRules.RespecResult.ON_COOLDOWN, PickRules.checkRespec(6_999, 7_000, picks));
        assertEquals(PickRules.RespecResult.OK, PickRules.checkRespec(7_000, 7_000, picks));
        assertEquals(PickRules.RespecResult.OK, PickRules.checkRespec(0, 0, picks), "a player who never reset has no wait");
    }

    @Test
    void theTimeLeftNeverGoesBelowZero() {
        assertEquals(40, PickRules.remainingTicks(60, 100));
        assertEquals(0, PickRules.remainingTicks(100, 100));
        assertEquals(0, PickRules.remainingTicks(500, 100));
    }
}
