package io.github.nimsolated.armsofanotherworld.client.hud;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.client.ShiftTapClient;
import io.github.nimsolated.armsofanotherworld.hud.ComboHudStore;
import io.github.nimsolated.armsofanotherworld.hud.DamageNumberStore;
import io.github.nimsolated.armsofanotherworld.hud.DeepWoundsHudStore;
import io.github.nimsolated.armsofanotherworld.hud.HudStore;
import io.github.nimsolated.armsofanotherworld.hud.ReapDashStore;
import io.github.nimsolated.armsofanotherworld.hud.ScytheSwingStore;
import io.github.nimsolated.armsofanotherworld.hud.StatSheetStore;
import io.github.nimsolated.armsofanotherworld.hud.VisualStores;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

@EventBusSubscriber(modid = ModIdentity.MOD_ID, value = Dist.CLIENT)
public final class HudClientEvents {

    private HudClientEvents() {
    }

    @SubscribeEvent
    public static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.HOTBAR, ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "class_hud"), new ClassHudLayer());
        event.registerAbove(VanillaGuiLayers.HOTBAR, ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "stat_panel"), new StatPanelLayer());
    }

    /** What was told about the last world must not show in the next one. */
    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        clearAll();
    }

    /** A proxy moves a player to another server through a new login with no logout before it, so a login clears as well. */
    @SubscribeEvent
    public static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
        clearAll();
    }

    /** Everything the client was told about the world it is in, and what it keeps between frames because of it. */
    public static void clearAll() {
        HudStore.clear();
        StatSheetStore.clear();
        StatPanelLayer.reset();
        DeepWoundsHudStore.clear();
        ComboHudStore.clear();
        DamageNumberStore.clear();
        ReapDashStore.clear();
        ScytheSwingStore.clear();
        VisualStores.clear();
        ClassHudLayer.reset();
        ShiftTapClient.reset();
    }
}
