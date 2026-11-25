package io.github.nimsolated.armsofanotherworld.framework.switching;

import static io.github.nimsolated.armsofanotherworld.framework.switching.ClassSwitchState.Phase.ACTIVE;
import static io.github.nimsolated.armsofanotherworld.framework.switching.ClassSwitchState.Phase.ATTUNING;
import static io.github.nimsolated.armsofanotherworld.framework.switching.ClassSwitchState.Phase.INERT;
import static io.github.nimsolated.armsofanotherworld.framework.switching.ClassSwitchState.Phase.NEUTRAL;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.nimsolated.armsofanotherworld.framework.switching.ClassSwitchState.Timings;
import org.junit.jupiter.api.Test;

/**
 * The state table of the game design document, in ticks: 100 is the 5 s attunement delay and 100 is the 5 s swap lock,
 * so 20 ticks are one second.
 */
class ClassSwitchStateTest {

    private static final Timings FIVE_SECONDS = new Timings(100, 100);

    private final ClassSwitchState<String> state = new ClassSwitchState<>();

    @Test
    void startsNeutralWithNothingHeld() {
        assertEquals(NEUTRAL, state.phase());
        assertNull(state.heldClass());
        assertNull(state.activeClass());
        assertEquals(NEUTRAL, state.update(null, 0, FIVE_SECONDS));
    }

    @Test
    void enteringAClassWithNoLockAttunesThenBecomesActive() {
        assertEquals(ATTUNING, state.update("reaper", 0, FIVE_SECONDS));
        assertNull(state.activeClass(), "abilities stay locked while attuning");
        assertEquals(100, state.ticksRemaining(0));

        assertEquals(ATTUNING, state.update("reaper", 99, FIVE_SECONDS));
        assertEquals(1, state.ticksRemaining(99));

        assertEquals(ACTIVE, state.update("reaper", 100, FIVE_SECONDS));
        assertEquals("reaper", state.activeClass());
        assertEquals(0, state.ticksRemaining(100));
    }

    /** The worked example of the design document: ready at 13 s after leaving at 3 s and returning at 4 s. */
    @Test
    void theDesignDocumentExample() {
        assertEquals(ATTUNING, state.update("reaper", 0, FIVE_SECONDS)); // 0 s
        assertEquals(NEUTRAL, state.update(null, 60, FIVE_SECONDS)); // 3 s: leaves, the lock restarts to 8 s
        assertEquals(INERT, state.update("reaper", 80, FIVE_SECONDS)); // 4 s: the lock is still running
        assertEquals(INERT, state.update("reaper", 159, FIVE_SECONDS));
        assertEquals(1, state.ticksRemaining(159), "the lock ends at 160, which is 8 s");
    }

    @Test
    void theLockEndingWhileStillHeldStartsAttunementAndANewLock() {
        state.update("reaper", 0, FIVE_SECONDS);
        state.update(null, 60, FIVE_SECONDS);
        state.update("reaper", 80, FIVE_SECONDS);

        assertEquals(INERT, state.update("reaper", 159, FIVE_SECONDS));
        assertEquals(ATTUNING, state.update("reaper", 160, FIVE_SECONDS)); // 8 s
        assertEquals(100, state.ticksRemaining(160));
        assertEquals(ATTUNING, state.update("reaper", 259, FIVE_SECONDS));
        assertEquals(ACTIVE, state.update("reaper", 260, FIVE_SECONDS)); // 13 s
    }

    @Test
    void leavingAnInertWeaponDoesNotRestartTheLock() {
        state.update("reaper", 0, FIVE_SECONDS); // lock until 100
        state.update(null, 10, FIVE_SECONDS); // leaves an attuning class: lock until 110
        assertEquals(INERT, state.update("reaper", 20, FIVE_SECONDS));
        assertEquals(NEUTRAL, state.update(null, 30, FIVE_SECONDS)); // leaves an inert weapon: no new lock

        assertEquals(INERT, state.update("reaper", 109, FIVE_SECONDS));
        assertEquals(ATTUNING, state.update("reaper", 110, FIVE_SECONDS));
    }

    @Test
    void leavingAnActiveClassStartsTheLock() {
        state.update("reaper", 0, FIVE_SECONDS);
        state.update("reaper", 100, FIVE_SECONDS);
        assertEquals(ACTIVE, state.phase());

        assertEquals(NEUTRAL, state.update(null, 200, FIVE_SECONDS)); // lock until 300
        assertEquals(INERT, state.update("reaper", 299, FIVE_SECONDS));
        assertEquals(ATTUNING, state.update("reaper", 300, FIVE_SECONDS));
    }

    @Test
    void switchingStraightFromOneClassToAnotherLocksTheNewOne() {
        state.update("reaper", 0, FIVE_SECONDS);
        state.update("reaper", 100, FIVE_SECONDS);

        assertEquals(INERT, state.update("warden", 200, FIVE_SECONDS)); // lock until 300
        assertEquals("warden", state.heldClass());
        assertNull(state.activeClass());
        assertEquals(ATTUNING, state.update("warden", 300, FIVE_SECONDS));
        assertEquals(ACTIVE, state.update("warden", 400, FIVE_SECONDS));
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
        Timings instant = new Timings(0, 0);

        assertEquals(ACTIVE, state.update("reaper", 0, instant));
        assertEquals(NEUTRAL, state.update(null, 1, instant));
        assertEquals(ACTIVE, state.update("reaper", 1, instant), "no lock, no delay");
    }

    @Test
    void aZeroLockStillAttunes() {
        Timings noLock = new Timings(100, 0);

        state.update("reaper", 0, noLock);
        state.update(null, 10, noLock);

        assertEquals(ATTUNING, state.update("reaper", 10, noLock));
    }

    @Test
    void resetClearsTheClassAndBothTimers() {
        state.update("reaper", 0, FIVE_SECONDS);
        state.update(null, 10, FIVE_SECONDS); // a lock is running

        state.reset();

        assertEquals(NEUTRAL, state.phase());
        assertNull(state.heldClass());
        assertEquals(ATTUNING, state.update("reaper", 11, FIVE_SECONDS), "a death leaves no lock behind");
    }

    @Test
    void timeNeverGoesBackwards() {
        state.update("reaper", 100, FIVE_SECONDS);

        assertEquals(ATTUNING, state.update("reaper", 50, FIVE_SECONDS));
        assertEquals(100, state.ticksRemaining(50), "a clock that runs backwards is treated as standing still");
    }

    @Test
    void negativeTimingsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Timings(-1, 100));
        assertThrows(IllegalArgumentException.class, () -> new Timings(100, -1));
    }
}
