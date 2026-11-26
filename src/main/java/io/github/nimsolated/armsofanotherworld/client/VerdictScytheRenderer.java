package io.github.nimsolated.armsofanotherworld.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.nimsolated.armsofanotherworld.classes.ModItems;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.VerdictScytheEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** A placeholder giant scythe: the scythe item drawn at four times its size, until the real model exists. */
public class VerdictScytheRenderer extends EntityRenderer<VerdictScytheEntity> {

    private static final float SCALE = 4.0f;

    private final EntityRendererProvider.Context context;
    private final ItemStack scythe = new ItemStack(ModItems.CRIMSON_REAPER_SCYTHE.get());

    public VerdictScytheRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.context = context;
    }

    @Override
    public void render(VerdictScytheEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        // Point down at the target, as a blade falling on it.
        poseStack.translate(0.0, 1.0, 0.0);
        poseStack.mulPose(com.mojang.math.Axis.XP.rotationDegrees(180.0f));
        poseStack.scale(SCALE, SCALE, SCALE);
        context.getItemRenderer().renderStatic(scythe, ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer,
                entity.level(), entity.getId());
        poseStack.popPose();
        super.render(entity, yaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(VerdictScytheEntity entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
