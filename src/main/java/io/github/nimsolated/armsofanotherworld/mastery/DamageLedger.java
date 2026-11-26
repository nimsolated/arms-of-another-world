package io.github.nimsolated.armsofanotherworld.mastery;

/**
 * How much damage a mob has taken and how much of it had no one behind it (a fall, lava, cramming). A mob that died
 * mostly of the environment is a trap farm, and gives a tenth of the usual experience.
 *
 * @param total every point of damage the mob took
 * @param environmental the part of it that had no causing entity
 */
public record DamageLedger(double total, double environmental) {

    public static final DamageLedger EMPTY = new DamageLedger(0, 0);

    public DamageLedger {
        if (!Double.isFinite(total) || total < 0 || !Double.isFinite(environmental) || environmental < 0) {
            throw new IllegalArgumentException("damage must be finite and not negative: " + total + ", " + environmental);
        }
        if (environmental > total) {
            throw new IllegalArgumentException("environmental damage cannot exceed the total: " + environmental + " > " + total);
        }
    }

    /** For stored data, which can be edited or damaged: a bad number becomes 0 instead of failing the load. */
    public static DamageLedger repaired(double total, double environmental) {
        double cleanTotal = Double.isFinite(total) && total > 0 ? total : 0;
        double cleanEnvironmental = Double.isFinite(environmental) && environmental > 0 ? Math.min(environmental, cleanTotal) : 0;
        return new DamageLedger(cleanTotal, cleanEnvironmental);
    }

    public DamageLedger add(double amount, boolean environmentalDamage) {
        if (!Double.isFinite(amount) || amount < 0) {
            throw new IllegalArgumentException("amount must be finite and not negative: " + amount);
        }
        return new DamageLedger(total + amount, environmental + (environmentalDamage ? amount : 0));
    }

    /** More than half. Exactly half is not enough, so a mob a player dealt half the damage to is not a farm. */
    public boolean mostlyEnvironmental() {
        return environmental * 2 > total;
    }
}
