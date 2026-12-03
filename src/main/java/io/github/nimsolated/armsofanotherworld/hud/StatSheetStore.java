package io.github.nimsolated.armsofanotherworld.hud;

import io.github.nimsolated.armsofanotherworld.stats.StatSheet;
import javax.annotation.Nullable;

/** What this client was last told about its own player's stats. Only touched on the client's main thread. */
public final class StatSheetStore {

    @Nullable
    private static StatSheet sheet;

    private StatSheetStore() {
    }

    public static void set(StatSheet newSheet) {
        sheet = newSheet;
    }

    @Nullable
    public static StatSheet get() {
        return sheet;
    }

    public static void clear() {
        sheet = null;
    }
}
