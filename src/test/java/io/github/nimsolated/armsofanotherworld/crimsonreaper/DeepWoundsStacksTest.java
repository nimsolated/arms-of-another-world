package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.UUID;
import java.util.function.ToDoubleFunction;
import org.junit.jupiter.api.Test;

class DeepWoundsStacksTest {

    private static final double TOLERANCE = 1e-9;
    private static final UUID FIRST = new UUID(0, 1);
    private static final UUID SECOND = new UUID(0, 2);
    private static final ToDoubleFunction<UUID> SHARE_OF_ML_0 = owner -> DeepWoundsMath.sharePerStack(0);

    @Test
    void aNewStateHasNoStacks() {
        assertTrue(DeepWoundsStacks.EMPTY.isEmpty());
        assertEquals(0, DeepWoundsStacks.EMPTY.stacks(FIRST));
    }

    @Test
    void eachHitAddsStacksUpToTheCap() {
        DeepWoundsStacks stacks = DeepWoundsStacks.EMPTY;
        for (int hit = 1; hit <= 9; hit++) {
            stacks = stacks.hit(FIRST, 10, 1, hit);
            assertEquals(Math.min(hit, 6), stacks.stacks(FIRST), "after " + hit + " hits");
        }
    }

    @Test
    void aChargedAttackAddsTwoAndTheSurplusIsLost() {
        DeepWoundsStacks stacks = DeepWoundsStacks.EMPTY.hit(FIRST, 10, 2, 0);
        assertEquals(2, stacks.stacks(FIRST));

        stacks = stacks.hit(FIRST, 10, 2, 1).hit(FIRST, 10, 2, 2).hit(FIRST, 10, 2, 3);
        assertEquals(6, stacks.stacks(FIRST));
    }

    /** A hit that would add a stack refreshes every stack, even when the cap means nothing is added. */
    @Test
    void aHitAtTheCapStillRefreshesTheDuration() {
        DeepWoundsStacks stacks = DeepWoundsStacks.EMPTY.hit(FIRST, 10, 6, 0);

        stacks = stacks.hit(FIRST, 10, 1, 100);

        assertEquals(6, stacks.stacks(FIRST));
        assertEquals(6, stacks.pruned(220).stacks(FIRST), "the refreshed stacks last until 100 + 120 = 220");
        assertEquals(0, stacks.pruned(221).stacks(FIRST));
    }

    @Test
    void stacksLastSixSecondsAndAreStillThereAtTheLastTick() {
        DeepWoundsStacks stacks = DeepWoundsStacks.EMPTY.hit(FIRST, 10, 3, 0);

        assertEquals(3, stacks.pruned(120).stacks(FIRST));
        assertTrue(stacks.pruned(121).isEmpty());
    }

    /** Expired stacks are only pruned on a bleed tick, so a hit between their expiry and that tick must not bring them back. */
    @Test
    void aHitAfterTheStacksExpiredStartsOverInsteadOfReviving() {
        DeepWoundsStacks stacks = DeepWoundsStacks.EMPTY.hit(FIRST, 10, 6, 0);

        stacks = stacks.hit(FIRST, 10, 1, 130);

        assertEquals(1, stacks.stacks(FIRST), "the six from tick 0 ran out at 120");
    }

    @Test
    void aHitOnTheLastTickOfTheStacksStillAddsToThem() {
        DeepWoundsStacks stacks = DeepWoundsStacks.EMPTY.hit(FIRST, 10, 3, 0);

        assertEquals(4, stacks.hit(FIRST, 10, 1, 120).stacks(FIRST));
    }

    @Test
    void everyStackKeepsTheOtherworldlyPowerFromWhenItWasApplied() {
        DeepWoundsStacks stacks = DeepWoundsStacks.EMPTY.hit(FIRST, 10, 1, 0).hit(FIRST, 30, 1, 5);

        DeepWoundsStacks.Ticked ticked = stacks.tick(20, SHARE_OF_ML_0);

        assertEquals(0.15 * 10 + 0.15 * 30, ticked.damage().get(FIRST), TOLERANCE);
    }

    @Test
    void theBleedIsDueOnceASecondStartingAfterTheFirstStack() {
        DeepWoundsStacks stacks = DeepWoundsStacks.EMPTY.hit(FIRST, 10, 1, 100);

        assertFalse(stacks.due(100));
        assertFalse(stacks.due(119));
        assertTrue(stacks.due(120));

        DeepWoundsStacks.Ticked ticked = stacks.tick(120, SHARE_OF_ML_0);
        assertFalse(ticked.state().due(139));
        assertTrue(ticked.state().due(140));
    }

    @Test
    void aLateTickDoesNotCauseABurstOfMissedTicks() {
        DeepWoundsStacks stacks = DeepWoundsStacks.EMPTY.hit(FIRST, 10, 1, 0);

        DeepWoundsStacks.Ticked ticked = stacks.tick(60, SHARE_OF_ML_0);

        assertFalse(ticked.state().due(60));
        assertTrue(ticked.state().due(80));
    }

    @Test
    void sixStacksDealTheDesignTablesDamageEverySecondForSixTicks() {
        // Mastery level 10 with a power of 15: 6 stacks of 4.5 are 27 a second, and 162 over the six ticks.
        ToDoubleFunction<UUID> level10 = owner -> DeepWoundsMath.sharePerStack(10);
        DeepWoundsStacks state = DeepWoundsStacks.EMPTY.hit(FIRST, 15, 6, 0);

        double total = 0;
        int ticks = 0;
        for (long now = 20; now <= 140; now += 20) {
            if (!state.due(now)) {
                continue;
            }
            DeepWoundsStacks.Ticked ticked = state.tick(now, level10);
            state = ticked.state();
            if (!ticked.damage().isEmpty()) {
                total += ticked.damage().get(FIRST);
                ticks++;
            }
        }

        assertEquals(6, ticks);
        assertEquals(162.0, total, TOLERANCE);
        assertTrue(state.isEmpty(), "the stacks are gone after the sixth tick expires");
    }

    @Test
    void ownersKeepSeparateStacksCapsAndDamage() {
        DeepWoundsStacks stacks = DeepWoundsStacks.EMPTY.hit(FIRST, 10, 6, 0).hit(SECOND, 20, 2, 0);

        assertEquals(6, stacks.stacks(FIRST));
        assertEquals(2, stacks.stacks(SECOND));

        Map<UUID, Double> damage = stacks.tick(20, SHARE_OF_ML_0).damage();
        assertEquals(6 * 0.15 * 10, damage.get(FIRST), TOLERANCE);
        assertEquals(2 * 0.15 * 20, damage.get(SECOND), TOLERANCE);
    }

    @Test
    void withoutRemovesOnlyThatOwner() {
        DeepWoundsStacks stacks = DeepWoundsStacks.EMPTY.hit(FIRST, 10, 6, 0).hit(SECOND, 20, 2, 0).without(FIRST);

        assertEquals(0, stacks.stacks(FIRST));
        assertEquals(2, stacks.stacks(SECOND));
    }

    @Test
    void changingAStateNeverChangesTheOriginal() {
        DeepWoundsStacks original = DeepWoundsStacks.EMPTY.hit(FIRST, 10, 2, 0);

        original.hit(FIRST, 10, 4, 1);
        original.without(FIRST);
        original.tick(20, SHARE_OF_ML_0);

        assertEquals(2, original.stacks(FIRST));
    }

    @Test
    void badInputIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> DeepWoundsStacks.EMPTY.hit(FIRST, -1, 1, 0));
        assertThrows(IllegalArgumentException.class, () -> DeepWoundsStacks.EMPTY.hit(FIRST, Double.NaN, 1, 0));
        assertThrows(IllegalArgumentException.class, () -> DeepWoundsStacks.EMPTY.hit(FIRST, 10, 0, 0));
    }
}
