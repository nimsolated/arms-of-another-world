package io.github.nimsolated.armsofanotherworld.mastery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class HitLedgerTest {

    private static final UUID A = new UUID(0, 1);
    private static final UUID B = new UUID(0, 2);

    @Test
    void anEmptyLedgerHasNoHits() {
        assertTrue(HitLedger.<String>empty().isEmpty());
        assertTrue(HitLedger.<String>empty().within(100, 200).isEmpty());
    }

    @Test
    void aHitRemembersTheClassItWasMadeWith() {
        HitLedger<String> ledger = HitLedger.<String>empty().with(A, "reaper", 10);

        assertEquals(Map.of(A, "reaper"), ledger.within(10, 200));
    }

    @Test
    void aNewerHitReplacesTheOlderOneOfTheSameAttacker() {
        HitLedger<String> ledger = HitLedger.<String>empty().with(A, "reaper", 10).with(A, "warden", 50);

        assertEquals(Map.of(A, "warden"), ledger.within(60, 200));
    }

    /** The assist window is 10 s, which is 200 ticks: a hit 200 ticks ago still counts, 201 does not. */
    @Test
    void onlyHitsInsideTheWindowAreReturned() {
        HitLedger<String> ledger = HitLedger.<String>empty().with(A, "reaper", 0).with(B, "reaper", 150);

        assertEquals(Map.of(A, "reaper", B, "reaper"), ledger.within(200, 200));
        assertEquals(Map.of(B, "reaper"), ledger.within(201, 200));
        assertTrue(ledger.within(351, 200).isEmpty());
    }

    @Test
    void allReturnsEveryAttackerWhateverTheirAge() {
        HitLedger<String> ledger = HitLedger.<String>empty().with(A, "reaper", 0).with(B, "reaper", 1_000_000);

        assertEquals(Map.of(A, "reaper", B, "reaper"), ledger.all());
    }

    @Test
    void addingDoesNotChangeTheOriginal() {
        HitLedger<String> original = HitLedger.empty();
        original.with(A, "reaper", 0);

        assertTrue(original.isEmpty());
    }
}
