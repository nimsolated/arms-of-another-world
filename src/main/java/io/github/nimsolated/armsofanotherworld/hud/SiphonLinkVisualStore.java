package io.github.nimsolated.armsofanotherworld.hud;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.function.IntPredicate;

/**
 * The Blood Siphon links the server last said are running near this player, one for each Reaper, for drawing the stream of blood. It is
 * only touched on the client's main thread, and it holds no client classes so the server can load it too.
 */
public final class SiphonLinkVisualStore {

    /** @param targetId who the link drains, @param endsAt the world tick it ends at */
    public record Link(int targetId, long endsAt) {
    }

    private static final Map<Integer, Link> LINKS = new HashMap<>();

    private SiphonLinkVisualStore() {
    }

    /** An {@code endsAt} of 0 or less means the link is over. */
    public static void record(int casterId, int targetId, long endsAt) {
        if (endsAt <= 0) {
            LINKS.remove(casterId);
        } else {
            LINKS.put(casterId, new Link(targetId, endsAt));
        }
    }

    public static Map<Integer, Link> links() {
        return Collections.unmodifiableMap(LINKS);
    }

    /** Forgets the links that have run out, and those of every Reaper that {@code stillThere} does not accept. */
    public static void prune(long now, IntPredicate stillThere) {
        LINKS.entrySet().removeIf(entry -> now > entry.getValue().endsAt() || !stillThere.test(entry.getKey()));
    }

    /** For when the player leaves the world, so the next one does not start with old links. */
    public static void clear() {
        LINKS.clear();
    }
}
