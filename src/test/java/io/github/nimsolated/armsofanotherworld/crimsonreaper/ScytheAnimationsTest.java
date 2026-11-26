package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ScytheAnimationsTest {

    @Test
    void eachHitOfTheComboPlaysItsOwnAnimationInOrder() {
        assertEquals("combo_1", ScytheAnimations.forComboHit(0), "the horizontal sweep");
        assertEquals("combo_2", ScytheAnimations.forComboHit(1), "the reverse sweep");
        assertEquals("combo_3", ScytheAnimations.forComboHit(2), "the overhead slam");
    }

    @Test
    void theStringStartsOverAfterTheLastHitAndNeverFailsOnAStrayIndex() {
        assertEquals("combo_1", ScytheAnimations.forComboHit(3));
        assertEquals("combo_2", ScytheAnimations.forComboHit(4));
        assertEquals("combo_3", ScytheAnimations.forComboHit(-1));
        assertEquals("combo_1", ScytheAnimations.forComboHit(Integer.MAX_VALUE - Integer.MAX_VALUE % 3));
    }

    @Test
    void theComboHasAsManyAnimationsAsTheStringHasHits() {
        assertEquals(ReaperCombat.HITS_IN_STRING, ScytheAnimations.COMBO.size());
    }

    @Test
    void theFileNameOfAnAnimationIsItsTriggerUnderTheModelsName() {
        assertEquals("animation.crimson_reaper_scythe.reap", ScytheAnimations.animationName(ScytheAnimations.REAP));
    }

    @Test
    void onlyTheChargeStaysRaisedUntilAnotherAnimationStarts() {
        for (String trigger : ScytheAnimations.ALL) {
            assertEquals(ScytheAnimations.CHARGE.equals(trigger), ScytheAnimations.holdsLastPose(trigger), trigger);
        }
        assertFalse(ScytheAnimations.holdsLastPose(ScytheAnimations.REAP));
        assertTrue(ScytheAnimations.ALL.containsAll(ScytheAnimations.COMBO));
    }

    @Test
    void everyTriggerIsDistinct() {
        assertEquals(ScytheAnimations.ALL.size(), ScytheAnimations.ALL.stream().distinct().count());
    }
}
