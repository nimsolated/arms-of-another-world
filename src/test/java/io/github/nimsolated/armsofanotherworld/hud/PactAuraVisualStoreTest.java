package io.github.nimsolated.armsofanotherworld.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class PactAuraVisualStoreTest {

    @AfterEach
    void forgetEverything() {
        PactAuraVisualStore.clear();
    }

    @Test
    void anAuraIsKeptForItsReaperWithItsEnd() {
        PactAuraVisualStore.record(3, 200);
        assertTrue(PactAuraVisualStore.isActive(3));
        assertEquals(200L, PactAuraVisualStore.auras().get(3));
        assertFalse(PactAuraVisualStore.isActive(4));
    }

    @Test
    void aNewAuraOfTheSameReaperReplacesTheOldOne() {
        PactAuraVisualStore.record(3, 200);
        PactAuraVisualStore.record(3, 400);
        assertEquals(400L, PactAuraVisualStore.auras().get(3));
        assertEquals(1, PactAuraVisualStore.auras().size());
    }

    @Test
    void anEndOfZeroOrLessMeansThePactIsOver() {
        PactAuraVisualStore.record(3, 200);
        PactAuraVisualStore.record(3, 0);
        assertFalse(PactAuraVisualStore.isActive(3), "the aura and the teal glow stop when the server says the Pact is over");
    }

    @Test
    void anAuraWhoseEndHasPassedIsForgottenOnItsOwnSoALostMessageCannotLeaveItOnForever() {
        PactAuraVisualStore.record(3, 200);
        PactAuraVisualStore.prune(200, id -> true);
        assertTrue(PactAuraVisualStore.isActive(3), "it is still on the tick it ends on");
        PactAuraVisualStore.prune(201, id -> true);
        assertFalse(PactAuraVisualStore.isActive(3), "and gone after it");
    }

    @Test
    void aReaperWhoIsGoneOrDeadTakesTheirAuraWithThem() {
        PactAuraVisualStore.record(3, 500);
        PactAuraVisualStore.record(4, 500);
        PactAuraVisualStore.prune(100, id -> id != 3);
        assertFalse(PactAuraVisualStore.isActive(3));
        assertTrue(PactAuraVisualStore.isActive(4));
    }

    @Test
    void leavingTheWorldClearsEveryAura() {
        PactAuraVisualStore.record(3, 500);
        PactAuraVisualStore.clear();
        assertTrue(PactAuraVisualStore.auras().isEmpty());
    }
}
