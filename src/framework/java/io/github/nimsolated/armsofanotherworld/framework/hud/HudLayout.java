package io.github.nimsolated.armsofanotherworld.framework.hud;

import java.util.ArrayList;
import java.util.List;

/**
 * Where everything of a class HUD goes, worked out from the sizes alone so that tests can prove nothing overlaps. All
 * numbers are pixels. The origin is the bottom left corner of the first slot, x grows to the right and y grows
 * downwards, so everything above the baseline has a negative y.
 */
public record HudLayout(List<Rect> slots, List<Rect> labels, Rect status, Rect footer, int totalWidth) {

    private static final int SLOT_SIZE = 32;
    private static final int ULTIMATE_SIZE = 40;
    private static final int SLOT_GAP = 3;
    private static final int LABEL_HEIGHT = 9;
    private static final int LABEL_GAP = 1;
    private static final int STATUS_HEIGHT = 16;
    private static final int STATUS_GAP = 3;
    private static final int FOOTER_HEIGHT = 10;
    private static final int FOOTER_GAP = 2;
    /** The space between the two halves of the status row. */
    public static final int STATUS_HALVES_GAP = 4;

    /** A rectangle with its top left corner at (x, y). */
    public record Rect(int x, int y, int width, int height) {

        public int right() {
            return x + width;
        }

        public int bottom() {
            return y + height;
        }

        /** Whether the point is inside: the left and top edges are, the right and bottom ones are not. */
        public boolean contains(double pointX, double pointY) {
            return pointX >= x && pointX < right() && pointY >= y && pointY < bottom();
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
        return compute(List.of(SLOT_SIZE, SLOT_SIZE, SLOT_SIZE, SLOT_SIZE, ULTIMATE_SIZE), SLOT_GAP, LABEL_HEIGHT, LABEL_GAP, STATUS_HEIGHT, STATUS_GAP, FOOTER_HEIGHT, FOOTER_GAP);
    }

    /**
     * Slots in a row on the baseline, a label row directly above each slot confined to that slot's columns, one status
     * row above the highest label, and a footer row below the slots. The gaps are at least one pixel, so nothing ever
     * touches.
     */
    public static HudLayout compute(List<Integer> slotSizes, int slotGap, int labelHeight, int labelGap, int statusHeight, int statusGap,
            int footerHeight, int footerGap) {
        if (slotSizes.isEmpty() || slotSizes.stream().anyMatch(size -> size < 1) || slotGap < 1 || labelHeight < 1
                || labelGap < 1 || statusHeight < 1 || statusGap < 1 || footerHeight < 1 || footerGap < 1) {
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
        Rect footer = new Rect(0, footerGap, totalWidth, footerHeight);
        return new HudLayout(slots, labels, status, footer, totalWidth);
    }

    /**
     * The status row split into a left and a right half with a gap between, for two things that share it. The halves are
     * each as wide as the row allows, and never overlap or leave the row.
     */
    public List<Rect> statusHalves(int gap) {
        if (gap < 1 || gap >= status.width()) {
            throw new IllegalArgumentException("the gap must be at least 1 and less than the row: " + gap);
        }
        int half = (status.width() - gap) / 2;
        Rect left = new Rect(status.x(), status.y(), half, status.height());
        Rect right = new Rect(status.right() - half, status.y(), half, status.height());
        return List.of(left, right);
    }
}
