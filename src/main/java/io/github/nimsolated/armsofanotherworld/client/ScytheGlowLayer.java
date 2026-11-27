package io.github.nimsolated.armsofanotherworld.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ClassWeaponItem;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/**
 * Draws the scythe's glowing parts a second time on top of the model: the glow mask holds only the colors that glow, and it is drawn at
 * full light and added to what is below, scaled by the pulse. GeckoLib's own glow layer reads a different kind of file, so this one
 * reads the mask the model comes with.
 */
public final class ScytheGlowLayer extends GeoRenderLayer<ClassWeaponItem> {

    private static final RenderType GLOW = RenderType.eyes(ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "textures/item/crimson_reaper_scythe_glowmask.png"));

    public ScytheGlowLayer(GeoRenderer<ClassWeaponItem> renderer) {
        super(renderer);
    }

    @Override
    public void render(PoseStack poseStack, ClassWeaponItem animatable, BakedGeoModel bakedModel, RenderType renderType, MultiBufferSource bufferSource,
            VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
        int level = Math.round(ScythePulseClient.brightness() * 255);
        getRenderer().reRender(bakedModel, poseStack, bufferSource, animatable, GLOW, bufferSource.getBuffer(GLOW), partialTick, LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, FastColor.ARGB32.color(255, level, level, level));
    }
}
