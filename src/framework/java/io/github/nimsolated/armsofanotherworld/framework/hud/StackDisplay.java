package io.github.nimsolated.armsofanotherworld.framework.hud;

import java.util.Map;
import java.util.Optional;

/**
 * Which target's stacks a HUD shows. The server only says when a hit adds or refreshes stacks, with the tick they expire
 * at, so the client keeps the latest of those per target and decides for itself what is still running. Knows nothing of
 * the game's entities: targets are ids.
 */
public final class StackDisplay {

    /** What was last said about one target: its stacks and their most, when they run out, and when it was said. */
    public record Entry(int stacks, int max, long expiresAt, long updatedAt) {

        /** Still there on the tick it expires on (as the server keeps it) and over after, and a target with no stacks has nothing to show. */
        boolean live(long now) {
            return stacks > 0 && expiresAt >= now;
        }
    }

    private StackDisplay() {
    }

    /**
     * The target under the crosshair when it has stacks that are still running, otherwise the one that was updated most
     * recently (and, between two updated together, the one with more stacks), otherwise nothing.
     *
     * @param crosshairTarget the id of what the player is aiming at, or null for nothing
     */
    public static Optional<Entry> choose(Map<Integer, Entry> entries, Integer crosshairTarget, long now) {
        if (crosshairTarget != null) {
            Entry aimedAt = entries.get(crosshairTarget);
            if (aimedAt != null && aimedAt.live(now)) {
                return Optional.of(aimedAt);
            }
        }
        Entry best = null;
        for (Entry entry : entries.values()) {
            if (!entry.live(now)) {
                continue;
            }
            if (best == null || entry.updatedAt() > best.updatedAt()
                    || (entry.updatedAt() == best.updatedAt() && entry.stacks() > best.stacks())) {
                best = entry;
            }
        }
        return Optional.ofNullable(best);
    }
}
