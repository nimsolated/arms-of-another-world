package io.github.nimsolated.armsofanotherworld.stats;

import io.github.nimsolated.armsofanotherworld.config.ServerConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

/**
 * A player's Otherworldly Power and Weapon Power while using a class: what gear, potions and effects give through the
 * attribute, plus the class's base power. Mastery levels do not give power. The base is added here, where power is read,
 * rather than stored as an attribute modifier, so there is no modifier to add and remove as the class is entered and left. The sum is then multiplied
 * by {@link PowerMultipliers}.
 */
public final class PowerSources {

    private PowerSources() {
    }

    public static double of(Player player, ResourceLocation classId) {
        return (player.getAttributeValue(ModAttributes.OTHERWORLDLY_POWER) + ServerConfig.classBasePower(classId)) * PowerMultipliers.factor(player);
    }

    /** What Weapon Damage scales with: the Weapon Power attribute plus the class's base Weapon Power. */
    public static double weaponPower(Player player, ResourceLocation classId) {
        return (player.getAttributeValue(ModAttributes.WEAPON_POWER) + ServerConfig.classBaseWeaponPower(classId)) * PowerMultipliers.factor(player);
    }
}
