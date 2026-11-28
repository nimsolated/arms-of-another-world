package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import io.github.nimsolated.armsofanotherworld.framework.combat.ComboTracker;

/** The numbers of the attack button's picks (mastery level 8). */
public final class AttackPickMath {

    /** The Infused Blade pick (option A): each hit also deals this share of its Weapon Damage as Otherworldly Damage. */
    public static final double BONUS_SHARE = 0.5;
    /** The Agile Reaper pick (option B): the time between the combo's attacks is this share of the usual, the swings play this much faster, and the dash is this much longer. */
    public static final double QUICK_INTERVAL_SHARE = 0.5;
    public static final double DASH_DISTANCE_FACTOR = 2.0;

    private AttackPickMath() {
    }

    /** The bonus Otherworldly Damage of a hit that dealt this much Weapon Damage, before resistance. */
    public static double bonusDamage(double weaponDamage) {
        return weaponDamage * BONUS_SHARE;
    }

    /** The combo's timings: with the Agile Reaper pick the interval is halved (never below nothing) and the window after it stays. */
    public static ComboTracker.Timings comboTimings(ComboTracker.Timings usual, boolean agile) {
        if (!agile) {
            return usual;
        }
        return new ComboTracker.Timings(Math.round(usual.intervalTicks() * QUICK_INTERVAL_SHARE), usual.windowTicks());
    }

    /** How fast the combo's swings play, in percent: twice as fast with the Agile Reaper pick, so they fit the halved interval. */
    public static int swingSpeedPercent(boolean agile) {
        return agile ? (int) Math.round(100 / QUICK_INTERVAL_SHARE) : 100;
    }

    public static double dashBlocks(double usualBlocks, boolean agile) {
        return agile ? usualBlocks * DASH_DISTANCE_FACTOR : usualBlocks;
    }
}
