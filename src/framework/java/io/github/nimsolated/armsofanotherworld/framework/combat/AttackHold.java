package io.github.nimsolated.armsofanotherworld.framework.combat;

/**
 * Tells a tap of the attack button from a charged hold, from the moments of the press and the release. The caller measures
 * the time itself, so a client can only report the edges and never how long it held. Knows nothing of the game.
 */
public final class AttackHold {

    public enum Result {
        /** Short enough to be one swing of the combo. */
        TAP,
        /** Held for the whole charge, and the cooldown of the last charged attack is over. */
        CHARGED,
        /** Held for a time in between, released with no press, or charged too soon after the last one. */
        NONE
    }

    /** All in ticks. A tap must be shorter than a charge, or a hold could be both. */
    public record Timings(long tapTicks, long chargeTicks, long chargedCooldownTicks) {
        public Timings {
            if (tapTicks < 0 || chargeTicks < 0 || chargedCooldownTicks < 0) {
                throw new IllegalArgumentException("timings cannot be negative: " + tapTicks + ", " + chargeTicks + ", "
                        + chargedCooldownTicks);
            }
            if (tapTicks >= chargeTicks) {
                throw new IllegalArgumentException("a tap must be shorter than a charge: " + tapTicks + " >= " + chargeTicks);
            }
        }
    }

    private boolean holding;
    private long pressedAt;
    private boolean chargeShown;
    private boolean hasCharged;
    private long lastChargedAt;

    /** A press while already holding restarts the hold, so a lost release cannot make a hold longer than it was. */
    public void press(long now) {
        holding = true;
        pressedAt = now;
        chargeShown = false;
    }

    /** For a hold that must not count, such as one interrupted by a screen or a swap of item. */
    public void cancel() {
        holding = false;
        chargeShown = false;
    }

    /**
     * True once for each hold, as soon as it has lasted longer than a tap: from then on it can no longer be a tap, so whatever
     * shows a charge starting can begin. A tap, which is over before that, never gets it, and a new press starts the count again.
     */
    public boolean startedCharging(long now, Timings timings) {
        if (!holding || chargeShown || Math.max(0, now - pressedAt) <= timings.tapTicks()) {
            return false;
        }
        chargeShown = true;
        return true;
    }

    /** Forgets the last charged attack, so the next charge is not held back by its cooldown. */
    public void clearChargedCooldown() {
        hasCharged = false;
    }

    public Result release(long now, Timings timings) {
        if (!holding) {
            return Result.NONE;
        }
        holding = false;
        chargeShown = false;
        // A clock that runs backwards gives a negative time, which counts as no time at all.
        long held = Math.max(0, now - pressedAt);
        if (held <= timings.tapTicks()) {
            return Result.TAP;
        }
        if (held < timings.chargeTicks()) {
            return Result.NONE;
        }
        if (hasCharged && Math.max(0, now - lastChargedAt) < timings.chargedCooldownTicks()) {
            return Result.NONE;
        }
        hasCharged = true;
        lastChargedAt = now;
        return Result.CHARGED;
    }
}
