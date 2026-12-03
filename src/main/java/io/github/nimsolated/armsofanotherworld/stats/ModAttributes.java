package io.github.nimsolated.armsofanotherworld.stats;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The stats of the damage model. Every living entity has them, so commands, potions and gear can change any of them. */
public final class ModAttributes {

    public static final DeferredRegister<Attribute> REGISTER = DeferredRegister.create(Registries.ATTRIBUTE, ModIdentity.MOD_ID);

    public static final DeferredHolder<Attribute, Attribute> OTHERWORLDLY_POWER =
            register("otherworldly_power", 0, 0, 10_000);
    /** What Weapon Damage scales with, the way Otherworldly Damage scales with Otherworldly Power. */
    public static final DeferredHolder<Attribute, Attribute> WEAPON_POWER =
            register("weapon_power", 0, 0, 10_000);
    public static final DeferredHolder<Attribute, Attribute> WEAPON_RESISTANCE =
            register("weapon_resistance", 0, -1_000, 10_000);
    public static final DeferredHolder<Attribute, Attribute> OTHERWORLDLY_RESISTANCE =
            register("otherworldly_resistance", 0, -1_000, 10_000);
    /** Bonus percent on the speed of basic attacks: +100% halves the time between them. */
    public static final DeferredHolder<Attribute, Attribute> ATTACK_SPEED =
            register("attack_speed", 0, -90, 1_000);
    /**
     * What every cooldown is multiplied by. A source of Cooldown Reduction is an {@code ADD_MULTIPLIED_TOTAL} modifier of
     * minus its share, so sources multiply with each other; the floor keeps a cooldown from ever disappearing.
     */
    public static final DeferredHolder<Attribute, Attribute> COOLDOWN_FACTOR =
            register("cooldown_factor", 1, 0.01, 1, Attribute.Sentiment.NEGATIVE);
    /** Health healed each second, in health points, on top of vanilla's own regeneration. */
    public static final DeferredHolder<Attribute, Attribute> HEALTH_REGENERATION =
            register("health_regeneration", 0, 0, 1_000);
    /** Percent of Weapon Damage dealt, after resistance, that heals the attacker. */
    public static final DeferredHolder<Attribute, Attribute> LIFE_STEAL =
            register("life_steal", 0, 0, 1_000);
    /** Percent of Otherworldly Damage dealt, after resistance, that heals the attacker. */
    public static final DeferredHolder<Attribute, Attribute> OTHERWORLDLY_VAMP =
            register("otherworldly_vamp", 0, 0, 1_000);
    public static final DeferredHolder<Attribute, Attribute> WEAPON_PENETRATION_FLAT =
            register("weapon_penetration_flat", 0, 0, 10_000);
    public static final DeferredHolder<Attribute, Attribute> WEAPON_PENETRATION_PERCENT =
            register("weapon_penetration_percent", 0, 0, 100);
    public static final DeferredHolder<Attribute, Attribute> OTHERWORLDLY_PENETRATION_FLAT =
            register("otherworldly_penetration_flat", 0, 0, 10_000);
    public static final DeferredHolder<Attribute, Attribute> OTHERWORLDLY_PENETRATION_PERCENT =
            register("otherworldly_penetration_percent", 0, 0, 100);
    public static final DeferredHolder<Attribute, Attribute> CRITICAL_CHANCE =
            register("critical_chance", 0, 0, 100);
    /** Percent of a hit that a critical hit deals: 200 doubles it. */
    public static final DeferredHolder<Attribute, Attribute> CRITICAL_DAMAGE =
            register("critical_damage", 200, 100, 1_000);

    private static final List<DeferredHolder<Attribute, Attribute>> ALL = List.of(
            OTHERWORLDLY_POWER, WEAPON_POWER, WEAPON_RESISTANCE, OTHERWORLDLY_RESISTANCE, ATTACK_SPEED, COOLDOWN_FACTOR,
            HEALTH_REGENERATION, LIFE_STEAL, OTHERWORLDLY_VAMP, WEAPON_PENETRATION_FLAT, WEAPON_PENETRATION_PERCENT,
            OTHERWORLDLY_PENETRATION_FLAT, OTHERWORLDLY_PENETRATION_PERCENT, CRITICAL_CHANCE, CRITICAL_DAMAGE);

    private ModAttributes() {
    }

    private static DeferredHolder<Attribute, Attribute> register(String name, double defaultValue, double min, double max) {
        return register(name, defaultValue, min, max, Attribute.Sentiment.POSITIVE);
    }

    private static DeferredHolder<Attribute, Attribute> register(String name, double defaultValue, double min, double max,
            Attribute.Sentiment sentiment) {
        // Synced so a client can show a player's stats in tooltips and the HUD. The sentiment colors item tooltips: a
        // lower cooldown factor is good, so its modifiers below zero are shown in the "good" color.
        return REGISTER.register(name, () -> new RangedAttribute(
                "attribute.name." + ModIdentity.MOD_ID + "." + name, defaultValue, min, max).setSyncable(true).setSentiment(sentiment));
    }

    /** Vanilla only gives an entity the attributes its own type lists, so the new ones are added to every type. */
    public static void addToEveryLivingEntity(EntityAttributeModificationEvent event) {
        for (EntityType<? extends LivingEntity> type : event.getTypes()) {
            for (Holder<Attribute> attribute : ALL) {
                if (!event.has(type, attribute)) {
                    event.add(type, attribute);
                }
            }
        }
    }
}
