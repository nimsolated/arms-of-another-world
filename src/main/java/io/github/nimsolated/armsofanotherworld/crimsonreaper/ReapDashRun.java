package io.github.nimsolated.armsofanotherworld.crimsonreaper;

/**
 * A charged attack's dash as the player's own client runs it: it counts its own steps, one for each time it is asked, and gives exactly
 * the dash's number of pushes and then the stop. The server's clock plays no part, so a stutter that delays or bunches the client's ticks, or
 * messages that arrive early or late, cannot cut the dash short: it always adds up to the whole distance. Holds no game classes.
 */
public final class ReapDashRun {

    private final ReapDash dash;
    private long next;
    private boolean stopGiven;

    /** @param ticks how many steps it takes, at least 1, @param blocks how far in all, @param yawDegrees the way to go, as in {@link ReapDash} */
    public ReapDashRun(int ticks, double blocks, double yawDegrees) {
        this.dash = new ReapDash(0, ticks, blocks, yawDegrees);
    }

    /** The next step: a push for each of the dash's ticks, and then, for this and every later call, the stop with {@code sweep} set. */
    public ReapDash.Step next() {
        ReapDash.Step step = dash.step(next);
        if (step.sweep()) {
            stopGiven = true;
        } else {
            next++;
        }
        return step;
    }

    /** Whether the pushes are all given. */
    public boolean isOver() {
        return next >= dash.ticks();
    }

    /** Whether the stop has been given, which is the tick after the last push: the player's own control may come back from the tick after. */
    public boolean isStopGiven() {
        return stopGiven;
    }
}
