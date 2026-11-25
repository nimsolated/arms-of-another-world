package io.github.nimsolated.armsofanotherworld;

import io.github.nimsolated.armsofanotherworld.stats.DamageStatsHandler;
import io.github.nimsolated.armsofanotherworld.stats.ModAttributes;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

@Mod(ModIdentity.MOD_ID)
public final class ArmsOfAnotherWorld {

    public ArmsOfAnotherWorld(IEventBus modEventBus, ModContainer modContainer) {
        ModAttributes.REGISTER.register(modEventBus);
        modEventBus.addListener(ModAttributes::addToEveryLivingEntity);
        NeoForge.EVENT_BUS.addListener(DamageStatsHandler::onIncomingDamage);
    }
}
