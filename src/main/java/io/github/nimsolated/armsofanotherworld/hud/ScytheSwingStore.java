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

    private record Swing(String animation, long startedAt, int speedPercent) {

        /** How old the swing is in the seconds of its own animation: one that plays at 200% is twice as old as the clock says. */
        double ageSeconds(double gameTicks) {
            return (gameTicks - startedAt) / TICKS_PER_SECOND * speedPercent / 100.0;
        }
    }

    private static final Map<Integer, Swing> SWINGS = new HashMap<>();

    private ScytheSwingStore() {
    }

    public static void start(int entityId, String animation, long gameTime) {
        start(entityId, animation, gameTime, 100);
    }

    /** {@code speedPercent} is how fast it plays; a speed that is not above nothing is taken as the usual. */
    public static void start(int entityId, String animation, long gameTime, int speedPercent) {
        SWINGS.put(entityId, new Swing(animation, gameTime, speedPercent > 0 ? speedPercent : 100));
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
        return swing == null ? ScytheSwing.REST : ScytheSwing.at(swing.animation(), swing.ageSeconds(gameTicks));
    }

    /** Forgets the swings that are over, and those of a player who is gone or no longer holds the scythe. */
    public static void prune(long gameTime, IntPredicate stillHoldingTheScythe) {
        for (Iterator<Map.Entry<Integer, Swing>> iterator = SWINGS.entrySet().iterator(); iterator.hasNext();) {
            Map.Entry<Integer, Swing> entry = iterator.next();
            Swing swing = entry.getValue();
            if (ScytheSwing.finished(swing.animation(), swing.ageSeconds(gameTime)) || !stillHoldingTheScythe.test(entry.getKey())) {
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
