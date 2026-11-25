package io.github.nimsolated.armsofanotherworld.framework.switching;

import java.util.Objects;

/**
 * Which class a player is using, as the game design document's class switching table describes it. It knows nothing of
 * the game: the caller says every tick which class the main hand holds (or {@code null}) and what time it is, and the
 * phase says whether that class can be used.
 *
 * <ul>
 *   <li>Holding a class starts <b>attunement</b>, and abilities stay locked until it ends.</li>
 *   <li>Entering or leaving a class starts the <b>swap lock</b>. A class weapon selected while the lock runs is
 *       <b>inert</b> until the lock ends, and then it begins attunement.</li>
 *   <li>Leaving an inert weapon never counts as leaving a class, so it changes nothing about the lock.</li>
 * </ul>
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
        ACTIVE,
        /** A class weapon is held but the swap lock has not ended. */
        INERT
    }

    /** Both are in ticks, and 0 turns that delay off. */
    public record Timings(long attunementTicks, long swapLockTicks) {
        public Timings {
            if (attunementTicks < 0 || swapLockTicks < 0) {
                throw new IllegalArgumentException("timings cannot be negative: " + attunementTicks + ", " + swapLockTicks);
            }
        }
    }

    private K held;
    private Phase phase = Phase.NEUTRAL;
    private long attunementEndsAt;
    private long lockEndsAt;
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
            select(heldClass, time, timings);
        }
        if (phase == Phase.INERT && time >= lockEndsAt) {
            startAttunement(time, timings);
        }
        if (phase == Phase.ATTUNING && time >= attunementEndsAt) {
            phase = Phase.ACTIVE;
        }
        return phase;
    }

    private void select(K newHeld, long now, Timings timings) {
        boolean leavesAClass = phase == Phase.ATTUNING || phase == Phase.ACTIVE;
        held = newHeld;
        if (leavesAClass) {
            lockEndsAt = now + timings.swapLockTicks();
        }
        if (newHeld == null) {
            phase = Phase.NEUTRAL;
        } else if (now < lockEndsAt) {
            phase = Phase.INERT;
        } else {
            startAttunement(now, timings);
        }
    }

    private void startAttunement(long now, Timings timings) {
        phase = Phase.ATTUNING;
        attunementEndsAt = now + timings.attunementTicks();
        lockEndsAt = now + timings.swapLockTicks();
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

    /** Ticks until attunement ends (while attuning) or until the lock ends (while inert); 0 in any other phase. */
    public long ticksRemaining(long now) {
        long time = Math.max(now, lastNow);
        return switch (phase) {
            case ATTUNING -> Math.max(0, attunementEndsAt - time);
            case INERT -> Math.max(0, lockEndsAt - time);
            case NEUTRAL, ACTIVE -> 0;
        };
    }

    /** A death or a logout clears the class and both timers. */
    public void reset() {
        held = null;
        phase = Phase.NEUTRAL;
        attunementEndsAt = 0;
        lockEndsAt = 0;
        lastNow = Long.MIN_VALUE;
    }
}
