package io.github.nimsolated.armsofanotherworld.stats;

import io.github.nimsolated.armsofanotherworld.framework.stats.AttackSpeed;
import io.github.nimsolated.armsofanotherworld.framework.stats.CooldownReduction;
import io.github.nimsolated.armsofanotherworld.framework.stats.Mobility;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Works out a player's {@link StatSheet} for a class from the same sources gameplay reads. */
public final class StatSheets {

    private StatSheets() {
    }

    /** Null when the class has no stat source, which only a class added without one can cause. */
    @Nullable
    public static StatSheet of(ServerPlayer player, ResourceLocation classId) {
        ClassStatSource source = ClassStatSources.of(classId).orElse(null);
        if (source == null) {
            return null;
        }
        long interval = source.attackIntervalTicks(player);
        double cooldownFactor = player.getAttributeValue(ModAttributes.COOLDOWN_FACTOR) * source.cooldownFactor(player);
        MobEffectInstance jumpBoost = player.getEffect(MobEffects.JUMP);
        int jumpBoostLevel = jumpBoost == null ? 0 : jumpBoost.getAmplifier() + 1;
        return new StatSheet(
                PowerSources.weaponPower(player, classId),
                PowerSources.of(player, classId),
                AttackSpeed.attacksPerSecond(interval),
                CooldownReduction.percent(cooldownFactor),
                player.getAttributeValue(ModAttributes.WEAPON_RESISTANCE),
                player.getAttributeValue(ModAttributes.OTHERWORLDLY_RESISTANCE),
                player.getMaxHealth(),
                player.getAttributeValue(ModAttributes.HEALTH_REGENERATION),
                Mobility.blocksPerSecond(player.getAttributeValue(Attributes.MOVEMENT_SPEED)),
                Mobility.jumpHeight(player.getAttributeValue(Attributes.JUMP_STRENGTH), jumpBoostLevel),
                player.getAttributeValue(ModAttributes.LIFE_STEAL),
                player.getAttributeValue(ModAttributes.OTHERWORLDLY_VAMP),
                player.getAttributeValue(ModAttributes.WEAPON_PENETRATION_FLAT),
                player.getAttributeValue(ModAttributes.WEAPON_PENETRATION_PERCENT),
                player.getAttributeValue(ModAttributes.OTHERWORLDLY_PENETRATION_FLAT),
                player.getAttributeValue(ModAttributes.OTHERWORLDLY_PENETRATION_PERCENT),
                player.getAttributeValue(ModAttributes.CRITICAL_CHANCE),
                player.getAttributeValue(ModAttributes.CRITICAL_DAMAGE));
    }
}
