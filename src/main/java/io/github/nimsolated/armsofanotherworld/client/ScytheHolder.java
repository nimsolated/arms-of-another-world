package io.github.nimsolated.armsofanotherworld.client;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

/**
 * Who is holding the scythe that is being drawn right now. The item renderer is not told, but a player in third person is drawn
 * between the two render events, and the first person view sets it itself. It is only used on the render thread.
 */
@EventBusSubscriber(modid = ModIdentity.MOD_ID, value = Dist.CLIENT)
public final class ScytheHolder {

    private static final int NOBODY = -1;
    private static int holderId = NOBODY;

    private ScytheHolder() {
    }

    /** The entity id of the holder of the scythe being drawn, or -1 when it is drawn on its own, as in a menu or on the ground. */
    public static int id() {
        return holderId;
    }

    static void set(int entityId) {
        holderId = entityId;
    }

    static void clear() {
        holderId = NOBODY;
    }

    @SubscribeEvent
    public static void onRenderPlayerStart(RenderLivingEvent.Pre<?, ?> event) {
        if (event.getEntity() instanceof Player) {
            holderId = event.getEntity().getId();
        }
    }

    @SubscribeEvent
    public static void onRenderPlayerEnd(RenderLivingEvent.Post<?, ?> event) {
        if (event.getEntity() instanceof Player) {
            holderId = NOBODY;
        }
    }
}
