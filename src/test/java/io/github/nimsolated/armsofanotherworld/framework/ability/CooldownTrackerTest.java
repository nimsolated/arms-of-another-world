package io.github.nimsolated.armsofanotherworld.framework.ability;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

class CooldownTrackerTest {

    @Test
    void anAbilityThatWasNeverUsedIsReady() {
        CooldownTracker<String> tracker = CooldownTracker.empty();

        assertEquals(0, tracker.remainingTicks("siphon", 0));
        assertEquals(0, tracker.remainingTicks("siphon", 0));
    }

    @Test
    void aStartedCooldownCountsDownAndIsReadyOnTheExactTick() {
        CooldownTracker<String> tracker = CooldownTracker.<String>empty().started("siphon", 100, 320);

        assertEquals(320, tracker.remainingTicks("siphon", 100));
        assertEquals(1, tracker.remainingTicks("siphon", 419));
        assertTrue(tracker.remainingTicks("siphon", 419) > 0);
        assertEquals(0, tracker.remainingTicks("siphon", 420), "ready at start + duration");
        assertEquals(0, tracker.remainingTicks("siphon", 5000), "never negative");
    }

    @Test
    void abilitiesCountDownIndependentlyAndStartingOneKeepsTheOthers() {
        CooldownTracker<String> tracker = CooldownTracker.<String>empty().started("siphon", 0, 100).started("pact", 10, 50);

        assertEquals(40, tracker.remainingTicks("pact", 20));
        assertEquals(80, tracker.remainingTicks("siphon", 20));
    }

    @Test
    void startingAgainReplacesTheOldCooldown() {
        CooldownTracker<String> tracker = CooldownTracker.<String>empty().started("siphon", 0, 100).started("siphon", 90, 20);

        assertEquals(20, tracker.remainingTicks("siphon", 90));
        assertEquals(0, tracker.remainingTicks("siphon", 110));
    }

    @Test
    void aZeroDurationIsReadyAtOnce() {
        assertEquals(0, CooldownTracker.<String>empty().started("siphon", 50, 0).remainingTicks("siphon", 50));
    }

    @Test
    void startingNeverChangesTheOriginal() {
        CooldownTracker<String> original = CooldownTracker.empty();
        original.started("siphon", 0, 100);

        assertEquals(0, original.remainingTicks("siphon", 0));
        assertTrue(original.entries().isEmpty());
    }

    @Test
    void prunedDropsOnlyTheCooldownsThatAreOver() {
        CooldownTracker<String> tracker = CooldownTracker.<String>empty().started("short", 0, 10).started("long", 0, 100);

        assertEquals(Map.of("long", 100L), tracker.pruned(10).entries(), "an entry that is ready exactly now is over");
        assertEquals(Map.of("short", 10L, "long", 100L), tracker.pruned(9).entries());
    }

    @Test
    void clearingACooldownMakesThatAbilityReadyAndLeavesTheOthersAlone() {
        CooldownTracker<String> tracker = CooldownTracker.<String>empty().started("siphon", 0, 100).started("verdict", 0, 2600);

        CooldownTracker<String> cleared = tracker.cleared("verdict");

        assertEquals(0, cleared.remainingTicks("verdict", 10));
        assertEquals(90, cleared.remainingTicks("siphon", 10));
        assertEquals(2590, tracker.remainingTicks("verdict", 10), "the original is untouched");
        assertTrue(cleared.cleared("never used").entries().equals(cleared.entries()), "clearing an unused ability changes nothing");
    }

    @Test
    void anInvalidDurationIsRejected() {
        CooldownTracker<String> tracker = CooldownTracker.empty();

        assertThrows(IllegalArgumentException.class, () -> tracker.started("siphon", 0, -1));
    }
}
