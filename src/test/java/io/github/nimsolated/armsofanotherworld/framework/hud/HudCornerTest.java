package io.github.nimsolated.armsofanotherworld.framework.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class HudCornerTest {

    /** A 100 by 50 box on a 480 by 270 screen, 4 pixels from the edges, with 25 pixels already drawn at the top. */
    @ParameterizedTest
    @CsvSource({
        "TOP_LEFT, 4, 29",
        "TOP_RIGHT, 376, 29",
        "BOTTOM_LEFT, 4, 216",
    })
    void aBoxGoesInItsCornerAndOnlyATopOneMakesRoomForWhatIsAlreadyThere(HudCorner corner, double x, double y) {
        assertEquals(x, corner.x(480, 100, 4));
        assertEquals(y, corner.y(270, 50, 4, 25));
    }
}
