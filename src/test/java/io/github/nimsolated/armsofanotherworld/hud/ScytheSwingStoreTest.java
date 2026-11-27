package io.github.nimsolated.armsofanotherworld.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import io.github.nimsolated.armsofanotherworld.crimsonreaper.ScytheAnimations;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ScytheSwing;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class ScytheSwingStoreTest {

    private static final int PLAYER = 7;

    @AfterEach
    void forgetEverything() {
        ScytheSwingStore.clear();
    }

    @Test
    void aPlayerWithNoSwingIsAtTheReadyStance() {
        assertEquals(ScytheSwing.REST, ScytheSwingStore.params(PLAYER, 100));
    }

    @Test
    void aSwingFollowsTheTimeSinceItStarted() {
        ScytheSwingStore.start(PLAYER, ScytheAnimations.COMBO_1, 100);

        assertEquals(ScytheSwing.REST, ScytheSwingStore.params(PLAYER, 100));
        assertEquals(ScytheSwing.at(ScytheAnimations.COMBO_1, 0.2), ScytheSwingStore.params(PLAYER, 104), "4 ticks later is 0.2 s");
        assertEquals(ScytheSwing.REST, ScytheSwingStore.params(PLAYER, 200), "and it is over after its length");
    }

    @Test
    void aStopEndsAChargeButNeverCutsAHitShort() {
        ScytheSwingStore.start(PLAYER, ScytheAnimations.CHARGE, 100);
        ScytheSwingStore.stop(PLAYER);
        assertEquals(ScytheSwing.REST, ScytheSwingStore.params(PLAYER, 110), "the charge is over");

        ScytheSwingStore.start(PLAYER, ScytheAnimations.COMBO_2, 100);
        ScytheSwingStore.stop(PLAYER);
        assertNotEquals(ScytheSwing.REST, ScytheSwingStore.params(PLAYER, 105), "a hit that is playing goes on");
        assertEquals(ScytheSwing.at(ScytheAnimations.COMBO_2, 0.25), ScytheSwingStore.params(PLAYER, 105));
    }

    @Test
    void aNewSwingReplacesTheOneThatWasPlaying() {
        ScytheSwingStore.start(PLAYER, ScytheAnimations.CHARGE, 100);
        ScytheSwingStore.start(PLAYER, ScytheAnimations.COMBO_3, 110);

        assertEquals(ScytheSwing.at(ScytheAnimations.COMBO_3, 0.2), ScytheSwingStore.params(PLAYER, 114));
    }

    @Test
    void finishedSwingsAndSwingsOfPlayersWhoPutTheScytheAwayAreForgotten() {
        ScytheSwingStore.start(1, ScytheAnimations.COMBO_1, 100);
        ScytheSwingStore.start(2, ScytheAnimations.CHARGE, 100);
        ScytheSwingStore.start(3, ScytheAnimations.CHARGE, 100);

        ScytheSwingStore.prune(1000, id -> id != 3);

        assertEquals(1, ScytheSwingStore.size(), "the finished hit and the player who put it away are gone, the held charge stays");
        assertNotEquals(ScytheSwing.REST, ScytheSwingStore.params(2, 1000));
    }
}
