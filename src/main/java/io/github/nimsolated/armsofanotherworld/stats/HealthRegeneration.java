package io.github.nimsolated.armsofanotherworld.stats;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** The Health Regeneration stat: heals its amount once a second, on top of vanilla's own regeneration. Players only. */
public final class HealthRegeneration {

    private static final int TICKS_PER_SECOND = 20;

    private HealthRegeneration() {
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        // One heal a second keeps the attribute read off most ticks and needs no per-player state.
        if (!player.level().isClientSide() && player.tickCount % TICKS_PER_SECOND == 0) {
            regenerate(player);
        }
    }

    /** One second's worth of regeneration. Nothing happens at full health, when dead, or at 0. */
    public static void regenerate(LivingEntity entity) {
        double amount = entity.getAttributeValue(ModAttributes.HEALTH_REGENERATION);
        if (amount > 0 && entity.isAlive() && entity.getHealth() < entity.getMaxHealth()) {
            entity.heal((float) amount);
        }
    }
}
