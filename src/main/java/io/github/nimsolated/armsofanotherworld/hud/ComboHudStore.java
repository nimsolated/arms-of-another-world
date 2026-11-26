package io.github.nimsolated.armsofanotherworld.hud;

/**
 * The latest word the server sent about this player's combo. It is only touched on the client's main thread, and it holds
 * no client classes so the server can load it too.
 */
public final class ComboHudStore {

    private static int hitNumber;
    private static long endsAt;

    private ComboHudStore() {
    }

    public static void set(int newHitNumber, long newEndsAt) {
        hitNumber = newHitNumber;
        endsAt = newEndsAt;
    }

    public static int hitNumber() {
        return hitNumber;
    }

    public static long endsAt() {
        return endsAt;
    }

    /** For when the player leaves the world, so the next one does not start with an old combo. */
    public static void clear() {
        hitNumber = 0;
        endsAt = 0;
    }
}
