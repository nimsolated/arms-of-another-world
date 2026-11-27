package io.github.nimsolated.armsofanotherworld.hud;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.function.IntPredicate;

/**
 * The Crimson Pacts the server last said are running near this player, one for each Reaper, for drawing the aura and the scythe's teal
 * glow. It is only touched on the client's main thread, and it holds no client classes so the server can load it too.
 */
public final class PactAuraVisualStore {

    private static final Map<Integer, Long> ENDS_AT = new HashMap<>();

    private PactAuraVisualStore() {
    }

    /** An {@code endsAt} of 0 or less means the Pact is over. */
    public static void record(int reaperId, long endsAt) {
        if (endsAt <= 0) {
            ENDS_AT.remove(reaperId);
        } else {
            ENDS_AT.put(reaperId, endsAt);
        }
    }

    public static Map<Integer, Long> auras() {
        return Collections.unmodifiableMap(ENDS_AT);
    }

    public static boolean isActive(int reaperId) {
        return ENDS_AT.containsKey(reaperId);
    }

    /** Forgets the Pacts that have run out, and those of every Reaper that {@code stillThere} does not accept. */
    public static void prune(long now, IntPredicate stillThere) {
        ENDS_AT.entrySet().removeIf(entry -> now > entry.getValue() || !stillThere.test(entry.getKey()));
    }

    /** For when the player leaves the world, so the next one does not start with old Pacts. */
    public static void clear() {
        ENDS_AT.clear();
    }
}
