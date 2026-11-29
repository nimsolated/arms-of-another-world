package io.github.nimsolated.armsofanotherworld.framework.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.nimsolated.armsofanotherworld.framework.hud.RadialSweep.Span;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class RadialSweepTest {

    private static final List<Span> NONE = List.of();

    private static int covered(List<List<Span>> rows) {
        return rows.stream().flatMap(List::stream).mapToInt(span -> span.end() - span.start()).sum();
    }

    @Test
    void aSweepThatHasNotStartedCoversEveryPixel() {
        List<List<Span>> rows = RadialSweep.rowSpans(4, 0);

        assertEquals(4, rows.size());
        for (List<Span> row : rows) {
            assertEquals(List.of(new Span(0, 4)), row);
        }
    }

    @Test
    void aFinishedSweepCoversNothing() {
        assertEquals(0, covered(RadialSweep.rowSpans(4, 1)));
        assertEquals(0, covered(RadialSweep.rowSpans(4, 7)), "clamped to 1");
        assertEquals(0, covered(RadialSweep.rowSpans(4, Double.NaN)), "a number that is not one draws nothing");
    }

    @Test
    void aQuarterGoneLeavesEverythingButTheTopRightQuadrant() {
        List<List<Span>> rows = RadialSweep.rowSpans(4, 0.25);

        assertEquals(List.of(new Span(0, 2)), rows.get(0));
        assertEquals(List.of(new Span(0, 2)), rows.get(1));
        assertEquals(List.of(new Span(0, 4)), rows.get(2));
        assertEquals(List.of(new Span(0, 4)), rows.get(3));
    }

    @Test
    void halfGoneLeavesTheLeftHalfAndThreeQuartersGoneLeavesTheTopLeftQuadrant() {
        List<List<Span>> half = RadialSweep.rowSpans(4, 0.5);
        for (List<Span> row : half) {
            assertEquals(List.of(new Span(0, 2)), row, "the left half");
        }

        List<List<Span>> quarterLeft = RadialSweep.rowSpans(4, 0.75);
        assertEquals(List.of(new Span(0, 2)), quarterLeft.get(0));
        assertEquals(List.of(new Span(0, 2)), quarterLeft.get(1));
        assertEquals(NONE, quarterLeft.get(2));
        assertEquals(NONE, quarterLeft.get(3));
    }

    @Test
    void whatIsLeftIsTheShareThatIsStillCoolingDown() {
        int size = 20;
        for (double elapsed : new double[] {0.1, 0.3, 0.5, 0.8, 0.95}) {
            double share = covered(RadialSweep.rowSpans(size, elapsed)) / (double) (size * size);
            assertEquals(1 - elapsed, share, 0.04, "elapsed " + elapsed);
        }
    }

    @Test
    void theRunsOfARowAreInOrderAndNeverOverlapOrTouch() {
        for (double elapsed : new double[] {0.03, 0.05, 0.2, 0.6, 0.97}) {
            for (List<Span> row : RadialSweep.rowSpans(26, elapsed)) {
                int previousEnd = -1;
                for (Span span : row) {
                    assertTrue(span.start() < span.end(), "a run is never empty: " + span);
                    assertTrue(span.start() >= 0 && span.end() <= 26, "a run stays inside the icon: " + span);
                    assertTrue(span.start() > previousEnd, "runs are separate and in order: " + row);
                    previousEnd = span.end();
                }
            }
        }
    }

    @Test
    void aSweepAlwaysEndsClockwiseAtTheTop() {
        // Just before the end only a thin wedge left of the top is still cooling down, so only the top rows are touched.
        List<List<Span>> rows = RadialSweep.rowSpans(20, 0.97);

        assertTrue(!rows.get(0).isEmpty(), "the top row has some of it");
        assertEquals(NONE, rows.get(19), "the bottom row has none");
        for (List<Span> row : rows) {
            for (Span span : row) {
                assertTrue(span.end() <= 10, "only the left side, where a sweep that is about to end is");
            }
        }
    }

    /** The cached angles and the runs given to a sink must cover exactly the pixels the plain per-pixel computation does. */
    @Test
    void theCachedSweepMatchesThePlainComputationForEverySizeAndShare() {
        for (int size = 1; size <= 48; size++) {
            for (int step = 0; step <= 64; step++) {
                double elapsed = step / 64.0;
                assertEquals(plainRowSpans(size, elapsed), RadialSweep.rowSpans(size, elapsed), "size " + size + ", elapsed " + elapsed);
                List<List<Span>> sunk = new ArrayList<>();
                for (int row = 0; row < size; row++) {
                    sunk.add(new ArrayList<>());
                }
                RadialSweep.forEachSpan(size, elapsed, (row, start, end) -> sunk.get(row).add(new Span(start, end)));
                assertEquals(plainRowSpans(size, elapsed), sunk, "the sink, size " + size + ", elapsed " + elapsed);
            }
        }
    }

    /** The computation before the angles were cached, kept here as the reference. */
    private static List<List<Span>> plainRowSpans(int size, double elapsed) {
        double middle = size / 2.0;
        List<List<Span>> rows = new ArrayList<>();
        for (int y = 0; y < size; y++) {
            List<Span> row = new ArrayList<>();
            int runStart = -1;
            for (int x = 0; x < size; x++) {
                double turn = Math.atan2(x + 0.5 - middle, -(y + 0.5 - middle)) / (2 * Math.PI);
                boolean cooling = (turn < 0 ? turn + 1 : turn) >= elapsed;
                if (cooling && runStart < 0) {
                    runStart = x;
                } else if (!cooling && runStart >= 0) {
                    row.add(new Span(runStart, x));
                    runStart = -1;
                }
            }
            if (runStart >= 0) {
                row.add(new Span(runStart, size));
            }
            rows.add(row);
        }
        return rows;
    }
}
