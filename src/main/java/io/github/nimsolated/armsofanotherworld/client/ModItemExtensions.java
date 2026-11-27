package io.github.nimsolated.armsofanotherworld.client;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ClassWeaponItem;
import io.github.nimsolated.armsofanotherworld.classes.ModItems;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

/** Draws the class weapons with their cube models instead of a flat item sprite, and has the player hold them in two hands. */
@EventBusSubscriber(modid = ModIdentity.MOD_ID, value = Dist.CLIENT)
public final class ModItemExtensions {

    private ModItemExtensions() {
    }

    @SubscribeEvent
    public static void onRegisterClientExtensions(RegisterClientExtensionsEvent event) {
        // The model and texture files are found by this name: geo/item/ and textures/item/.
        ResourceLocation scythe = ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "crimson_reaper_scythe");
        event.registerItem(new IClientItemExtensions() {
            private GeoItemRenderer<ClassWeaponItem> renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                // Made on first use, because the models are not loaded yet when the extensions are registered.
                if (renderer == null) {
                    renderer = new GeoItemRenderer<>(new DefaultedItemGeoModel<>(scythe));
                    renderer.addRenderLayer(new ScytheGlowLayer(renderer));
                }
                return renderer;
            }

            /** Only the main hand is posed; a scythe in the off hand is held as any item. */
            @Override
            public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
                return hand == InteractionHand.MAIN_HAND ? ScytheArmPose.PROXY.getValue() : null;
            }
        }, ModItems.CRIMSON_REAPER_SCYTHE.get());
    }
}
