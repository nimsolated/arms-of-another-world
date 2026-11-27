package io.github.nimsolated.armsofanotherworld.crimsonreaper;

/**
 * The heartbeat of the scythe's glowing parts: how fast it beats for a number of Deep Wounds stacks, and how bright the glow is
 * at each moment of a beat. It holds no game classes, so it can be tested without the game.
 */
public final class ScythePulse {

    /** Beats per minute with no stacks. */
    public static final double RESTING_BPM = 64;
    /** Beats per minute with every stack on. */
    public static final double FULL_BPM = 128;
    /** The stack count the beat speed is made for, used when the target's own cap is not known. */
    public static final int DEFAULT_MAX_STACKS = 6;

    /** The glow between beats, as a share of its full brightness. */
    static final double DIM = 0.2;
    // A beat is two throbs, a strong one and a weaker one after it. Their centers and widths are shares of one beat.
    private static final double STRONG_CENTER = 0.08;
    private static final double STRONG_WIDTH = 0.07;
    private static final double STRONG_HEIGHT = 1.0 - DIM;
    private static final double WEAK_CENTER = 0.36;
    private static final double WEAK_WIDTH = 0.08;
    private static final double WEAK_HEIGHT = 0.5;

    /** Where in the beat the pulse is, from 0 (inclusive) to 1 (exclusive). It carries on from where it was when the speed changes. */
    private double phase;

    /** The beat speed for this many stacks of at most {@code maxStacks}: {@value #RESTING_BPM} with none up to {@value #FULL_BPM} with all of them. */
    public static double beatsPerMinute(int stacks, int maxStacks) {
        if (maxStacks <= 0) {
            return RESTING_BPM;
        }
        double share = Math.min(1.0, Math.max(0.0, (double) stacks / maxStacks));
        return RESTING_BPM + (FULL_BPM - RESTING_BPM) * share;
    }

    /** The glow's brightness at this point of a beat (any number; only the part after the whole beats counts), from {@link #DIM} to 1. */
    public static double brightness(double beatPhase) {
        double position = beatPhase - Math.floor(beatPhase);
        return Math.min(1.0, DIM + STRONG_HEIGHT * throb(position, STRONG_CENTER, STRONG_WIDTH) + WEAK_HEIGHT * throb(position, WEAK_CENTER, WEAK_WIDTH));
    }

    /** A bell shape around {@code center}, measured the short way around the beat so the end of one beat runs into the start of the next. */
    private static double throb(double position, double center, double width) {
        double away = Math.abs(position - center);
        away = Math.min(away, 1.0 - away);
        return Math.exp(-(away / width) * (away / width));
    }

    /** Moves on by {@code seconds} at {@code bpm}. A long gap (a frozen game, a lag spike) counts as at most a quarter of a second. */
    public void advance(double seconds, double bpm) {
        double clamped = Math.min(Math.max(seconds, 0.0), 0.25);
        double next = phase + clamped * bpm / 60.0;
        phase = next - Math.floor(next);
    }

    public double phase() {
        return phase;
    }

    public double brightness() {
        return brightness(phase);
    }

    /** Puts the pulse at this point of a beat, for a picture that must not depend on timing. */
    public void setPhase(double beatPhase) {
        phase = beatPhase - Math.floor(beatPhase);
    }
}
