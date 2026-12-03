package io.github.nimsolated.armsofanotherworld.stats;

import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/** The Health Regeneration stat: heals its amount once a second, on top of vanilla's own regeneration. Players and mobs alike. */
public final class HealthRegeneration {

    private static final int TICKS_PER_SECOND = 20;

    private HealthRegeneration() {
    }

    public static void onEntityTick(EntityTickEvent.Post event) {
        // One heal a second, on each entity's own second, keeps the attribute read off most ticks and needs no state.
        if (event.getEntity() instanceof LivingEntity entity && !entity.level().isClientSide()
                && entity.tickCount % TICKS_PER_SECOND == 0) {
            regenerate(entity);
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
