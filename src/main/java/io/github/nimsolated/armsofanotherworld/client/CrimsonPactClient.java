package io.github.nimsolated.armsofanotherworld.client;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ModParticles;
import io.github.nimsolated.armsofanotherworld.hud.PactAuraVisualStore;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Draws the aura of every Crimson Pact near the player: a ring of blood drops that circle the Reaper, and teal Otherworldly motes that
 * rise off their shoulders. In the last second the drops thin out so that the end can be seen coming. What Pacts there are comes from
 * {@link PactAuraVisualStore}.
 */
@EventBusSubscriber(modid = ModIdentity.MOD_ID, value = Dist.CLIENT)
public final class CrimsonPactClient {

    /** Matches the margin the server adds to the end tick, which the thinning out is counted back from. */
    private static final long SERVER_MARGIN_TICKS = 5;
    private static final long THINNING_TICKS = 20;
    private static final double DROPLET_CHANCE_PER_TICK = 0.7;
    private static final int TICKS_BETWEEN_MOTES = 2;
    private static final double MOTE_RISE_BLOCKS_PER_TICK = 0.04;
    private static final double MOTE_RING_BLOCKS = 0.85;

    private CrimsonPactClient() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || PactAuraVisualStore.auras().isEmpty()) {
            return;
        }
        long now = level.getGameTime();
        // A dead Reaper's aura goes with them: the server has nothing to announce for a death.
        PactAuraVisualStore.prune(now, id -> level.getEntity(id) instanceof Entity reaper && reaper.isAlive());
        for (var aura : PactAuraVisualStore.auras().entrySet()) {
            Entity reaper = level.getEntity(aura.getKey());
            if (reaper == null) {
                continue;
            }
            long remaining = aura.getValue() - SERVER_MARGIN_TICKS - now;
            if (level.random.nextFloat() < Math.min(DROPLET_CHANCE_PER_TICK, DROPLET_CHANCE_PER_TICK * remaining / THINNING_TICKS)) {
                level.addParticle(ModParticles.PACT_DROPLET.get(), reaper.getX(), reaper.getY(0.3), reaper.getZ(),
                        aura.getKey(), level.random.nextDouble() * Math.PI * 2, 0.0);
            }
            if (now % TICKS_BETWEEN_MOTES == 0 && remaining > 0) {
                // On a ring and below the eyes: a mote beside the camera of the Reaper's own first person view would fill the screen.
                double angle = level.random.nextDouble() * Math.PI * 2;
                level.addParticle(ModParticles.OTHERWORLD_SPARK.get(),
                        reaper.getX() + Math.cos(angle) * MOTE_RING_BLOCKS,
                        reaper.getY(0.35),
                        reaper.getZ() + Math.sin(angle) * MOTE_RING_BLOCKS,
                        0.0, MOTE_RISE_BLOCKS_PER_TICK, 0.0);
            }
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        PactAuraVisualStore.clear();
    }
}
