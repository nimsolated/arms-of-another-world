package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class SiphonLinkTest {

    private static final UUID TARGET = UUID.randomUUID();

    @Test
    void theFirstDrainIsOneIntervalAfterTheCast() {
        SiphonLink link = SiphonLink.start(TARGET, 100, 6, 20);

        assertFalse(link.due(119));
        assertTrue(link.due(120));
        assertEquals(6, link.instancesLeft());
        assertEquals(TARGET, link.target());
    }

    @Test
    void sixDrainsOneSecondApartThenTheLinkIsOver() {
        SiphonLink link = SiphonLink.start(TARGET, 0, 6, 20);

        for (int drain = 1; drain <= 5; drain++) {
            assertTrue(link.due(drain * 20L), "drain " + drain);
            link = link.afterDrain(drain * 20L, 20);
            assertEquals(6 - drain, link.instancesLeft());
            assertFalse(link.due(drain * 20L), "the next one is a second later");
        }
        assertTrue(link.due(120));
        assertNull(link.afterDrain(120, 20), "the sixth drain is the last");
    }

    @Test
    void aLateTickDoesNotMakeUpForTheMissedDrains() {
        SiphonLink link = SiphonLink.start(TARGET, 0, 6, 20);

        SiphonLink next = link.afterDrain(75, 20);

        assertEquals(95, next.nextDrainAt(), "a second after the late tick, not a burst of drains");
        assertFalse(next.due(94));
    }

    @Test
    void aSingleInstanceLinkEndsAfterItsFirstDrain() {
        assertNull(SiphonLink.start(TARGET, 0, 1, 20).afterDrain(20, 20));
    }

    @Test
    void invalidLinksAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> SiphonLink.start(TARGET, 0, 0, 20));
        assertThrows(IllegalArgumentException.class, () -> SiphonLink.start(TARGET, 0, 6, 0));
        assertThrows(IllegalArgumentException.class, () -> SiphonLink.start(TARGET, 0, 6, -20));
    }
}
