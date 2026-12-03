package io.github.nimsolated.armsofanotherworld.crimsonreaper;

/** The numbers of the attack button's picks (mastery level 8). */
public final class AttackPickMath {

    /** The Infused Blade pick (option A): each hit also deals this share of its Weapon Damage as Otherworldly Damage. */
    public static final double BONUS_SHARE = 0.5;
    /**
     * The Agile Reaper pick (option B): this much Attack Speed, which halves the time between the combo's attacks and plays the swings
     * twice as fast, and a dash this much longer.
     */
    public static final double AGILE_ATTACK_SPEED_PERCENT = 100.0;
    public static final double DASH_DISTANCE_FACTOR = 2.0;

    private AttackPickMath() {
    }

    /** The bonus Otherworldly Damage of a hit that dealt this much Weapon Damage, before resistance. */
    public static double bonusDamage(double weaponDamage) {
        return weaponDamage * BONUS_SHARE;
    }

    public static double dashBlocks(double usualBlocks, boolean agile) {
        return agile ? usualBlocks * DASH_DISTANCE_FACTOR : usualBlocks;
    }
}
