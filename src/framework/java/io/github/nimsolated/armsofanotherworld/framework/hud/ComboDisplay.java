package io.github.nimsolated.armsofanotherworld.framework.hud;

/** How many pips of a combo counter are lit. The server says how far into the string the player is and when it runs out. */
public final class ComboDisplay {

    private ComboDisplay() {
    }

    /**
     * @param hitNumber the hit just done, from 1, or 0 for no combo or one that was reset
     * @param hitsInString how many hits the string has in all, and so how many pips there are
     * @param endsAt the last tick that still continues the string
     * @return the number of lit pips: the hit number while the string is running, and 0 once it is over
     */
    public static int litPips(int hitNumber, int hitsInString, long endsAt, long now) {
        if (hitsInString < 1) {
            throw new IllegalArgumentException("a string has at least one hit: " + hitsInString);
        }
        if (hitNumber <= 0 || now > endsAt) {
            return 0;
        }
        return Math.min(hitNumber, hitsInString);
    }
}
