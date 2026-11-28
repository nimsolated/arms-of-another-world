package io.github.nimsolated.armsofanotherworld.client;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ClassWeaponItem;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReapDash;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReapDashRun;
import io.github.nimsolated.armsofanotherworld.hud.ReapDashStore;
import io.github.nimsolated.armsofanotherworld.network.ReapDashDonePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Runs the dash of the player's own charged attack. The player's movement belongs to their client, and a push the server gave from its own
 * clock was cut short whenever a stutter bunched the client's ticks: the stop arrived before the client had run all the pushes. So the
 * client counts its own ticks, one push for each, and the dash always adds up to the whole distance. It goes through the player's normal
 * movement, so walls still stop it and it is as smooth as any walking.
 */
@EventBusSubscriber(modid = ModIdentity.MOD_ID, value = Dist.CLIENT)
public final class ReapDashClient {

    private ReapDashClient() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        ReapDashRun run = ReapDashStore.current();
        if (run == null) {
            return;
        }
        // The server cancels the sweep when the player dies or puts the scythe away, so the dash ends with it. A paused game does not tick the player.
        if (player == null || !player.isAlive() || !(player.getMainHandItem().getItem() instanceof ClassWeaponItem)) {
            ReapDashStore.clear();
            return;
        }
        if (minecraft.isPaused()) {
            return;
        }
        // The keys stay off through the stop tick as well, and come back on the tick after it.
        if (run.isStopGiven()) {
            ReapDashStore.clear();
            return;
        }
        ReapDash.Step step = run.next();
        Vec3 motion = player.getDeltaMovement();
        // The height is left to gravity and jumps. On the stop the player is brought to a halt, as the server's stop did.
        player.setDeltaMovement(step.velocityX(), motion.y, step.velocityZ());
        if (step.sweep()) {
            // The position reports of all the pushes have gone to the server already, so it can now do the sweep from where the dash ended.
            PacketDistributor.sendToServer(new ReapDashDonePayload());
        }
    }

    /** While the dash runs the keys do not push, so a held key cannot lengthen or bend it. */
    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (ReapDashStore.current() != null) {
            Input input = event.getInput();
            input.forwardImpulse = 0;
            input.leftImpulse = 0;
            input.up = false;
            input.down = false;
            input.left = false;
            input.right = false;
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ReapDashStore.clear();
    }
}
