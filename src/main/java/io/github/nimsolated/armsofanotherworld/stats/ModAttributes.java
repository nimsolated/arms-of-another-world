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

    private static final List<DeferredHolder<Attribute, Attribute>> ALL =
            List.of(OTHERWORLDLY_POWER, WEAPON_POWER, WEAPON_RESISTANCE, OTHERWORLDLY_RESISTANCE);

    private ModAttributes() {
    }

    private static DeferredHolder<Attribute, Attribute> register(String name, double defaultValue, double min, double max) {
        // Synced so a client can show a player's stats in tooltips and later in the HUD.
        return REGISTER.register(name, () -> new RangedAttribute(
                "attribute.name." + ModIdentity.MOD_ID + "." + name, defaultValue, min, max).setSyncable(true));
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
