package io.github.nimsolated.armsofanotherworld.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.VerdictPhase;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.VerdictScytheEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/** Draws the giant scythe's glowing veins a second time at full light, added to the model, pulsing while it hovers and flaring at full when it falls and lands. */
public final class VerdictGlowLayer extends GeoRenderLayer<VerdictScytheEntity> {

    private static final RenderType GLOW = RenderType.eyes(ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "textures/entity/verdict_scythe_glowmask.png"));
    private static final double RADIANS_PER_TICK = 0.2;

    public VerdictGlowLayer(GeoRenderer<VerdictScytheEntity> renderer) {
        super(renderer);
    }

    @Override
    public void render(PoseStack poseStack, VerdictScytheEntity animatable, BakedGeoModel bakedModel, RenderType renderType, MultiBufferSource bufferSource,
            VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
        VerdictPhase phase = animatable.phase();
        double time = animatable.level().getGameTime() + partialTick;
        double brightness = phase == VerdictPhase.FALL || phase == VerdictPhase.IMPACT ? 1.0 : 0.7 + 0.3 * Math.sin(time * RADIANS_PER_TICK);
        int level = (int) Math.round(Math.max(0.0, Math.min(1.0, brightness)) * 255);
        getRenderer().reRender(bakedModel, poseStack, bufferSource, animatable, GLOW, bufferSource.getBuffer(GLOW), partialTick, LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, FastColor.ARGB32.color(255, level, level, level));
    }
}
