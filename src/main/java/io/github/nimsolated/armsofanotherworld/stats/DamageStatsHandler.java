package io.github.nimsolated.armsofanotherworld.stats;

import io.github.nimsolated.armsofanotherworld.framework.damage.DamageResistance;
import net.minecraft.core.Holder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Applies the mod's resistances. Vanilla armor, enchantments, shields and the Resistance effect are skipped by tags. */
public final class DamageStatsHandler {

    private DamageStatsHandler() {
    }

    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        DamageSource source = event.getSource();

        if (source.is(ModDamageTypes.PURE_DAMAGE)) {
            // Absorption hearts would take part of the hit, and Pure Damage ignores them.
            event.addReductionModifier(DamageContainer.Reduction.ABSORPTION, (container, reduction) -> 0f);
            return;
        }

        Holder<Attribute> resistance = resistanceAgainst(source);
        float amount = event.getAmount();
        // An exception in an event handler would crash the tick, so an amount that cannot be reduced is left alone.
        if (resistance == null || !Float.isFinite(amount) || amount <= 0) {
            return;
        }
        event.setAmount((float) DamageResistance.apply(amount, event.getEntity().getAttributeValue(resistance)));
    }

    private static Holder<Attribute> resistanceAgainst(DamageSource source) {
        if (source.is(ModDamageTypes.WEAPON_DAMAGE_TYPES)) {
            return ModAttributes.WEAPON_RESISTANCE;
        }
        if (source.is(ModDamageTypes.OTHERWORLDLY_DAMAGE)) {
            return ModAttributes.OTHERWORLDLY_RESISTANCE;
        }
        return null;
    }
}
