package io.github.nimsolated.armsofanotherworld.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import io.github.nimsolated.armsofanotherworld.crimsonreaper.ScytheAnimations;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ScytheSwing;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** A swing that plays at a faster speed (the Agile Reaper pick plays the combo at 200%) is as old as the clock says times the speed. */
class ScytheSwingSpeedTest {

    private static final int PLAYER = 77;

    @AfterEach
    void clear() {
        ScytheSwingStore.clear();
    }

    @Test
    void aSwingAtTwoHundredPercentIsAtTheSamePlaceInHalfTheTime() {
        ScytheSwingStore.start(PLAYER, ScytheAnimations.COMBO_1, 100, 200);

        assertEquals(ScytheSwing.at(ScytheAnimations.COMBO_1, 0.2), ScytheSwingStore.params(PLAYER, 102), "2 ticks in is 0.2 s of the animation");
    }

    @Test
    void aSwingAtTwoHundredPercentEndsAfterHalfAsLong() {
        ScytheSwingStore.start(PLAYER, ScytheAnimations.COMBO_1, 100, 200);

        ScytheSwingStore.prune(104, id -> true);
        assertEquals(ScytheAnimations.COMBO_1, ScytheSwingStore.animation(PLAYER), "0.4 s of animation in 4 ticks, not over yet (it lasts 0.5 s)");
        ScytheSwingStore.prune(105, id -> true);
        assertNull(ScytheSwingStore.animation(PLAYER), "over after 5 ticks instead of 10");
    }

    @Test
    void theUsualSpeedAndABadSpeedBothPlayAsWritten() {
        ScytheSwingStore.start(PLAYER, ScytheAnimations.COMBO_1, 100);
        assertEquals(ScytheSwing.at(ScytheAnimations.COMBO_1, 0.2), ScytheSwingStore.params(PLAYER, 104));

        ScytheSwingStore.start(PLAYER, ScytheAnimations.COMBO_1, 100, 0);
        assertEquals(ScytheSwing.at(ScytheAnimations.COMBO_1, 0.2), ScytheSwingStore.params(PLAYER, 104), "a speed of nothing is taken as the usual");
        ScytheSwingStore.start(PLAYER, ScytheAnimations.COMBO_1, 100, -50);
        assertEquals(ScytheSwing.at(ScytheAnimations.COMBO_1, 0.2), ScytheSwingStore.params(PLAYER, 104), "and so is a negative one");
    }
}
