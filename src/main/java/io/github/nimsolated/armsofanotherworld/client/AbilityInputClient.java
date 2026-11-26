package io.github.nimsolated.armsofanotherworld.client;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ClassWeaponItem;
import io.github.nimsolated.armsofanotherworld.network.AbilityCastPayload;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Tells the server which ability key was pressed while a class weapon is held, and frees right click for ability 1. */
@EventBusSubscriber(modid = ModIdentity.MOD_ID, value = Dist.CLIENT)
public final class AbilityInputClient {

    private AbilityInputClient() {
    }

    /**
     * While a class weapon is held, right click stops using items and placing blocks, since it casts ability 1. That also
     * stops it from opening doors and chests or trading, which the game design accepts for as long as the weapon is held.
     */
    @SubscribeEvent
    public static void onUseClick(InputEvent.InteractionKeyMappingTriggered event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (event.isUseItem() && player != null && player.getMainHandItem().getItem() instanceof ClassWeaponItem) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        boolean canCast = player != null && minecraft.screen == null && player.isAlive()
                && player.getMainHandItem().getItem() instanceof ClassWeaponItem;
        for (int index = 0; index < AbilityKeys.BY_SLOT.length; index++) {
            KeyMapping key = AbilityKeys.BY_SLOT[index];
            // Presses are always used up, so ones from before the weapon was held do not fire later.
            while (key.consumeClick()) {
                // Ability 2 on the sneak key is cast by a tap of it instead, which ShiftTapClient sends on release.
                boolean castOnRelease = key == AbilityKeys.ABILITY_2 && ShiftTapClient.abilityTwoIsOnTheSneakKey(minecraft);
                if (canCast && !castOnRelease) {
                    PacketDistributor.sendToServer(new AbilityCastPayload(index + AbilityCastPayload.FIRST_SLOT));
                }
            }
        }
    }
}
