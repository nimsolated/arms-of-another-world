package io.github.nimsolated.armsofanotherworld.hud;

import javax.annotation.Nullable;

/**
 * What this client was last told about its own player's HUD state. There is one local player, so there is one value. It
 * is only touched on the client's main thread, and it holds no client classes so the server can load it too.
 */
public final class HudStore {

    @Nullable
    private static HudState state;

    private HudStore() {
    }

    public static void set(HudState newState) {
        state = newState;
    }

    @Nullable
    public static HudState get() {
        return state;
    }

    /** For when the player leaves the world, so the next one does not start with the old cooldowns. */
    public static void clear() {
        state = null;
    }
}
