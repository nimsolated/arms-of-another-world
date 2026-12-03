package io.github.nimsolated.armsofanotherworld.stats;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/** The four damage types and the tag that groups the two that are Weapon Damage. Their definitions and the tags that make them skip vanilla defences are data files. */
public final class ModDamageTypes {

    /** The attack button's combo and the charged attack. Reduced only by Weapon Resistance. */
    public static final ResourceKey<DamageType> WEAPON_DAMAGE = key("weapon_damage");
    /**
     * Deep Wounds' bleed. It is Weapon Damage in every rule (see {@link #WEAPON_DAMAGE_TYPES}) but, like Otherworldly Damage, it has no
     * knockback, so a bleed that ticks every second does not push its target about.
     */
    public static final ResourceKey<DamageType> BLEED_DAMAGE = key("bleed_damage");
    /**
     * The landing of Verdict of the Blood God with the Objective Verdict pick. It is Weapon Damage in every rule (see {@link #WEAPON_DAMAGE_TYPES}) with no
     * knockback, since the scythe falls from above, and it has the death message of Weapon Damage.
     */
    public static final ResourceKey<DamageType> VERDICT_DAMAGE = key("verdict_damage");
    /** Most abilities. Reduced only by Otherworldly Resistance. */
    public static final ResourceKey<DamageType> OTHERWORLDLY_DAMAGE = key("otherworldly_damage");
    /** Ignores every resistance and absorption. */
    public static final ResourceKey<DamageType> PURE_DAMAGE = key("pure_damage");

    /** The damage that is Weapon Damage: the attack button's hits, Deep Wounds' bleed and the Objective Verdict's landing. Reduced by Weapon Resistance and shown in its color. */
    public static final TagKey<DamageType> WEAPON_DAMAGE_TYPES =
            TagKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "weapon_damage"));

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

    /** A hit that may be critical and may heal its attacker an extra share of it. A new one is needed for every hit. */
    public static HitSource hit(Level level, ResourceKey<DamageType> type, Entity cause, boolean critical, double bonusHealPercent) {
        return new HitSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type), cause, critical, bonusHealPercent);
    }
}
