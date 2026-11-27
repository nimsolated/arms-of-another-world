package io.github.nimsolated.armsofanotherworld.framework.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class DamageNumberKindTest {

    @Test
    void theColorsAreTheOnesTheGddDecided() {
        assertEquals(0xFF8A3D, DamageNumberKind.WEAPON.rgb(), "Weapon Damage orange");
        assertEquals(0x3EB489, DamageNumberKind.OTHERWORLDLY.rgb(), "Otherworldly Damage teal green");
        assertEquals(0xFFEAA5, DamageNumberKind.PURE.rgb(), "Pure Damage light gold, between white and #FFD54A");
    }

    @Test
    void pureDamageIsHalfWayBetweenWhiteAndTheOldGold() {
        int white = 0xFFFFFF;
        int oldGold = 0xFFD54A;
        for (int shift : new int[] {16, 8, 0}) {
            int middle = ((white >> shift & 0xFF) + (oldGold >> shift & 0xFF)) / 2;
            int actual = DamageNumberKind.PURE.rgb() >> shift & 0xFF;
            // The blue channel is 164.5, which the GDD rounds up, so one step either way is fine.
            assertEquals(middle, actual, 1, "channel at shift " + shift);
        }
    }

    @Test
    void theIdsAreStableBecauseTheyTravelInAMessage() {
        assertEquals(0, DamageNumberKind.WEAPON.id());
        assertEquals(1, DamageNumberKind.OTHERWORLDLY.id());
        assertEquals(2, DamageNumberKind.PURE.id());
        assertEquals(Optional.of(DamageNumberKind.OTHERWORLDLY), DamageNumberKind.byId(1));
    }

    @Test
    void anIdThatIsNotOneOfTheKindsIsNone() {
        assertEquals(Optional.empty(), DamageNumberKind.byId(3));
        assertEquals(Optional.empty(), DamageNumberKind.byId(-1));
        assertEquals(Optional.empty(), DamageNumberKind.byId(Integer.MAX_VALUE));
    }
}
