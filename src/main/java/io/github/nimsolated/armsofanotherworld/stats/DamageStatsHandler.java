package io.github.nimsolated.armsofanotherworld.stats;

import io.github.nimsolated.armsofanotherworld.framework.damage.DamageResistance;
import io.github.nimsolated.armsofanotherworld.framework.stats.Penetration;
import net.minecraft.core.Holder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Applies the mod's resistances, lowered by the attacker's penetration. Vanilla armor, enchantments, shields and the
 * Resistance effect are skipped by tags.
 */
public final class DamageStatsHandler {

    /** The stats one kind of damage is measured against: the victim's resistance and the attacker's penetration. */
    private record Defence(Holder<Attribute> resistance, Holder<Attribute> percentPenetration, Holder<Attribute> flatPenetration) {
    }

    private static final Defence WEAPON = new Defence(
            ModAttributes.WEAPON_RESISTANCE, ModAttributes.WEAPON_PENETRATION_PERCENT, ModAttributes.WEAPON_PENETRATION_FLAT);
    private static final Defence OTHERWORLDLY = new Defence(
            ModAttributes.OTHERWORLDLY_RESISTANCE, ModAttributes.OTHERWORLDLY_PENETRATION_PERCENT, ModAttributes.OTHERWORLDLY_PENETRATION_FLAT);

    private DamageStatsHandler() {
    }

    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        DamageSource source = event.getSource();

        if (source.is(ModDamageTypes.PURE_DAMAGE)) {
            // Absorption hearts would take part of the hit, and Pure Damage ignores them.
            event.addReductionModifier(DamageContainer.Reduction.ABSORPTION, (container, reduction) -> 0f);
            return;
        }

        Defence defence = defenceAgainst(source);
        float amount = event.getAmount();
        // An exception in an event handler would crash the tick, so an amount that cannot be reduced is left alone.
        if (defence == null || !Float.isFinite(amount) || amount <= 0) {
            return;
        }
        double resistance = event.getEntity().getAttributeValue(defence.resistance());
        // Penetration is read from the attacker at the moment of the hit, also for a bleed tick or a delayed blow.
        if (source.getEntity() instanceof LivingEntity attacker) {
            resistance = Penetration.effectiveResistance(resistance,
                    attacker.getAttributeValue(defence.percentPenetration()), attacker.getAttributeValue(defence.flatPenetration()));
        }
        event.setAmount((float) DamageResistance.apply(amount, resistance));
    }

    private static Defence defenceAgainst(DamageSource source) {
        if (source.is(ModDamageTypes.WEAPON_DAMAGE_TYPES)) {
            return WEAPON;
        }
        if (source.is(ModDamageTypes.OTHERWORLDLY_DAMAGE)) {
            return OTHERWORLDLY;
        }
        return null;
    }
}
