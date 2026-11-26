package io.github.nimsolated.armsofanotherworld.client;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ClassWeaponItem;
import io.github.nimsolated.armsofanotherworld.classes.ModItems;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

/** Draws the class weapons with their animated models instead of a flat item sprite. */
@EventBusSubscriber(modid = ModIdentity.MOD_ID, value = Dist.CLIENT)
public final class ModItemExtensions {

    private ModItemExtensions() {
    }

    @SubscribeEvent
    public static void onRegisterClientExtensions(RegisterClientExtensionsEvent event) {
        // The model, texture and animation files are found by this name: geo/item/, textures/item/ and animations/item/.
        ResourceLocation scythe = ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "crimson_reaper_scythe");
        event.registerItem(new IClientItemExtensions() {
            private GeoItemRenderer<ClassWeaponItem> renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                // Made on first use, because the models are not loaded yet when the extensions are registered.
                if (renderer == null) {
                    renderer = new GeoItemRenderer<>(new DefaultedItemGeoModel<>(scythe));
                }
                return renderer;
            }
        }, ModItems.CRIMSON_REAPER_SCYTHE.get());
    }
}
