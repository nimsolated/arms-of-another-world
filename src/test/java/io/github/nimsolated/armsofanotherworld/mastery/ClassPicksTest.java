package io.github.nimsolated.armsofanotherworld.mastery;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.nimsolated.armsofanotherworld.framework.mastery.MasteryPicks;
import io.github.nimsolated.armsofanotherworld.framework.mastery.PickOption;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The counters of a class: permanent progress that the picks and their respec never touch. */
class ClassPicksTest {

    @Test
    void aCounterStartsAtNothingAndIsSetAndReadByName() {
        ClassPicks picks = ClassPicks.EMPTY;
        assertEquals(0, picks.counter("verdict_kills"));

        ClassPicks counted = picks.withCounter("verdict_kills", 3).withCounter("other", 1);
        assertEquals(3, counted.counter("verdict_kills"));
        assertEquals(1, counted.counter("other"));
        assertEquals(0, picks.counter("verdict_kills"), "the original is not changed");
    }

    @Test
    void aCounterNeverGoesBelowNothing() {
        assertEquals(0, ClassPicks.EMPTY.withCounter("kills", -5).counter("kills"));
    }

    @Test
    void changingThePicksOrTheRespecTimeKeepsEveryCounter() {
        ClassPicks counted = ClassPicks.EMPTY.withCounter("verdict_kills", 7);

        ClassPicks picked = counted.withPicks(MasteryPicks.EMPTY.with(1, PickOption.A));
        assertEquals(7, picked.counter("verdict_kills"));
        assertEquals(7, picked.withPicks(MasteryPicks.EMPTY).withRespecReadyAt(5_000).counter("verdict_kills"), "a reset of the picks keeps it");
        assertEquals(5_000, picked.withRespecReadyAt(5_000).respecReadyAt());
    }

    @Test
    void theTwoArgumentFormHasNoCounters() {
        assertEquals(Map.of(), new ClassPicks(MasteryPicks.EMPTY, 0).counters());
    }
}
