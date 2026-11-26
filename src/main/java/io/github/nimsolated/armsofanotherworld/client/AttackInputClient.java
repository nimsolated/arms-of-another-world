package io.github.nimsolated.armsofanotherworld.client;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ClassWeaponItem;
import io.github.nimsolated.armsofanotherworld.network.AttackInputPayload;
import io.github.nimsolated.armsofanotherworld.network.AttackInputPayload.Action;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Sends the attack button's presses and releases to the server while a class weapon is held, and stops the vanilla attack
 * so the server alone decides what a swing does. The client says when the button changed, never how long it was held.
 */
@EventBusSubscriber(modid = ModIdentity.MOD_ID, value = Dist.CLIENT)
public final class AttackInputClient {

    /** Whether the server has been told about a press that has not been released yet. */
    private static boolean holding;

    private AttackInputClient() {
    }

    /** Fires once for every click, even one shorter than a tick, so this is where the press is reported. */
    @SubscribeEvent
    public static void onAttackClick(InputEvent.InteractionKeyMappingTriggered event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!event.isAttack() || player == null || !holdsClassWeapon(player)) {
            return;
        }
        event.setSwingHand(false);
        event.setCanceled(true);
        PacketDistributor.sendToServer(new AttackInputPayload(Action.PRESS));
        holding = true;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!holding) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null) {
            // The connection is gone, so there is no server left to tell.
            holding = false;
            return;
        }
        boolean stillValid = minecraft.screen == null && player.isAlive() && holdsClassWeapon(player);
        if (stillValid && minecraft.options.keyAttack.isDown()) {
            return;
        }
        // A screen opening or the weapon being put away cancels the hold, so a charge never fires from a menu.
        PacketDistributor.sendToServer(new AttackInputPayload(stillValid ? Action.RELEASE : Action.CANCEL));
        holding = false;
    }

    private static boolean holdsClassWeapon(LocalPlayer player) {
        return player.getMainHandItem().getItem() instanceof ClassWeaponItem;
    }
}
