package io.github.nimsolated.armsofanotherworld.stats;

import net.minecraft.core.Holder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;

/**
 * A hit that carries what the plain damage source cannot: whether it was a critical hit, and an extra share of it the
 * attacker heals on top of their Life Steal or Otherworldly Vamp. Make a new one for every hit, because
 * {@link LifeStealHandler} writes what the hit healed into it.
 */
public final class HitSource extends DamageSource {

    private final boolean critical;
    private final double bonusHealPercent;
    private double healed;

    public HitSource(Holder<DamageType> type, Entity cause, boolean critical, double bonusHealPercent) {
        super(type, cause);
        this.critical = critical;
        this.bonusHealPercent = bonusHealPercent;
    }

    public boolean critical() {
        return critical;
    }

    /** The share of the dealt damage, in percent, healed on top of the attacker's Life Steal or Otherworldly Vamp. */
    public double bonusHealPercent() {
        return bonusHealPercent;
    }

    /** What this hit healed its attacker, before the maximum health cut it off. 0 until the hit has landed. */
    public double healed() {
        return healed;
    }

    void recordHealed(double amount) {
        healed = amount;
    }
}
