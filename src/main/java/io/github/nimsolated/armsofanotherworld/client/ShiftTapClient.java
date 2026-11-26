package io.github.nimsolated.armsofanotherworld.client;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ClassWeaponItem;
import io.github.nimsolated.armsofanotherworld.config.ClientConfig;
import io.github.nimsolated.armsofanotherworld.network.AbilityCastPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Makes the sneak key a tap-or-hold key while a class weapon is held: a quick tap casts ability 2, and a longer hold
 * sneaks as usual, only a moment late. This only applies when ability 2 is on the sneak key, as it is by default.
 */
@EventBusSubscriber(modid = ModIdentity.MOD_ID, value = Dist.CLIENT)
public final class ShiftTapClient {

    /** How many ticks in a row the key has been held. A press shorter than a tick is polled away, which is accepted. */
    private static int heldTicks;

    private ShiftTapClient() {
    }

    /** Whether a tap of the sneak key is what casts ability 2, so the cast must not also be sent on press. */
    static boolean abilityTwoIsOnTheSneakKey(Minecraft minecraft) {
        return AbilityKeys.ABILITY_2.getKey().equals(minecraft.options.keyShift.getKey());
    }

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        boolean active = player != null && player.isAlive() && minecraft.screen == null
                && player.getMainHandItem().getItem() instanceof ClassWeaponItem
                && abilityTwoIsOnTheSneakKey(minecraft);
        if (!active) {
            heldTicks = 0;
            return;
        }

        Input input = event.getInput();
        int threshold = ClientConfig.shiftTapThresholdTicks();
        if (input.shiftKeyDown) {
            heldTicks++;
            if (heldTicks < threshold) {
                // Still short enough to be a tap, so the sneak waits to see whether it is one.
                input.shiftKeyDown = false;
            }
        } else {
            if (heldTicks > 0 && heldTicks < threshold) {
                PacketDistributor.sendToServer(new AbilityCastPayload(2));
            }
            heldTicks = 0;
        }
    }
}
