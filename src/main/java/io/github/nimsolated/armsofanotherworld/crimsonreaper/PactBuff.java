package io.github.nimsolated.armsofanotherworld.crimsonreaper;

/** A running Crimson Pact, which ends at the tick it expires on. */
public record PactBuff(long expiresAt) {

    public static PactBuff startedAt(long now, long durationTicks) {
        return new PactBuff(now + durationTicks);
    }

    public boolean expired(long now) {
        return now >= expiresAt;
    }
}
