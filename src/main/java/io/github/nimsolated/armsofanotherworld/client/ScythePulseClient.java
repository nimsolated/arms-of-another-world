package io.github.nimsolated.armsofanotherworld.client;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ClassWeaponItem;
import io.github.nimsolated.armsofanotherworld.client.hud.ClassHudLayer;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ScythePulse;
import io.github.nimsolated.armsofanotherworld.framework.hud.StackDisplay;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

/**
 * Keeps the heartbeat of the scythe's glow going, once for each frame. Its speed follows the Deep Wounds stacks the passive slot of
 * the HUD shows (the player's own stacks on the target under the crosshair, or else the one hit last), and rests at the slowest
 * beat when there are none. The server does not tell the client about other players' stacks, so their scythes beat at the resting speed.
 */
@EventBusSubscriber(modid = ModIdentity.MOD_ID, value = Dist.CLIENT)
public final class ScythePulseClient {

    private static final ScythePulse PULSE = new ScythePulse();
    private static final double TICKS_PER_SECOND = 20;

    /** The point of a beat a picture holds the pulse at, or {@code null} while it beats. */
    private static Double heldPhase;

    private ScythePulseClient() {
    }

    /** How bright the glow is right now, from the dim between beats to full on a throb. */
    public static float brightness() {
        return (float) PULSE.brightness();
    }

    /** Puts the pulse at a point of a beat and holds it there, for pictures. Pass {@code null} to let it beat again. */
    public static void hold(Double beatPhase) {
        heldPhase = beatPhase;
        if (beatPhase != null) {
            PULSE.setPhase(beatPhase);
        }
    }

    @SubscribeEvent
    public static void onFrameStart(RenderFrameEvent.Pre event) {
        if (heldPhase != null) {
            return;
        }
        double seconds = event.getPartialTick().getRealtimeDeltaTicks() / TICKS_PER_SECOND;
        PULSE.advance(seconds, beatsPerMinute(Minecraft.getInstance()));
    }

    private static double beatsPerMinute(Minecraft minecraft) {
        if (minecraft.level == null || minecraft.player == null || !(minecraft.player.getMainHandItem().getItem() instanceof ClassWeaponItem)) {
            return ScythePulse.RESTING_BPM;
        }
        Optional<StackDisplay.Entry> stacks = ClassHudLayer.chooseStacks(minecraft, minecraft.level.getGameTime());
        return stacks.map(entry -> ScythePulse.beatsPerMinute(entry.stacks(), entry.max())).orElse(ScythePulse.RESTING_BPM);
    }
}
