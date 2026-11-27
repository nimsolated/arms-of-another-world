package io.github.nimsolated.armsofanotherworld.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ClassWeaponItem;
import io.github.nimsolated.armsofanotherworld.hud.PactAuraVisualStore;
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
    /**
     * The same mask with its crimson turned teal, drawn instead of the first while the holder has a Crimson Pact running. It is drawn
     * solid over the model and not added to it, because added to crimson veins teal comes out pale.
     */
    private static final RenderType GLOW_TEAL = RenderType.entityCutoutNoCull(ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "textures/item/crimson_reaper_scythe_glowmask_teal.png"));

    public ScytheGlowLayer(GeoRenderer<ClassWeaponItem> renderer) {
        super(renderer);
    }

    @Override
    public void render(PoseStack poseStack, ClassWeaponItem animatable, BakedGeoModel bakedModel, RenderType renderType, MultiBufferSource bufferSource,
            VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
        int level = Math.round(ScythePulseClient.brightness() * 255);
        boolean teal = PactAuraVisualStore.isActive(ScytheHolder.id());
        RenderType glow = teal ? GLOW_TEAL : GLOW;
        // Solid, so it cannot go below the base color between beats the way an added glow can: it dims to about half.
        int shade = teal ? 140 + Math.round(level * 115 / 255f) : level;
        getRenderer().reRender(bakedModel, poseStack, bufferSource, animatable, glow, bufferSource.getBuffer(glow), partialTick, LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, FastColor.ARGB32.color(255, shade, shade, shade));
    }
}
