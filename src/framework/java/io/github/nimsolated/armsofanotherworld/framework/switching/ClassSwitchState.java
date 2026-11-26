package io.github.nimsolated.armsofanotherworld.framework.switching;

import java.util.Objects;

/**
 * Which class a player is using, as the game design document's class switching table describes it. It knows nothing of
 * the game: the caller says every tick which class the main hand holds (or {@code null}) and what time it is, and the
 * phase says whether that class can be used.
 *
 * <p>Selecting a class weapon always starts <b>attunement</b>, whatever was held before, and abilities stay locked until
 * it ends. Selecting anything else is neutral.
 *
 * @param <K> the key a class is known by
 */
public final class ClassSwitchState<K> {

    public enum Phase {
        /** No class weapon is held. */
        NEUTRAL,
        /** A class weapon is held and is being attuned to. */
        ATTUNING,
        /** The held class can be used. */
        ACTIVE
    }

    /** In ticks, and 0 turns the delay off. */
    public record Timings(long attunementTicks) {
        public Timings {
            if (attunementTicks < 0) {
                throw new IllegalArgumentException("attunement cannot be negative: " + attunementTicks);
            }
        }
    }

    private K held;
    private Phase phase = Phase.NEUTRAL;
    private long attunementEndsAt;
    private long lastNow = Long.MIN_VALUE;

    /**
     * Advances the state to {@code now}.
     *
     * @param heldClass the class of the weapon in the main hand, or {@code null}
     * @return the phase after the update
     */
    public Phase update(K heldClass, long now, Timings timings) {
        // A clock that runs backwards would reopen timers that already ended, so it is treated as standing still.
        long time = Math.max(now, lastNow);
        lastNow = time;

        if (!Objects.equals(heldClass, held)) {
            held = heldClass;
            if (heldClass == null) {
                phase = Phase.NEUTRAL;
            } else {
                phase = Phase.ATTUNING;
                attunementEndsAt = time + timings.attunementTicks();
            }
        }
        if (phase == Phase.ATTUNING && time >= attunementEndsAt) {
            phase = Phase.ACTIVE;
        }
        return phase;
    }

    public Phase phase() {
        return phase;
    }

    /** The class weapon in the main hand, whether or not it can be used yet. */
    public K heldClass() {
        return held;
    }

    /** The class whose abilities can be used right now, or {@code null}. */
    public K activeClass() {
        return phase == Phase.ACTIVE ? held : null;
    }

    /** Ticks until attunement ends while attuning; 0 in any other phase. */
    public long ticksRemaining(long now) {
        long time = Math.max(now, lastNow);
        return phase == Phase.ATTUNING ? Math.max(0, attunementEndsAt - time) : 0;
    }

    /** A death or a logout clears the class and the timer. */
    public void reset() {
        held = null;
        phase = Phase.NEUTRAL;
        attunementEndsAt = 0;
        lastNow = Long.MIN_VALUE;
    }
}
