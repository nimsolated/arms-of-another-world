package io.github.nimsolated.armsofanotherworld.framework.hud;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A cooldown sweep over a square icon, as rows of pixel runs. The part of the icon that is still cooling down is the part
 * of a clockwise turn, starting at the top, that has not been swept yet, so it shrinks clockwise and ends at the top.
 * Drawing it as filled runs needs nothing but a way to fill a rectangle. Knows nothing of how it is drawn.
 */
public final class RadialSweep {

    /** A run of pixels in one row, from {@code start} up to but not including {@code end}. */
    public record Span(int start, int end) {
    }

    /** Takes each run of pixels that is still cooling down, row by row from the top. */
    @FunctionalInterface
    public interface SpanSink {
        void accept(int row, int start, int end);
    }

    /**
     * How far round the clock each pixel's center is, by the size of the square, since a HUD draws its sweep every frame and the angles never
     * change. shortcut: one array per size ever asked for, which a HUD keeps to a few (its slot sizes at each scale); bound it if sizes become free.
     */
    private static final Map<Integer, double[]> TURNS_BY_SIZE = new ConcurrentHashMap<>();

    private RadialSweep() {
    }

    /**
     * For each pixel row from the top, the runs of pixels whose centers are in the part of the square that is still
     * cooling down, given the fraction of the cooldown that has passed. A fraction below 0 counts as 0 and one above 1
     * as 1, and a number that is not one counts as 1, which covers nothing.
     */
    public static List<List<Span>> rowSpans(int size, double elapsedFraction) {
        requireSize(size);
        List<List<Span>> rows = new ArrayList<>(size);
        for (int y = 0; y < size; y++) {
            rows.add(new ArrayList<>());
        }
        forEachSpan(size, elapsedFraction, (row, start, end) -> rows.get(row).add(new Span(start, end)));
        return rows.stream().map(List::copyOf).toList();
    }

    /** The same runs as {@link #rowSpans}, handed to {@code sink} as they are found, so drawing them makes no lists. */
    public static void forEachSpan(int size, double elapsedFraction, SpanSink sink) {
        requireSize(size);
        double elapsed = Double.isNaN(elapsedFraction) ? 1.0 : Math.clamp(elapsedFraction, 0.0, 1.0);
        double[] turns = TURNS_BY_SIZE.computeIfAbsent(size, RadialSweep::turnsOf);
        for (int y = 0; y < size; y++) {
            int runStart = -1;
            for (int x = 0; x < size; x++) {
                boolean cooling = turns[y * size + x] >= elapsed;
                if (cooling && runStart < 0) {
                    runStart = x;
                } else if (!cooling && runStart >= 0) {
                    sink.accept(y, runStart, x);
                    runStart = -1;
                }
            }
            if (runStart >= 0) {
                sink.accept(y, runStart, size);
            }
        }
    }

    private static void requireSize(int size) {
        if (size < 1) {
            throw new IllegalArgumentException("size must be positive: " + size);
        }
    }

    private static double[] turnsOf(int size) {
        double middle = size / 2.0;
        double[] turns = new double[size * size];
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                turns[y * size + x] = turnFromTop(x + 0.5 - middle, y + 0.5 - middle);
            }
        }
        return turns;
    }

    /** How far round the clock a point is from straight up, clockwise, as a fraction of a turn from 0 up to but not including 1. */
    private static double turnFromTop(double dx, double dy) {
        double turn = Math.atan2(dx, -dy) / (2 * Math.PI);
        return turn < 0 ? turn + 1 : turn;
    }
}
