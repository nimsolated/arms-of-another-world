package io.github.nimsolated.armsofanotherworld.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.CrimsonFlowerEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.client.model.data.ModelData;

/** A placeholder flower: a small crimson roots block, until the real look comes with the model work. */
public class CrimsonFlowerRenderer extends EntityRenderer<CrimsonFlowerEntity> {

    private static final float SCALE = 0.9f;

    public CrimsonFlowerRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(CrimsonFlowerEntity flower, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        // A block is drawn from its corner, so move it back by half its size to sit centered on the flower.
        poseStack.scale(SCALE, SCALE, SCALE);
        poseStack.translate(-0.5, 0.0, -0.5);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(Blocks.CRIMSON_ROOTS.defaultBlockState(), poseStack, buffer,
                packedLight, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
        poseStack.popPose();
        super.render(flower, yaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(CrimsonFlowerEntity flower) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
