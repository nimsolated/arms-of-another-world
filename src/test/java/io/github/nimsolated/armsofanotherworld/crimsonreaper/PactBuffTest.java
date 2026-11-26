package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PactBuffTest {

    @Test
    void theBuffLastsUntilItsExpiryTickAndIsOverAtExactlyThatTick() {
        PactBuff buff = PactBuff.startedAt(100, 180);

        assertFalse(buff.expired(100));
        assertFalse(buff.expired(279), "9 seconds is 180 ticks, so the last active tick is 279");
        assertTrue(buff.expired(280));
        assertTrue(buff.expired(10_000));
    }

    @Test
    void aZeroDurationIsOverAtOnce() {
        assertTrue(PactBuff.startedAt(50, 0).expired(50));
    }
}
