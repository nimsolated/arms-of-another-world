package io.github.nimsolated.armsofanotherworld.crimsonreaper;

/** A running Crimson Pact, which ends at the tick it expires on, and how long it lasts in all (the Stabilized Pact pick makes it longer). */
public record PactBuff(long expiresAt, long totalTicks) {

    public static PactBuff startedAt(long now, long durationTicks) {
        return new PactBuff(now + durationTicks, durationTicks);
    }

    public boolean expired(long now) {
        return now >= expiresAt;
    }
}
