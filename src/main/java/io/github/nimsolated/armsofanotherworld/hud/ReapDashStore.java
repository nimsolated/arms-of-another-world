package io.github.nimsolated.armsofanotherworld.hud;

import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReapDashRun;

/** The dash of this player's own charged attack that their client is running, if any. Only touched on the client's main thread, and it holds no client classes. */
public final class ReapDashStore {

    private static ReapDashRun run;

    private ReapDashStore() {
    }

    /** A new dash replaces one that is running. */
    public static void start(int ticks, double blocks, double yawDegrees) {
        run = new ReapDashRun(ticks, blocks, yawDegrees);
    }

    /** The running dash, or null when there is none. */
    public static ReapDashRun current() {
        return run;
    }

    public static void clear() {
        run = null;
    }
}
