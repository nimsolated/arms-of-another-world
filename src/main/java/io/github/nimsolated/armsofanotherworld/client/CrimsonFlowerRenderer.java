package io.github.nimsolated.armsofanotherworld.client;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.CrimsonFlowerEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Draws the Crimson Flower from its cube model and animations, with the glowing pistil on top. */
public final class CrimsonFlowerRenderer extends GeoEntityRenderer<CrimsonFlowerEntity> {

    /** The model is 0.75 blocks tall, which is small beside the 6 block ring around it. */
    private static final float SCALE = 1.4f;

    public CrimsonFlowerRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "crimson_flower")));
        withScale(SCALE);
        addRenderLayer(new FlowerGlowLayer(this));
    }
}
