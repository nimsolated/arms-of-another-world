package io.github.nimsolated.armsofanotherworld.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.nimsolated.armsofanotherworld.classes.ClassWeaponItem;
import io.github.nimsolated.armsofanotherworld.mastery.WeaponLooks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

/**
 * Draws the scythe with its holder's mastery look: the base blade, the thorned blade with its glowing edge (level 8), or the longer jagged blade with
 * the sigil halo turning above the collar (level 10). The model holds every part and this shows the ones of the look; the baked model is shared by
 * every scythe drawn, so the parts are set again on every draw. A scythe with no player holding it (in a menu, on the ground) has the base look.
 */
public final class ScytheRenderer extends GeoItemRenderer<ClassWeaponItem> {

    /** The halo turns about the shaft this fast: once every 8 seconds. */
    private static final float HALO_RADIANS_PER_TICK = (float) (2 * Math.PI / 160);

    /** Set by the screenshot run to hold the halo still for its pictures; NaN lets it turn. */
    private static float heldHaloAngle = Float.NaN;
    /** The look of the last scythe drawn in a player's hands (the hotbar's has no holder), which the screenshot run reads to check what was drawn. */
    private static int lastHeldTier = -1;

    /** The parts of the baked model drawn last, found once: a search by name walks the bone tree. A resource reload bakes a new model. */
    private BakedGeoModel bonesOf;
    private GeoBone blade;
    private GeoBone bladeThorned;
    private GeoBone bladeLong;
    private GeoBone halo;

    public ScytheRenderer(GeoModel<ClassWeaponItem> model) {
        super(model);
    }

    public static void holdHaloAngle(float radians) {
        heldHaloAngle = radians;
    }

    public static int lastHeldTier() {
        return lastHeldTier;
    }

    @Override
    public void preRender(PoseStack poseStack, ClassWeaponItem animatable, BakedGeoModel model, MultiBufferSource bufferSource, VertexConsumer buffer,
            boolean isReRender, float partialTick, int packedLight, int packedOverlay, int colour) {
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, colour);
        if (isReRender) {
            return;
        }
        Player holder = holder();
        int tier = holder == null ? 0 : WeaponLooks.tier(holder, animatable.classId());
        if (holder != null) {
            lastHeldTier = tier;
        }
        findBones(model);
        if (blade != null) {
            blade.setHidden(tier != 0);
        }
        if (bladeThorned != null) {
            bladeThorned.setHidden(tier != 1);
        }
        if (bladeLong != null) {
            bladeLong.setHidden(tier < 2);
        }
        if (halo != null) {
            halo.setHidden(tier < 2);
            Minecraft minecraft = Minecraft.getInstance();
            float turning = minecraft.level == null ? 0.0f : (minecraft.level.getGameTime() % 160 + partialTick) * HALO_RADIANS_PER_TICK;
            halo.setRotY(Float.isNaN(heldHaloAngle) ? turning : heldHaloAngle);
        }
    }

    private void findBones(BakedGeoModel model) {
        if (model == bonesOf) {
            return;
        }
        bonesOf = model;
        blade = model.getBone("blade").orElse(null);
        bladeThorned = model.getBone("blade_thorned").orElse(null);
        bladeLong = model.getBone("blade_long").orElse(null);
        halo = model.getBone("halo").orElse(null);
    }

    /** The player holding the scythe being drawn, or null for one in a menu or on the ground. */
    private static Player holder() {
        Minecraft minecraft = Minecraft.getInstance();
        int holderId = ScytheHolder.id();
        Entity holder = minecraft.level == null || holderId < 0 ? null : minecraft.level.getEntity(holderId);
        return holder instanceof Player player ? player : null;
    }
}
