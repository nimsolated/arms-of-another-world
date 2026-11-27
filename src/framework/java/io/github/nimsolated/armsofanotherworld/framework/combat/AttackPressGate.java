package io.github.nimsolated.armsofanotherworld.framework.combat;

/**
 * Lets one press of the attack button be reported once, however many clicks the game makes of it. The game clicks again on every
 * tick of a held button while the crosshair is on a block, and a press that is reported again would restart the hold the server is
 * measuring, so the charge would never be reached. The gate opens again when the button is let go or the hold is cancelled.
 *
 * <p>Two real clicks inside the same tick (before the gate has seen the release) count as one press, which only an auto-clicker can do.
 */
public final class AttackPressGate {

    private boolean pressReported;

    /** Whether a click is the start of a new press, which is to be reported. Clicks that carry on a press already reported are not. */
    public boolean shouldReport() {
        if (pressReported) {
            return false;
        }
        pressReported = true;
        return true;
    }

    /** Whether a press has been reported that has not been released or cancelled yet. */
    public boolean isHeld() {
        return pressReported;
    }

    /** The button was let go, or the hold was cancelled: the next click is a new press. */
    public void reset() {
        pressReported = false;
    }
}
