package io.github.nimsolated.armsofanotherworld.framework.combat;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AttackPressGateTest {

    @Test
    void theFirstClickIsAPressToReport() {
        AttackPressGate gate = new AttackPressGate();
        assertFalse(gate.isHeld(), "nothing is held at the start");
        assertTrue(gate.shouldReport());
        assertTrue(gate.isHeld());
    }

    @Test
    void theClicksOfAHeldButtonAreNotReportedAgain() {
        AttackPressGate gate = new AttackPressGate();
        assertTrue(gate.shouldReport());
        // The game clicks again on every tick of a hold while the crosshair is on a block.
        for (int tick = 0; tick < 40; tick++) {
            assertFalse(gate.shouldReport(), "tick " + tick + " of the hold must not restart it");
        }
        assertTrue(gate.isHeld());
    }

    @Test
    void aNewPressAfterTheReleaseIsReportedAgain() {
        AttackPressGate gate = new AttackPressGate();
        assertTrue(gate.shouldReport());
        gate.reset();
        assertFalse(gate.isHeld());
        assertTrue(gate.shouldReport(), "a quick tap after another one is its own press");
        assertFalse(gate.shouldReport());
    }

    @Test
    void aCancelledHoldOpensTheGateToo() {
        AttackPressGate gate = new AttackPressGate();
        gate.shouldReport();
        gate.reset();
        gate.reset();
        assertFalse(gate.isHeld(), "resetting twice is harmless");
        assertTrue(gate.shouldReport());
    }
}
