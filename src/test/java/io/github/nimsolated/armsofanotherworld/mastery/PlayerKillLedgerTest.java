package io.github.nimsolated.armsofanotherworld.mastery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class PlayerKillLedgerTest {

    private static final UUID VICTIM = new UUID(0, 1);
    private static final UUID OTHER = new UUID(0, 2);
    private static final long WINDOW = PlayerKillLedger.WINDOW_TICKS;

    @Test
    void theFirstKillOfAPlayerHasNoRepeats() {
        assertEquals(0, PlayerKillLedger.EMPTY.record(VICTIM, 0).repeats());
    }

    @Test
    void everyKillOfTheSamePlayerInsideTheWindowCountsAsOneMoreRepeat() {
        PlayerKillLedger ledger = PlayerKillLedger.EMPTY;
        for (int expectedRepeats = 0; expectedRepeats < 4; expectedRepeats++) {
            PlayerKillLedger.Recorded recorded = ledger.record(VICTIM, expectedRepeats * 100L);
            assertEquals(expectedRepeats, recorded.repeats());
            ledger = recorded.ledger();
        }
    }

    @Test
    void killsOfOtherPlayersDoNotCount() {
        PlayerKillLedger ledger = PlayerKillLedger.EMPTY.record(VICTIM, 0).ledger();

        assertEquals(0, ledger.record(OTHER, 10).repeats());
    }

    /** Ten minutes are 12,000 ticks: a kill that old no longer counts, and one a tick younger still does. */
    @Test
    void aKillOutsideTheWindowNoLongerCounts() {
        PlayerKillLedger ledger = PlayerKillLedger.EMPTY.record(VICTIM, 0).ledger();

        assertEquals(1, ledger.record(VICTIM, WINDOW - 1).repeats());
        assertEquals(0, ledger.record(VICTIM, WINDOW).repeats());
    }

    @Test
    void oldEntriesAreForgottenSoTheLedgerStaysSmall() {
        PlayerKillLedger ledger = PlayerKillLedger.EMPTY;
        for (int i = 0; i < 500; i++) {
            ledger = ledger.record(new UUID(1, i), i * (WINDOW + 1)).ledger();
        }

        assertEquals(1, ledger.entries().size());
    }

    @Test
    void theNumberOfEntriesIsBoundedEvenInsideTheWindow() {
        PlayerKillLedger ledger = PlayerKillLedger.EMPTY;
        for (int i = 0; i < 500; i++) {
            ledger = ledger.record(new UUID(1, i), i).ledger();
        }

        assertTrue(ledger.entries().size() <= PlayerKillLedger.MAX_ENTRIES);
    }

    @Test
    void recordingDoesNotChangeTheOriginal() {
        PlayerKillLedger original = PlayerKillLedger.EMPTY;
        original.record(VICTIM, 0);

        assertTrue(original.isEmpty());
    }
}
