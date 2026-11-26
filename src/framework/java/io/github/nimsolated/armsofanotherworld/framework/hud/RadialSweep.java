package io.github.nimsolated.armsofanotherworld.framework.hud;

import java.util.ArrayList;
import java.util.List;

/**
 * The outline of a clockwise sweep over a square, for a cooldown that is drawn as a fan of triangles from the center.
 * Points are in a unit square with the origin at the top left and y growing downwards, as on a screen. Knows nothing of
 * how it is drawn.
 */
public final class RadialSweep {

    /** A point in the unit square. */
    public record Point(double x, double y) {
    }

    /** Where a sweep that has turned this far from the top reaches a corner of the square. */
    private static final double[] CORNER_FRACTIONS = {0.125, 0.375, 0.625, 0.875};
    private static final Point[] CORNERS = {new Point(1, 0), new Point(1, 1), new Point(0, 1), new Point(0, 0)};
    private static final Point CENTER = new Point(0.5, 0.5);

    private RadialSweep() {
    }

    /**
     * The fan covering the sweep from {@code from} to {@code to}, each a fraction of a full turn clockwise from the top.
     * The first point is the center, and the rest follow the border. It is empty when the sweep is empty. Values outside
     * 0 to 1 are clamped, and a value that is not a number draws nothing.
     */
    public static List<Point> wedge(double from, double to) {
        if (Double.isNaN(from) || Double.isNaN(to)) {
            return List.of();
        }
        double start = Math.clamp(from, 0.0, 1.0);
        double end = Math.clamp(to, 0.0, 1.0);
        if (end <= start) {
            return List.of();
        }
        List<Point> points = new ArrayList<>();
        points.add(CENTER);
        points.add(borderPoint(start));
        for (int index = 0; index < CORNER_FRACTIONS.length; index++) {
            if (CORNER_FRACTIONS[index] > start && CORNER_FRACTIONS[index] < end) {
                points.add(CORNERS[index]);
            }
        }
        points.add(borderPoint(end));
        return List.copyOf(points);
    }

    /** Where a ray from the center, turned this far clockwise from straight up, meets the border of the square. */
    private static Point borderPoint(double fraction) {
        double angle = fraction * 2 * Math.PI;
        double dx = Math.sin(angle);
        double dy = -Math.cos(angle);
        // Scaling the direction until its larger part reaches half a side puts it on the border.
        double scale = 0.5 / Math.max(Math.abs(dx), Math.abs(dy));
        return new Point(0.5 + dx * scale, 0.5 + dy * scale);
    }
}
