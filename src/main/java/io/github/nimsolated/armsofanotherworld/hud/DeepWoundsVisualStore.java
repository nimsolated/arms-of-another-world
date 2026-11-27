package io.github.nimsolated.armsofanotherworld.hud;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.function.IntPredicate;

/**
 * What the server last said about how many Deep Wounds stacks each nearby entity carries in all, for drawing the blood drops and the
 * dripping on it. It is only touched on the client's main thread, and it holds no client classes so the server can load it too.
 */
public final class DeepWoundsVisualStore {

    /** @param stacks how many to show, @param expiresAt the world tick the last of them runs out at */
    public record Entry(int stacks, long expiresAt) {
    }

    private static final Map<Integer, Entry> ENTRIES = new HashMap<>();

    private DeepWoundsVisualStore() {
    }

    /** Zero or fewer stacks means the entity has stopped bleeding. */
    public static void record(int targetId, int stacks, long expiresAt) {
        if (stacks <= 0) {
            ENTRIES.remove(targetId);
        } else {
            ENTRIES.put(targetId, new Entry(stacks, expiresAt));
        }
    }

    /** How many stacks to show on this entity at this tick: none when it has none or they ran out. A stack is still there on its last tick. */
    public static int stacks(int targetId, long now) {
        Entry entry = ENTRIES.get(targetId);
        return entry == null || now > entry.expiresAt() ? 0 : entry.stacks();
    }

    public static Map<Integer, Entry> entries() {
        return Collections.unmodifiableMap(ENTRIES);
    }

    /** Forgets what has run out, and every entity that {@code stillThere} does not accept, such as one that died or left the world. */
    public static void prune(long now, IntPredicate stillThere) {
        ENTRIES.entrySet().removeIf(entry -> now > entry.getValue().expiresAt() || !stillThere.test(entry.getKey()));
    }

    /** For when the player leaves the world, so the next one does not start with old targets. */
    public static void clear() {
        ENTRIES.clear();
    }
}
