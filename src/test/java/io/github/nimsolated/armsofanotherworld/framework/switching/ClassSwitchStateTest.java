package io.github.nimsolated.armsofanotherworld.framework.switching;

import static io.github.nimsolated.armsofanotherworld.framework.switching.ClassSwitchState.Phase.ACTIVE;
import static io.github.nimsolated.armsofanotherworld.framework.switching.ClassSwitchState.Phase.ATTUNING;
import static io.github.nimsolated.armsofanotherworld.framework.switching.ClassSwitchState.Phase.NEUTRAL;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.nimsolated.armsofanotherworld.framework.switching.ClassSwitchState.Timings;
import org.junit.jupiter.api.Test;

/** The state table of the game design document, in ticks: 20 ticks are one second. */
class ClassSwitchStateTest {

    private static final Timings FIVE_SECONDS = new Timings(100);
    /** The server default: 2 s to attune. */
    private static final Timings DESIGN_TIMINGS = new Timings(40);

    private final ClassSwitchState<String> state = new ClassSwitchState<>();

    @Test
    void startsNeutralWithNothingHeld() {
        assertEquals(NEUTRAL, state.phase());
        assertNull(state.heldClass());
        assertNull(state.activeClass());
        assertEquals(NEUTRAL, state.update(null, 0, FIVE_SECONDS));
    }

    @Test
    void enteringAClassAttunesThenBecomesActive() {
        assertEquals(ATTUNING, state.update("reaper", 0, FIVE_SECONDS));
        assertNull(state.activeClass(), "abilities stay locked while attuning");
        assertEquals(100, state.ticksRemaining(0));

        assertEquals(ATTUNING, state.update("reaper", 99, FIVE_SECONDS));
        assertEquals(1, state.ticksRemaining(99));

        assertEquals(ACTIVE, state.update("reaper", 100, FIVE_SECONDS));
        assertEquals("reaper", state.activeClass());
        assertEquals(0, state.ticksRemaining(100));
    }

    /** The worked example of the design document: leaving at 1 s and coming back at 1.5 s, ready at 3.5 s. */
    @Test
    void theDesignDocumentExample() {
        assertEquals(ATTUNING, state.update("reaper", 0, DESIGN_TIMINGS)); // 0 s, ready at 2 s
        assertEquals(NEUTRAL, state.update(null, 20, DESIGN_TIMINGS)); // 1 s: leaves
        assertEquals(ATTUNING, state.update("reaper", 30, DESIGN_TIMINGS)); // 1.5 s: attunes again, with no wait first
        assertEquals(ATTUNING, state.update("reaper", 69, DESIGN_TIMINGS));
        assertEquals(1, state.ticksRemaining(69), "attunement ends at 70, which is 3.5 s");
        assertEquals(ACTIVE, state.update("reaper", 70, DESIGN_TIMINGS));
    }

    @Test
    void comingBackToAClassAtOnceAttunesAgainFromTheStart() {
        state.update("reaper", 0, FIVE_SECONDS);
        state.update("reaper", 100, FIVE_SECONDS);
        assertEquals(ACTIVE, state.phase());

        assertEquals(NEUTRAL, state.update(null, 200, FIVE_SECONDS));
        assertEquals(ATTUNING, state.update("reaper", 200, FIVE_SECONDS), "there is no wait after leaving");
        assertEquals(100, state.ticksRemaining(200));
        assertEquals(ACTIVE, state.update("reaper", 300, FIVE_SECONDS));
    }

    @Test
    void switchingStraightFromOneClassToAnotherAttunesTheNewOneAtOnce() {
        state.update("reaper", 0, FIVE_SECONDS);
        state.update("reaper", 100, FIVE_SECONDS);

        assertEquals(ATTUNING, state.update("warden", 200, FIVE_SECONDS));
        assertEquals("warden", state.heldClass());
        assertNull(state.activeClass());
        assertEquals(ACTIVE, state.update("warden", 300, FIVE_SECONDS));
        assertEquals("warden", state.activeClass());
    }

    @Test
    void holdingTheSameClassChangesNothing() {
        state.update("reaper", 0, FIVE_SECONDS);

        assertEquals(ATTUNING, state.update("reaper", 50, FIVE_SECONDS));
        assertEquals(50, state.ticksRemaining(50));
    }

    @Test
    void aZeroDelayMakesTheClassActiveAtOnce() {
        Timings instant = new Timings(0);

        assertEquals(ACTIVE, state.update("reaper", 0, instant));
        assertEquals(NEUTRAL, state.update(null, 1, instant));
        assertEquals(ACTIVE, state.update("reaper", 1, instant));
    }

    @Test
    void resetClearsTheClassAndTheTimer() {
        state.update("reaper", 0, FIVE_SECONDS);

        state.reset();

        assertEquals(NEUTRAL, state.phase());
        assertNull(state.heldClass());
        assertEquals(0, state.ticksRemaining(1));
        assertEquals(ATTUNING, state.update("reaper", 11, FIVE_SECONDS));
    }

    @Test
    void timeNeverGoesBackwards() {
        state.update("reaper", 100, FIVE_SECONDS);

        assertEquals(ATTUNING, state.update("reaper", 50, FIVE_SECONDS));
        assertEquals(100, state.ticksRemaining(50), "a clock that runs backwards is treated as standing still");
    }

    @Test
    void negativeTimingsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Timings(-1));
    }
}
