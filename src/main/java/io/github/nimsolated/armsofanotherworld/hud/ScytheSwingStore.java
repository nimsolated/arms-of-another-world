package io.github.nimsolated.armsofanotherworld.hud;

import io.github.nimsolated.armsofanotherworld.crimsonreaper.ScytheAnimations;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ScytheSwing;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.function.IntPredicate;

/**
 * The swings the client knows about, one per player, with the game time they started at. It is only touched on the client's
 * main thread, and it holds no client classes so the server can load it too.
 */
public final class ScytheSwingStore {

    private static final double TICKS_PER_SECOND = 20;

    private record Swing(String animation, long startedAt) {
    }

    private static final Map<Integer, Swing> SWINGS = new HashMap<>();

    private ScytheSwingStore() {
    }

    public static void start(int entityId, String animation, long gameTime) {
        SWINGS.put(entityId, new Swing(animation, gameTime));
    }

    /** Ends a swing that holds its last pose, which is the charge. A swing that plays through is left to finish. */
    public static void stop(int entityId) {
        Swing swing = SWINGS.get(entityId);
        if (swing != null && ScytheAnimations.holdsLastPose(swing.animation())) {
            SWINGS.remove(entityId);
        }
    }

    /** The animation this player is playing, or {@code null} when there is none. */
    public static String animation(int entityId) {
        Swing swing = SWINGS.get(entityId);
        return swing == null ? null : swing.animation();
    }

    /** The swing numbers of this player at this time (game ticks, with the part of the tick), the ready stance when there is no swing. */
    public static ScytheSwing.Params params(int entityId, double gameTicks) {
        Swing swing = SWINGS.get(entityId);
        return swing == null ? ScytheSwing.REST : ScytheSwing.at(swing.animation(), (gameTicks - swing.startedAt()) / TICKS_PER_SECOND);
    }

    /** Forgets the swings that are over, and those of a player who is gone or no longer holds the scythe. */
    public static void prune(long gameTime, IntPredicate stillHoldingTheScythe) {
        for (Iterator<Map.Entry<Integer, Swing>> iterator = SWINGS.entrySet().iterator(); iterator.hasNext();) {
            Map.Entry<Integer, Swing> entry = iterator.next();
            Swing swing = entry.getValue();
            if (ScytheSwing.finished(swing.animation(), (gameTime - swing.startedAt()) / TICKS_PER_SECOND) || !stillHoldingTheScythe.test(entry.getKey())) {
                iterator.remove();
            }
        }
    }

    public static int size() {
        return SWINGS.size();
    }

    /** For when the player leaves the world. */
    public static void clear() {
        SWINGS.clear();
    }
}
