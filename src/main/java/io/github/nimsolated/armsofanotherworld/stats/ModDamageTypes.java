package io.github.nimsolated.armsofanotherworld.stats;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/** The three damage types. Their definitions and the tags that make them skip vanilla defences are data files. */
public final class ModDamageTypes {

    /** The attack button's combo and the charged attack. Reduced only by Weapon Resistance. */
    public static final ResourceKey<DamageType> WEAPON_DAMAGE = key("weapon_damage");
    /** Most abilities. Reduced only by Otherworldly Resistance. */
    public static final ResourceKey<DamageType> OTHERWORLDLY_DAMAGE = key("otherworldly_damage");
    /** Ignores every resistance and absorption. */
    public static final ResourceKey<DamageType> PURE_DAMAGE = key("pure_damage");

    private ModDamageTypes() {
    }

    private static ResourceKey<DamageType> key(String name) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, name));
    }

    public static DamageSource source(Level level, ResourceKey<DamageType> type) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type));
    }

    /** Damage with someone behind it, so kills are credited, experience is earned and teams and PvP rules apply. */
    public static DamageSource source(Level level, ResourceKey<DamageType> type, Entity cause) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type), cause);
    }
}
