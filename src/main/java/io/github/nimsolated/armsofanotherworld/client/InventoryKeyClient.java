package io.github.nimsolated.armsofanotherworld.client;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ClassWeaponItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * While a class weapon is held and ability 3 is on the inventory key, the key casts the ability, and another key (Tab by
 * default) opens the inventory instead. With the weapon away, or ability 3 on another key, nothing changes.
 */
@EventBusSubscriber(modid = ModIdentity.MOD_ID, value = Dist.CLIENT)
public final class InventoryKeyClient {

    private InventoryKeyClient() {
    }

    private static boolean inventoryKeyIsTakenByAnAbility(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        return player != null && minecraft.screen == null
                && player.getMainHandItem().getItem() instanceof ClassWeaponItem
                && AbilityKeys.ABILITY_3.getKey().equals(minecraft.options.keyInventory.getKey());
    }

    /** Runs before Minecraft handles its keys this tick, so the presses are used up before the inventory could open. */
    @SubscribeEvent
    public static void onClientTickPre(ClientTickEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (inventoryKeyIsTakenByAnAbility(minecraft)) {
            while (minecraft.options.keyInventory.consumeClick()) {
                // The press is the ability's now, and AbilityInputClient reads it from the ability's own key.
            }
        }
    }

    @SubscribeEvent
    public static void onClientTickPost(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        boolean takenByAnAbility = inventoryKeyIsTakenByAnAbility(minecraft);
        // Presses are always used up, so ones from before the weapon was held do not open the inventory later.
        while (AbilityKeys.OPEN_INVENTORY.consumeClick()) {
            if (takenByAnAbility) {
                // The same two ways vanilla opens it: the server's own screen in creative, and the plain one otherwise.
                if (minecraft.gameMode.isServerControlledInventory()) {
                    minecraft.player.sendOpenInventory();
                } else {
                    minecraft.setScreen(new InventoryScreen(minecraft.player));
                }
            }
        }
    }
}
