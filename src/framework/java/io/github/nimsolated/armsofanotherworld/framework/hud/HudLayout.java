package io.github.nimsolated.armsofanotherworld.framework.hud;

import java.util.ArrayList;
import java.util.List;

/**
 * Where everything of a class HUD goes, worked out from the sizes alone so that tests can prove nothing overlaps. All
 * numbers are pixels. The origin is the bottom left corner of the first slot, x grows to the right and y grows
 * downwards, so everything above the baseline has a negative y.
 */
public record HudLayout(List<Rect> slots, List<Rect> labels, Rect status, int totalWidth) {

    private static final int SLOT_SIZE = 32;
    private static final int ULTIMATE_SIZE = 40;
    private static final int SLOT_GAP = 3;
    private static final int LABEL_HEIGHT = 9;
    private static final int LABEL_GAP = 1;
    private static final int STATUS_HEIGHT = 16;
    private static final int STATUS_GAP = 3;

    /** A rectangle with its top left corner at (x, y). */
    public record Rect(int x, int y, int width, int height) {

        public int right() {
            return x + width;
        }

        public int bottom() {
            return y + height;
        }

        /** Whether the insides of the two rectangles share any area. Rectangles that only touch do not overlap. */
        public boolean overlaps(Rect other) {
            return x < other.right() && other.x < right() && y < other.bottom() && other.y < bottom();
        }
    }

    public HudLayout {
        slots = List.copyOf(slots);
        labels = List.copyOf(labels);
    }

    /** A passive, three abilities and a larger ultimate, the layout of every class for now. */
    public static HudLayout standard() {
        return compute(List.of(SLOT_SIZE, SLOT_SIZE, SLOT_SIZE, SLOT_SIZE, ULTIMATE_SIZE), SLOT_GAP, LABEL_HEIGHT, LABEL_GAP, STATUS_HEIGHT, STATUS_GAP);
    }

    /**
     * Slots in a row on the baseline, a label row directly above each slot confined to that slot's columns, and one status
     * row above the highest label. The gaps are at least one pixel, so nothing ever touches.
     */
    public static HudLayout compute(List<Integer> slotSizes, int slotGap, int labelHeight, int labelGap, int statusHeight, int statusGap) {
        if (slotSizes.isEmpty() || slotSizes.stream().anyMatch(size -> size < 1) || slotGap < 1 || labelHeight < 1
                || labelGap < 1 || statusHeight < 1 || statusGap < 1) {
            throw new IllegalArgumentException("sizes must be positive and gaps at least one pixel");
        }
        List<Rect> slots = new ArrayList<>();
        List<Rect> labels = new ArrayList<>();
        int x = 0;
        int highestLabelTop = 0;
        for (int size : slotSizes) {
            slots.add(new Rect(x, -size, size, size));
            int labelTop = -size - labelGap - labelHeight;
            labels.add(new Rect(x, labelTop, size, labelHeight));
            highestLabelTop = Math.min(highestLabelTop, labelTop);
            x += size + slotGap;
        }
        int totalWidth = x - slotGap;
        Rect status = new Rect(0, highestLabelTop - statusGap - statusHeight, totalWidth, statusHeight);
        return new HudLayout(slots, labels, status, totalWidth);
    }
}
