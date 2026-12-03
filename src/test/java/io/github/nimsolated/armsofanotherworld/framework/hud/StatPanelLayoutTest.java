package io.github.nimsolated.armsofanotherworld.framework.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class StatPanelLayoutTest {

    private static final int FONT_HEIGHT = 9;

    @Test
    void eachColumnIsAsWideAsItsWidestText() {
        StatPanelLayout.Layout layout = StatPanelLayout.of(new int[] {10, 30, 20, 5}, FONT_HEIGHT);

        // Left column: 9 icon + 2 gap + 20 text = 31 from x 3; right column starts 6 later.
        assertEquals(3, layout.cells().get(0).x());
        assertEquals(31, layout.cells().get(0).width());
        assertEquals(40, layout.cells().get(1).x());
        assertEquals(41, layout.cells().get(1).width());
        assertEquals(3 + 31 + 6 + 41 + 3, layout.width());
        assertEquals(3 * 2 + 2 * 11, layout.height());
    }

    @Test
    void cellsGoRowByRowWithTheTextBesideTheIcon() {
        StatPanelLayout.Layout layout = StatPanelLayout.of(new int[] {10, 10, 10, 10}, FONT_HEIGHT);

        StatPanelLayout.Cell third = layout.cells().get(2);
        assertEquals(3, third.x());
        assertEquals(3 + 11, third.y());
        assertEquals(third.y() + 1, third.iconY());
        assertEquals(third.x() + 9 + 2, third.textX());
    }

    @Test
    void cellAtFindsTheCellUnderAPointAndNothingInTheGaps() {
        StatPanelLayout.Layout layout = StatPanelLayout.of(new int[] {10, 10, 10, 10}, FONT_HEIGHT);

        assertEquals(0, layout.cellAt(3, 3));
        assertEquals(3, layout.cellAt(layout.cells().get(3).x() + 1, 15));
        assertEquals(-1, layout.cellAt(0, 0), "the padding is no cell");
        assertEquals(-1, layout.cellAt(3 + 21 + 1, 5), "the gap between columns is no cell");
    }

    @Test
    void onlyWholeRowsOfTwo() {
        assertThrows(IllegalArgumentException.class, () -> StatPanelLayout.of(new int[] {1, 2, 3}, FONT_HEIGHT));
        assertThrows(IllegalArgumentException.class, () -> StatPanelLayout.of(new int[0], FONT_HEIGHT));
    }
}
