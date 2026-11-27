package io.github.nimsolated.armsofanotherworld.client;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.VerdictScytheEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Draws the giant scythe from the Reaper's scythe model, blade down, at a size that makes it about six blocks long, with its veins glowing. */
public final class VerdictScytheRenderer extends GeoEntityRenderer<VerdictScytheEntity> {

    private static final float SCALE = 1.5f;

    public VerdictScytheRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "verdict_scythe")));
        withScale(SCALE);
        addRenderLayer(new VerdictGlowLayer(this));
    }
}
