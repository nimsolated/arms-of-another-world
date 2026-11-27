package io.github.nimsolated.armsofanotherworld.client;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ModParticles;
import io.github.nimsolated.armsofanotherworld.hud.SiphonLinkVisualStore;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Draws the stream of blood of every Blood Siphon link near the player: each tick it lets a few motes off the body of the target,
 * which fly to the Reaper by themselves ({@link BloodDrainParticle}). What links there are comes from {@link SiphonLinkVisualStore}.
 */
@EventBusSubscriber(modid = ModIdentity.MOD_ID, value = Dist.CLIENT)
public final class BloodSiphonClient {

    /** How many motes leave the target on each tick, which makes the stream: about 40 a second. */
    private static final int MOTES_PER_TICK = 2;

    private BloodSiphonClient() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || SiphonLinkVisualStore.links().isEmpty()) {
            return;
        }
        SiphonLinkVisualStore.prune(level.getGameTime(), id -> level.getEntity(id) != null);
        for (var link : SiphonLinkVisualStore.links().entrySet()) {
            Entity target = level.getEntity(link.getValue().targetId());
            if (target == null) {
                continue;
            }
            for (int mote = 0; mote < MOTES_PER_TICK; mote++) {
                level.addParticle(ModParticles.BLOOD_DRAIN.get(),
                        target.getX() + (level.random.nextFloat() - 0.5) * target.getBbWidth() * 0.8,
                        target.getY() + target.getBbHeight() * (0.2 + 0.6 * level.random.nextFloat()),
                        target.getZ() + (level.random.nextFloat() - 0.5) * target.getBbWidth() * 0.8,
                        link.getKey(), 0.0, 0.0);
            }
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        SiphonLinkVisualStore.clear();
    }
}
