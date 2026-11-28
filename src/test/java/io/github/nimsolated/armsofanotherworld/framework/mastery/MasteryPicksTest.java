package io.github.nimsolated.armsofanotherworld.framework.mastery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class MasteryPicksTest {

    @Test
    void aPickIsReadBackAndTheOriginalIsNotChanged() {
        MasteryPicks empty = MasteryPicks.EMPTY;
        MasteryPicks picked = empty.with(5, PickOption.B);

        assertEquals(Optional.of(PickOption.B), picked.get(5));
        assertEquals(Optional.empty(), picked.get(6));
        assertTrue(empty.isEmpty(), "with() makes a new value");
        assertFalse(picked.isEmpty());
    }

    @Test
    void aPickCountsOnlyAtItsLevelWithItsOptionAndFromTheLevelItIsFor() {
        MasteryPicks picks = MasteryPicks.EMPTY.with(5, PickOption.A);

        assertTrue(picks.isActive(5, PickOption.A, 5), "exactly at the level");
        assertTrue(picks.isActive(5, PickOption.A, 10), "above it");
        assertFalse(picks.isActive(5, PickOption.A, 4), "a lowered level switches it off but does not delete it");
        assertEquals(Optional.of(PickOption.A), picks.get(5), "it is still stored");
        assertFalse(picks.isActive(5, PickOption.B, 10), "the other option does not count");
        assertFalse(picks.isActive(6, PickOption.A, 10), "another level does not count");
    }

    @Test
    void thePickLevelMustBePositive() {
        assertThrows(IllegalArgumentException.class, () -> MasteryPicks.EMPTY.with(0, PickOption.A));
    }

    @Test
    void theOptionsAreFoundByTheirIdAndNameAndNothingElse() {
        assertEquals(Optional.of(PickOption.A), PickOption.byId(0));
        assertEquals(Optional.of(PickOption.B), PickOption.byId(1));
        assertEquals(Optional.empty(), PickOption.byId(2));
        assertEquals(Optional.empty(), PickOption.byId(-1));
        assertEquals(Optional.of(PickOption.B), PickOption.byName("B"));
        assertEquals(Optional.empty(), PickOption.byName("b"));
        assertEquals(Optional.empty(), PickOption.byName("C"));
    }
}
