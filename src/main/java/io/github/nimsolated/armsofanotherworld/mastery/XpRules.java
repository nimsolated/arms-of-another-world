package io.github.nimsolated.armsofanotherworld.mastery;

/**
 * The experience each source gives, from the mastery section of the game design document. The values are proposed and
 * meant to be tuned. Nothing calls these yet: the events that do arrive with the class weapon, where "the class is
 * active" can be known.
 */
public final class XpRules {

    /** Bosses worth the most (Ender Dragon, Wither) and those worth half of that (Warden, Elder Guardian). */
    public enum BossTier {
        TOP(500),
        MID(250);

        private final double xp;

        BossTier(double xp) {
            this.xp = xp;
        }
    }

    private static final double DAMAGE_PER_XP = 4;
    private static final double MAX_HEALTH_PER_XP = 2;
    private static final double XP_PER_ABILITY_TARGET = 2;
    private static final int ABILITY_TARGET_CAP = 5;
    private static final double HEALING_PER_XP = 4;
    private static final double PLAYER_KILL_XP = 25;
    private static final double PLAYER_ASSIST_XP = 10;
    private static final double REPEAT_FACTOR = 0.5;
    private static final double FARMED_MULTIPLIER = 0.1;

    private XpRules() {
    }

    /** Damage dealt to mobs while the class is active. */
    public static double damageXp(double damageDealt) {
        MasteryXp.requireXp(damageDealt, "damageDealt");
        return damageDealt / DAMAGE_PER_XP;
    }

    public static double killXp(double victimMaxHealth) {
        MasteryXp.requireXp(victimMaxHealth, "victimMaxHealth");
        return victimMaxHealth / MAX_HEALTH_PER_XP;
    }

    /** Per target hit, counting at most five targets per cast so a crowd cannot inflate it. */
    public static double abilityHitXp(int targetsHit) {
        if (targetsHit < 0) {
            throw new IllegalArgumentException("targetsHit cannot be negative: " + targetsHit);
        }
        return XP_PER_ABILITY_TARGET * Math.min(targetsHit, ABILITY_TARGET_CAP);
    }

    /** Only health that was actually missing counts, so the caller passes what was really restored. */
    public static double healingXp(double healthRestored) {
        MasteryXp.requireXp(healthRestored, "healthRestored");
        return healthRestored / HEALING_PER_XP;
    }

    public static double bossKillXp(BossTier tier) {
        return tier.xp;
    }

    /** Halves for every earlier kill or assist on the same player within the repeat window, which stops farming a friend. */
    public static double playerKillXp(boolean assist, int recentRepeats) {
        if (recentRepeats < 0) {
            throw new IllegalArgumentException("recentRepeats cannot be negative: " + recentRepeats);
        }
        return (assist ? PLAYER_ASSIST_XP : PLAYER_KILL_XP) * Math.pow(REPEAT_FACTOR, recentRepeats);
    }

    /** Mobs from spawners, or hurt mostly by the environment, give a tenth. */
    public static double antiFarmMultiplier(boolean farmed) {
        return farmed ? FARMED_MULTIPLIER : 1.0;
    }

    /** The server's XP gain setting applied to an award. */
    public static double scale(double xp, double multiplier) {
        MasteryXp.requireXp(xp, "xp");
        MasteryXp.requireXp(multiplier, "multiplier");
        return xp * multiplier;
    }
}
