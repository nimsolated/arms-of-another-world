package io.github.nimsolated.armsofanotherworld.mastery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DamageLedgerTest {

    private static final double TOLERANCE = 1e-9;

    @Test
    void anEmptyLedgerIsNotMostlyEnvironmental() {
        assertFalse(DamageLedger.EMPTY.mostlyEnvironmental());
    }

    @Test
    void damageAddsUpAndRemembersHowMuchWasEnvironmental() {
        DamageLedger ledger = DamageLedger.EMPTY.add(15, true).add(5, false);

        assertEquals(20, ledger.total(), TOLERANCE);
        assertEquals(15, ledger.environmental(), TOLERANCE);
    }

    @Test
    void moreThanHalfEnvironmentalCountsAsMostly() {
        assertTrue(DamageLedger.EMPTY.add(15, true).add(5, false).mostlyEnvironmental());
        assertFalse(DamageLedger.EMPTY.add(5, true).add(15, false).mostlyEnvironmental());
    }

    /** Exactly half is not "most", so a mob a player dealt half of the damage to still gives full XP. */
    @Test
    void exactlyHalfIsNotMostly() {
        assertFalse(DamageLedger.EMPTY.add(10, true).add(10, false).mostlyEnvironmental());
    }

    @Test
    void addingDoesNotChangeTheOriginal() {
        DamageLedger original = DamageLedger.EMPTY.add(4, true);
        original.add(100, false);

        assertEquals(4, original.total(), TOLERANCE);
    }

    @Test
    void storedValuesAreRepairedInsteadOfFailingTheLoad() {
        assertEquals(new DamageLedger(10, 4), DamageLedger.repaired(10, 4));
        assertEquals(new DamageLedger(10, 10), DamageLedger.repaired(10, 20));
        assertEquals(DamageLedger.EMPTY, DamageLedger.repaired(Double.NaN, 5));
        assertEquals(DamageLedger.EMPTY, DamageLedger.repaired(-5, 3));
        assertEquals(DamageLedger.EMPTY, DamageLedger.repaired(Double.POSITIVE_INFINITY, 1));
        assertEquals(new DamageLedger(10, 0), DamageLedger.repaired(10, -2));
        assertEquals(new DamageLedger(10, 0), DamageLedger.repaired(10, Double.NaN));
    }

    @Test
    void badAmountsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> DamageLedger.EMPTY.add(-1, true));
        assertThrows(IllegalArgumentException.class, () -> DamageLedger.EMPTY.add(Double.NaN, false));
        assertThrows(IllegalArgumentException.class, () -> DamageLedger.EMPTY.add(Double.POSITIVE_INFINITY, false));
        assertThrows(IllegalArgumentException.class, () -> new DamageLedger(5, 6));
        assertThrows(IllegalArgumentException.class, () -> new DamageLedger(-1, 0));
    }
}
