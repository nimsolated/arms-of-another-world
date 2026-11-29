package io.github.nimsolated.armsofanotherworld.framework.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.nimsolated.armsofanotherworld.framework.hud.StackDisplay.Entry;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class StackDisplayTest {

    private static final long NOW = 1000;

    private static Entry entry(int stacks, long expiresAt, long updatedAt) {
        return new Entry(stacks, 6, expiresAt, updatedAt);
    }

    @Test
    void nothingToShowWhenThereAreNoEntries() {
        assertEquals(Optional.empty(), StackDisplay.choose(Map.of(), null, NOW));
        assertEquals(Optional.empty(), StackDisplay.choose(Map.of(), 7, NOW));
    }

    @Test
    void theCrosshairTargetWinsEvenWhenAnotherWasHitMoreRecently() {
        Map<Integer, Entry> entries = Map.of(7, entry(2, NOW + 100, NOW - 50), 8, entry(5, NOW + 100, NOW - 1));

        assertEquals(Optional.of(entry(2, NOW + 100, NOW - 50)), StackDisplay.choose(entries, 7, NOW));
    }

    @Test
    void withoutACrosshairTargetTheMostRecentlyHitOneIsShown() {
        Map<Integer, Entry> entries = Map.of(7, entry(2, NOW + 100, NOW - 50), 8, entry(5, NOW + 100, NOW - 1), 9, entry(3, NOW + 100, NOW - 20));

        assertEquals(Optional.of(entry(5, NOW + 100, NOW - 1)), StackDisplay.choose(entries, null, NOW));
        assertEquals(Optional.of(entry(5, NOW + 100, NOW - 1)), StackDisplay.choose(entries, 42, NOW), "a crosshair target with no entry counts as none");
    }

    @Test
    void anEntryIsStillShownOnItsExpiryTickLikeTheServerKeepsItAndOverAfter() {
        Map<Integer, Entry> entries = Map.of(7, entry(4, NOW, NOW - 100));

        assertEquals(Optional.of(entry(4, NOW, NOW - 100)), StackDisplay.choose(entries, 7, NOW), "the last tick of the stacks");
        assertEquals(Optional.empty(), StackDisplay.choose(entries, 7, NOW + 1), "over a tick later");
    }

    @Test
    void anExpiredCrosshairTargetFallsBackToALiveOne() {
        Map<Integer, Entry> entries = Map.of(7, entry(4, NOW - 5, NOW - 200), 8, entry(1, NOW + 40, NOW - 90));

        assertEquals(Optional.of(entry(1, NOW + 40, NOW - 90)), StackDisplay.choose(entries, 7, NOW));
    }

    @Test
    void anEntryWithNoStacksIsNotShown() {
        Map<Integer, Entry> entries = Map.of(7, entry(0, NOW + 100, NOW - 1));

        assertEquals(Optional.empty(), StackDisplay.choose(entries, 7, NOW));
    }

    @Test
    void whenTwoWereUpdatedTogetherTheOneWithMoreStacksIsShownWhateverTheOrderOfTheMap() {
        Entry few = entry(1, NOW + 100, NOW - 10);
        Entry many = entry(4, NOW + 100, NOW - 10);
        for (int round = 0; round < 20; round++) {
            Map<Integer, Entry> entries = new HashMap<>();
            entries.put(round, few);
            entries.put(1000 - round, many);
            assertEquals(Optional.of(many), StackDisplay.choose(entries, null, NOW));
        }
    }

    @Test
    void theChosenEntryCarriesItsOwnCountAndMaximum() {
        Entry chosen = StackDisplay.choose(Map.of(7, new Entry(4, 6, NOW + 100, NOW)), 7, NOW).orElseThrow();

        assertEquals(4, chosen.stacks());
        assertEquals(6, chosen.max());
        assertTrue(chosen.expiresAt() > NOW);
    }
}
