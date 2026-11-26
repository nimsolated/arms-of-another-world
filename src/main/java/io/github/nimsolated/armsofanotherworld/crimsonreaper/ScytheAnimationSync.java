package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import io.github.nimsolated.armsofanotherworld.classes.ClassWeaponItem;
import io.github.nimsolated.armsofanotherworld.hud.Connections;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.network.packet.SingletonAnimTriggerPacket;
import software.bernie.geckolib.network.packet.StopTriggeredSingletonAnimPacket;

/**
 * Starts and stops the scythe's animations for a player's held weapon, from the server, so the player and everyone who can
 * see them watch the same animation. Nothing is sent to a player who cannot take GeckoLib's message: a fake or test player has no
 * connection behind it, and sending to one fails.
 */
public final class ScytheAnimationSync {

    private ScytheAnimationSync() {
    }

    public static void play(ServerPlayer player, String trigger) {
        ItemStack stack = player.getMainHandItem();
        if (stack.getItem() instanceof ClassWeaponItem weapon && Connections.canReceive(player, SingletonAnimTriggerPacket.TYPE)) {
            weapon.triggerAnim(player, GeoItem.getOrAssignId(stack, player.serverLevel()), ScytheAnimations.CONTROLLER, trigger);
        }
    }

    /** Ends an animation that holds its last pose, such as the charge, when the hold ends without a swing. */
    public static void stop(ServerPlayer player, String trigger) {
        ItemStack stack = player.getMainHandItem();
        if (stack.getItem() instanceof ClassWeaponItem weapon && Connections.canReceive(player, StopTriggeredSingletonAnimPacket.TYPE)) {
            weapon.stopTriggeredAnim(player, GeoItem.getOrAssignId(stack, player.serverLevel()), ScytheAnimations.CONTROLLER, trigger);
        }
    }
}
