package io.github.nimsolated.armsofanotherworld.stats;

import io.github.nimsolated.armsofanotherworld.framework.stats.LifeSteal;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * Heals an attacker a share of what each of their hits dealt: Life Steal from Weapon Damage (bleed ticks included),
 * Otherworldly Vamp from Otherworldly Damage, plus a {@link HitSource}'s own bonus. Pure Damage and hurting yourself heal
 * nothing.
 */
public final class LifeStealHandler {

    private LifeStealHandler() {
    }

    public static void onDamage(LivingDamageEvent.Post event) {
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof LivingEntity attacker) || attacker == event.getEntity()) {
            return;
        }
        Holder<Attribute> share = shareFor(source);
        // Absorption hearts took part of the hit, and the overkill on a dying target counts too: neither caps the heal.
        float dealt = event.getNewDamage() + event.getReduction(DamageContainer.Reduction.ABSORPTION);
        // An exception in an event handler would crash the tick, so a hit that is not a number heals nothing.
        if (share == null || !Float.isFinite(dealt)) {
            return;
        }
        double bonus = source instanceof HitSource hit ? hit.bonusHealPercent() : 0.0;
        double fromTheStat = attacker.getAttributeValue(share);
        double healed = LifeSteal.heal(dealt, fromTheStat + bonus);
        if (healed <= 0) {
            return;
        }
        boolean wasHurt = attacker.getHealth() < attacker.getMaxHealth();
        attacker.heal((float) healed);
        if (source instanceof HitSource hit) {
            hit.recordHealed(healed);
        }
        // Only a heal that heals shows, and only the stat's part of it: an ability's own drain (Blood Siphon's) has effects of its own.
        if (wasHurt) {
            HealEffects.healed(attacker, share == ModAttributes.LIFE_STEAL ? HealEffects.Kind.LIFE_STEAL : HealEffects.Kind.OTHERWORLDLY_VAMP,
                    LifeSteal.heal(dealt, fromTheStat));
        }
    }

    @Nullable
    private static Holder<Attribute> shareFor(DamageSource source) {
        if (source.is(ModDamageTypes.WEAPON_DAMAGE_TYPES)) {
            return ModAttributes.LIFE_STEAL;
        }
        if (source.is(ModDamageTypes.OTHERWORLDLY_DAMAGE)) {
            return ModAttributes.OTHERWORLDLY_VAMP;
        }
        return null;
    }
}
