package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

/** The stacks with the Deeper Wounds and Infected Wounds picks: a cap of twelve, and stacks that bleed Otherworldly Damage. */
class DeepWoundsPickStacksTest {

    private static final UUID REAPER = UUID.randomUUID();
    private static final double TOLERANCE = 1e-9;

    @Test
    void aCapOfTwelveLetsTwelveStacksIn() {
        DeepWoundsStacks stacks = DeepWoundsStacks.EMPTY;
        for (int hit = 0; hit < 8; hit++) {
            stacks = stacks.hit(REAPER, 10, false, 2, 12, hit);
        }
        assertEquals(12, stacks.stacks(REAPER), "two a hit, and the cap stops it at twelve");
        assertEquals(DeepWoundsStacks.MAX_STACKS, stacks.visibleStacks(), "no more than six are drawn");
    }

    @Test
    void theUsualCapStaysSix() {
        DeepWoundsStacks stacks = DeepWoundsStacks.EMPTY.hit(REAPER, 10, 4, 0).hit(REAPER, 10, 4, 1);
        assertEquals(6, stacks.stacks(REAPER));
    }

    @Test
    void aCapLoweredBelowWhatIsThereKeepsTheStacksAddsNoneAndRefreshesThem() {
        DeepWoundsStacks stacks = DeepWoundsStacks.EMPTY.hit(REAPER, 10, false, 12, 12, 0);

        DeepWoundsStacks later = stacks.hit(REAPER, 10, false, 3, 6, 100);

        assertEquals(12, later.stacks(REAPER), "the stacks that exist stay");
        assertEquals(100 + DeepWoundsStacks.DURATION_TICKS, later.owners().get(REAPER).expiresAt(), "and are refreshed by the hit");
    }

    @Test
    void aCapOfZeroIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> DeepWoundsStacks.EMPTY.hit(REAPER, 10, false, 1, 0, 0));
    }

    @Test
    void weaponAndOtherworldlyStacksOfOneReaperBleedSeparately() {
        DeepWoundsStacks stacks = DeepWoundsStacks.EMPTY
                .hit(REAPER, 10, false, 2, 6, 0)
                .hit(REAPER, 30, true, 1, 6, 1);

        DeepWoundsStacks.Ticked ticked = stacks.tick(20, owner -> 0.2);

        assertEquals(2 * 10 * 0.2, ticked.damage().get(REAPER), TOLERANCE, "the two weapon stacks of 10 power");
        assertEquals(30 * 0.2, ticked.otherworldlyDamage().get(REAPER), TOLERANCE, "the one otherworldly stack of 30 power");
    }

    @Test
    void aStackRemembersItsTypeEvenAfterOthersAreAddedLater() {
        DeepWoundsStacks stacks = DeepWoundsStacks.EMPTY.hit(REAPER, 10, true, 1, 6, 0).hit(REAPER, 20, false, 1, 6, 1);

        assertTrue(stacks.owners().get(REAPER).stacks().get(0).otherworldly(), "the first");
        assertTrue(!stacks.owners().get(REAPER).stacks().get(1).otherworldly(), "the second");
        assertEquals(java.util.List.of(10.0, 20.0), stacks.owners().get(REAPER).powerSnapshots(), "and the powers in order");
    }

    @Test
    void aReaperWithOnlyWeaponStacksHasNoOtherworldlyBleed() {
        DeepWoundsStacks.Ticked ticked = DeepWoundsStacks.EMPTY.hit(REAPER, 10, 3, 0).tick(20, owner -> 0.15);

        assertEquals(3 * 10 * 0.15, ticked.damage().get(REAPER), TOLERANCE);
        assertEquals(0.0, ticked.otherworldlyDamage().get(REAPER), TOLERANCE);
    }
}
