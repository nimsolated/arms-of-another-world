package io.github.nimsolated.armsofanotherworld.hud;

import io.github.nimsolated.armsofanotherworld.framework.hud.DamageNumberMotion;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;

/**
 * The floating damage numbers this client is showing. It is only touched on the client's main thread, and it holds no
 * client classes so the server can load it too.
 */
public final class DamageNumberStore {

    /** Most numbers shown at once, so a hit on a crowd cannot fill the screen. The oldest go first. */
    public static final int MAX_NUMBERS = 48;

    /**
     * @param spawnedAt the client's world tick when it arrived
     * @param offsetX a small sideways offset in blocks, so numbers from repeated hits do not sit on top of each other
     * @param critical a critical hit's number, drawn bigger
     */
    public record Number(double x, double y, double z, String text, int rgb, long spawnedAt, double offsetX, double offsetZ, boolean critical) {
    }

    private static final Deque<Number> NUMBERS = new ArrayDeque<>();

    private DamageNumberStore() {
    }

    public static void add(Number number) {
        if (NUMBERS.size() >= MAX_NUMBERS) {
            NUMBERS.removeFirst();
        }
        NUMBERS.addLast(number);
    }

    public static Iterable<Number> numbers() {
        return Collections.unmodifiableCollection(NUMBERS);
    }

    public static int size() {
        return NUMBERS.size();
    }

    /** Forgets the numbers whose life is over. */
    public static void prune(long now) {
        NUMBERS.removeIf(number -> DamageNumberMotion.expired(now - number.spawnedAt()));
    }

    /** For when the player leaves the world, so the next one does not start with old numbers. */
    public static void clear() {
        NUMBERS.clear();
    }
}
