package io.github.nimsolated.armsofanotherworld.hud;

import io.github.nimsolated.armsofanotherworld.framework.hud.StackDisplay.Entry;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.function.IntPredicate;

/**
 * The latest word the server sent about this player's Deep Wounds stacks on each target. It is only touched on the
 * client's main thread, and it holds no client classes so the server can load it too.
 */
public final class DeepWoundsHudStore {

    private static final Map<Integer, Entry> ENTRIES = new HashMap<>();

    private DeepWoundsHudStore() {
    }

    /** {@code now} is the client's world tick, which orders the entries by how recently each target was hit. */
    public static void record(int targetId, int stacks, int max, long expiresAt, long now) {
        ENTRIES.put(targetId, new Entry(stacks, max, expiresAt, now));
    }

    public static Map<Integer, Entry> entries() {
        return Collections.unmodifiableMap(ENTRIES);
    }

    /** Forgets every target that {@code stillThere} does not accept, such as one that died or left the world. */
    public static void prune(IntPredicate stillThere) {
        ENTRIES.keySet().removeIf(id -> !stillThere.test(id));
    }

    /** For when the player leaves the world, so the next one does not start with old targets. */
    public static void clear() {
        ENTRIES.clear();
    }
}
