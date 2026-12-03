package io.github.nimsolated.armsofanotherworld;

import io.github.nimsolated.armsofanotherworld.classes.ClassAttachments;
import io.github.nimsolated.armsofanotherworld.classes.ClassSwitching;
import io.github.nimsolated.armsofanotherworld.classes.ModCreativeTabs;
import io.github.nimsolated.armsofanotherworld.classes.ModItems;
import io.github.nimsolated.armsofanotherworld.config.ClientConfig;
import io.github.nimsolated.armsofanotherworld.config.ServerConfig;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.BloodSiphonSync;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.DeepWounds;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.DeepWoundsVisualSync;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAttachments;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperCombat;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperInput;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperPicks;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperStats;
import io.github.nimsolated.armsofanotherworld.hud.HudAttachments;
import io.github.nimsolated.armsofanotherworld.hud.HudSync;
import io.github.nimsolated.armsofanotherworld.hud.StatSheetSync;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryCommand;
import io.github.nimsolated.armsofanotherworld.mastery.PickBooks;
import io.github.nimsolated.armsofanotherworld.mastery.ModAttachments;
import io.github.nimsolated.armsofanotherworld.mastery.XpAttachments;
import io.github.nimsolated.armsofanotherworld.mastery.XpEvents;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.BloodSiphonCast;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.CooldownCommand;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.CrimsonPactCast;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.CrimsonPactSync;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ModEntities;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ModParticles;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ModSounds;
import io.github.nimsolated.armsofanotherworld.network.ModNetwork;
import io.github.nimsolated.armsofanotherworld.stats.DamageNumberSync;
import io.github.nimsolated.armsofanotherworld.stats.DamageStatsHandler;
import io.github.nimsolated.armsofanotherworld.stats.ClassStatSources;
import io.github.nimsolated.armsofanotherworld.stats.HealthRegeneration;
import io.github.nimsolated.armsofanotherworld.mastery.WeaponLooks;
import io.github.nimsolated.armsofanotherworld.stats.ModAttributes;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.DeepWoundsPower;
import io.github.nimsolated.armsofanotherworld.stats.TimedAttributeBoosts;
import io.github.nimsolated.armsofanotherworld.stats.StatAttachments;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;

@Mod(ModIdentity.MOD_ID)
public final class ArmsOfAnotherWorld {

    public ArmsOfAnotherWorld(IEventBus modEventBus, ModContainer modContainer) {
        PickBooks.register(ReaperPicks.BOOK);
        ClassStatSources.register(ModClasses.CRIMSON_REAPER, ReaperStats.INSTANCE);
        ModAttributes.REGISTER.register(modEventBus);
        StatAttachments.REGISTER.register(modEventBus);
        ModAttachments.REGISTER.register(modEventBus);
        ClassAttachments.REGISTER.register(modEventBus);
        XpAttachments.REGISTER.register(modEventBus);
        ReaperAttachments.REGISTER.register(modEventBus);
        HudAttachments.REGISTER.register(modEventBus);
        ModEntities.REGISTER.register(modEventBus);
        ModParticles.REGISTER.register(modEventBus);
        ModSounds.REGISTER.register(modEventBus);
        ModItems.REGISTER.register(modEventBus);
        ModCreativeTabs.REGISTER.register(modEventBus);
        modEventBus.addListener(ModAttributes::addToEveryLivingEntity);
        modEventBus.addListener(ModNetwork::register);
        NeoForge.EVENT_BUS.addListener(DamageStatsHandler::onIncomingDamage);
        NeoForge.EVENT_BUS.addListener(DamageNumberSync::onDamage);
        NeoForge.EVENT_BUS.addListener(MasteryCommand::register);
        NeoForge.EVENT_BUS.addListener(CooldownCommand::register);
        NeoForge.EVENT_BUS.addListener(ClassSwitching::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(XpEvents::onFinalizeSpawn);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, XpEvents::onDamage);
        NeoForge.EVENT_BUS.addListener(XpEvents::onDeath);
        NeoForge.EVENT_BUS.addListener(ReaperCombat::onAttackEntity);
        NeoForge.EVENT_BUS.addListener(ReaperInput::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(DeepWounds::onEntityTick);
        NeoForge.EVENT_BUS.addListener(DeepWounds::onChangedDimension);
        NeoForge.EVENT_BUS.addListener(DeepWoundsVisualSync::onStartTracking);
        NeoForge.EVENT_BUS.addListener(BloodSiphonSync::onStartTracking);
        NeoForge.EVENT_BUS.addListener(CrimsonPactSync::onStartTracking);
        NeoForge.EVENT_BUS.addListener(BloodSiphonCast::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(HudSync::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(StatSheetSync::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(CrimsonPactCast::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(TimedAttributeBoosts::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(HealthRegeneration::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(WeaponLooks::onLogin);
        NeoForge.EVENT_BUS.addListener(WeaponLooks::onClone);
        NeoForge.EVENT_BUS.addListener(DeepWoundsPower::onPlayerTick);
        // Mastery pacing and the class timings are server decisions, so the config is per world and synced to clients.
        modContainer.registerConfig(ModConfig.Type.SERVER, ServerConfig.SPEC);
        modContainer.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
    }
}
