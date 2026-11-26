package io.github.nimsolated.armsofanotherworld.framework.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.nimsolated.armsofanotherworld.framework.hud.HudLayout.Rect;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class HudLayoutTest {

    private static List<Rect> everything(HudLayout layout) {
        List<Rect> all = new ArrayList<>(layout.slots());
        all.addAll(layout.labels());
        all.add(layout.status());
        return all;
    }

    private static void assertNothingOverlaps(HudLayout layout, String what) {
        List<Rect> all = everything(layout);
        for (int first = 0; first < all.size(); first++) {
            for (int second = first + 1; second < all.size(); second++) {
                assertFalse(all.get(first).overlaps(all.get(second)), what + ": " + all.get(first) + " overlaps " + all.get(second));
            }
        }
    }

    @Test
    void theStandardLayoutHasTheDocumentedNumbers() {
        HudLayout layout = HudLayout.standard();

        assertEquals(180, layout.totalWidth(), "4 * 32 + 40 + 4 * 3");
        assertEquals(5, layout.slots().size(), "the passive, three abilities and the ultimate");
        assertEquals(List.of(0, 35, 70, 105, 140), layout.slots().stream().map(Rect::x).toList());
        assertEquals(List.of(32, 32, 32, 32, 40), layout.slots().stream().map(Rect::width).toList());
        assertEquals(List.of(-32, -32, -32, -32, -40), layout.slots().stream().map(Rect::y).toList(), "slots grow up from the baseline");
        assertEquals(-42, layout.labels().get(0).y(), "a label is 9 tall with a 1 pixel gap above its slot");
        assertEquals(-50, layout.labels().get(4).y(), "the ultimate's label is higher, over its taller slot");
        assertEquals(-69, layout.status().y(), "above the highest label with a 3 pixel gap, 16 tall");
        assertEquals(180, layout.status().width());
    }

    @Test
    void nothingOverlapsInTheStandardLayout() {
        assertNothingOverlaps(HudLayout.standard(), "standard");
    }

    @Test
    void nothingOverlapsWhateverTheSizesAndGapsAre() {
        for (int small : new int[] {12, 20, 24, 40}) {
            for (int large : new int[] {16, 30, 48}) {
                for (int gap : new int[] {1, 4, 9}) {
                    for (int labelHeight : new int[] {6, 9, 14}) {
                        HudLayout layout = HudLayout.compute(List.of(small, small, small, large), gap, labelHeight, 1, 16, 3);
                        assertNothingOverlaps(layout, "sizes " + small + "/" + large + " gap " + gap + " label " + labelHeight);
                    }
                }
            }
        }
    }

    @Test
    void everyLabelStaysInsideTheColumnOfItsOwnSlotAndAboveIt() {
        HudLayout layout = HudLayout.standard();

        for (int index = 0; index < layout.slots().size(); index++) {
            Rect slot = layout.slots().get(index);
            Rect label = layout.labels().get(index);
            assertTrue(label.x() >= slot.x() && label.right() <= slot.right(), "label " + index + " is inside its slot's columns");
            assertTrue(label.bottom() < slot.y(), "label " + index + " is above its slot with a gap");
        }
    }

    @Test
    void theStatusRowIsAboveEveryLabelWithAGap() {
        HudLayout layout = HudLayout.standard();

        for (Rect label : layout.labels()) {
            assertTrue(layout.status().bottom() < label.y(), "the status row ends above " + label);
        }
    }

    @Test
    void invalidSizesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> HudLayout.compute(List.of(), 4, 9, 1, 16, 3));
        assertThrows(IllegalArgumentException.class, () -> HudLayout.compute(List.of(24, 0), 4, 9, 1, 16, 3));
        assertThrows(IllegalArgumentException.class, () -> HudLayout.compute(List.of(24, 24), 0, 9, 1, 16, 3), "slots must not touch");
        assertThrows(IllegalArgumentException.class, () -> HudLayout.compute(List.of(24, 24), 4, 9, 0, 16, 3), "a label must not touch its slot");
        assertThrows(IllegalArgumentException.class, () -> HudLayout.compute(List.of(24, 24), 4, 9, 1, 16, 0), "the status row must not touch a label");
    }
}
