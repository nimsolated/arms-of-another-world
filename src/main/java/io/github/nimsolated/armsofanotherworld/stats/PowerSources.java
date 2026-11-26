package io.github.nimsolated.armsofanotherworld.stats;

import io.github.nimsolated.armsofanotherworld.config.ServerConfig;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryService;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

/**
 * A player's Otherworldly Power while using a class: what gear, potions and effects give through the attribute, plus the
 * class's base power and a bonus for each mastery level. The last two are added here, where power is read, rather than
 * stored as attribute modifiers, so there is no modifier to add and remove as the class is entered and left.
 */
public final class PowerSources {

    private PowerSources() {
    }

    public static double of(Player player, ResourceLocation classId) {
        return player.getAttributeValue(ModAttributes.OTHERWORLDLY_POWER)
                + ServerConfig.classBasePower(classId)
                + ServerConfig.classPowerPerMasteryLevel(classId) * MasteryService.levelOf(player, classId);
    }
}
