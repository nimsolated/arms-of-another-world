package io.github.nimsolated.armsofanotherworld.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.CrimsonFlowerEntity;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.FlowerPhase;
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
 * Draws the flower's glowing pistil a second time at full light, added to the model, pulsing slowly while it waits and fast in the last
 * second. GeckoLib's own glow layer reads a different kind of file, so this one reads the mask the model comes with, as the scythe's does.
 */
public final class FlowerGlowLayer extends GeoRenderLayer<CrimsonFlowerEntity> {

    private static final RenderType GLOW = RenderType.eyes(ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "textures/entity/crimson_flower_glowmask.png"));
    private static final double WAITING_RADIANS_PER_TICK = 0.15;
    private static final double ARMING_RADIANS_PER_TICK = 0.9;

    public FlowerGlowLayer(GeoRenderer<CrimsonFlowerEntity> renderer) {
        super(renderer);
    }

    @Override
    public void render(PoseStack poseStack, CrimsonFlowerEntity animatable, BakedGeoModel bakedModel, RenderType renderType, MultiBufferSource bufferSource,
            VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
        double time = animatable.level().getGameTime() + partialTick;
        FlowerPhase phase = animatable.phase();
        double speed = phase == FlowerPhase.ARMING ? ARMING_RADIANS_PER_TICK : WAITING_RADIANS_PER_TICK;
        double brightness = phase == FlowerPhase.BURST ? 1.0 : 0.65 + 0.35 * Math.sin(time * speed);
        int level = (int) Math.round(Math.max(0.0, Math.min(1.0, brightness)) * 255);
        getRenderer().reRender(bakedModel, poseStack, bufferSource, animatable, GLOW, bufferSource.getBuffer(GLOW), partialTick, LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, FastColor.ARGB32.color(255, level, level, level));
    }
}
