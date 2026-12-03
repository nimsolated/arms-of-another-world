package io.github.nimsolated.armsofanotherworld.stats;

import io.github.nimsolated.armsofanotherworld.framework.stats.AttackSpeed;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

/**
 * A class's Attack Speed and Cooldown Reduction for one player: the attributes and the class's own bonuses together. Every basic
 * attack interval and every class cooldown, of an ability or of a passive that has one, goes through here, so what the stat sheet
 * shows is what the class does.
 */
public final class ClassStats {

    private ClassStats() {
    }

    /** Ticks between two basic attacks: the class's base interval at the attribute's Attack Speed plus the class's own. */
    public static long attackIntervalTicks(Player player, ResourceLocation classId) {
        ClassStatSource source = source(classId);
        double bonus = player.getAttributeValue(ModAttributes.ATTACK_SPEED) + source.attackSpeedPercent(player);
        return AttackSpeed.intervalTicks(source.baseAttackIntervalTicks(), bonus);
    }

    /** What every cooldown of the class is multiplied by: the attribute's factor times the class's own. */
    public static double cooldownFactor(Player player, ResourceLocation classId) {
        return player.getAttributeValue(ModAttributes.COOLDOWN_FACTOR) * source(classId).cooldownFactor(player);
    }

    private static ClassStatSource source(ResourceLocation classId) {
        return ClassStatSources.of(classId).orElseThrow(() -> new IllegalStateException("no stat source is registered for " + classId));
    }
}
