package io.github.nimsolated.armsofanotherworld.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ClassWeaponItem;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ScytheSwing;
import io.github.nimsolated.armsofanotherworld.hud.ScytheSwingStore;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The scythe in first person. Vanilla draws no arms for a held item, so this draws the scythe and both of the player's arms
 * itself, as one rig: the shaft runs diagonally from the left hand, lower, to the right hand, higher, and out to the right.
 * The rig turns about the middle of the body with the same swing numbers that pose the arms in third person.
 *
 * <p>Every number of the rig is in the table below, in blocks of camera space (x right, y up, -z forward), so that a change
 * to how it looks is one number.
 */
@EventBusSubscriber(modid = ModIdentity.MOD_ID, value = Dist.CLIENT)
public final class ScytheFirstPerson {

    // ------------------------------------------------------------------------------------- the rig, in camera space
    /** Where the hand that holds the scythe grips, in the ready stance. */
    private static final Vector3f MAIN_HAND = new Vector3f(0.35f, -0.185f, -0.88f);
    /** The shaft from the pommel toward the blade: held diagonally, about 50 degrees from vertical, up and out to the right and a little forward. */
    private static final Vector3f SHAFT = new Vector3f(0.78f, 0.62f, -0.28f);
    /** The blade leaves the top of the shaft going this way: straight forward, away from the player. */
    private static final Vector3f BLADE_WAY_OUT = new Vector3f(0, 0, -1);
    /**
     * How far the scythe is slid down through the main hand, along the shaft, from the point of the model that is its origin. The hand
     * then grips the shaft that much higher up: with the model at the held scale (0.33), 14 sixteenths of the model is 0.29 block,
     * which puts the hand about two thirds of the way up the shaft.
     */
    private static final float ITEM_SLIDE = 0.125f;
    /**
     * How far below the main hand, along the shaft, the other hand grips: the lower part of the shaft, so that the middle of it is
     * seen between the hands. 30 sixteenths of the model is 0.62 block, which puts that hand about a fifth of the way up the shaft.
     */
    private static final float HAND_GAP = 0.435f;
    /** The point of the body the swing turns about. */
    private static final Vector3f BODY_PIVOT = new Vector3f(0.0f, -0.6f, -0.22f);
    /** Where the shoulders are, off screen, which says which way each arm comes from. */
    private static final Vector3f MAIN_SHOULDER = new Vector3f(0.55f, -0.95f, -0.05f);
    private static final Vector3f OTHER_SHOULDER = new Vector3f(-0.55f, -0.95f, 0.0f);
    /** How far an arm part's pivot is from the middle of the fist, along the arm: 8 sixteenths of a block. */
    private static final float PIVOT_TO_GRIP = 0.5f;
    /** Turns an arm about its own length, to choose which of its sides faces the camera. */
    private static final float ARM_SPIN_DEGREES = 0.0f;
    /** The scythe sinks this far when it is being equipped. */
    private static final float EQUIP_DROP_BLOCKS = 0.8f;

    /**
     * True while this class is drawing the player's arms, so that the third person arm pose, which the model also applies when it
     * draws an arm, leaves them where they are.
     */
    static boolean drawingArms;

    private ScytheFirstPerson() {
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.isScoping() || !(player.getMainHandItem().getItem() instanceof ClassWeaponItem)) {
            return;
        }
        // Both hands are drawn when the main hand is, so the off hand has nothing of its own to draw.
        event.setCanceled(true);
        if (event.getHand() == InteractionHand.MAIN_HAND && !player.isInvisible()) {
            render(event, player);
        }
    }

    private static void render(RenderHandEvent event, LocalPlayer player) {
        boolean leftHanded = player.getMainArm() == HumanoidArm.LEFT;
        float side = leftHanded ? -1 : 1;
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource buffers = event.getMultiBufferSource();
        int light = event.getPackedLight();

        ScytheSwing.Params swing = ScytheSwingStore.params(player.getId(), player.level().getGameTime() + event.getPartialTick());

        Vector3f mainHand = mirrored(MAIN_HAND, side);
        Vector3f shaft = mirrored(SHAFT, side).normalize();
        Quaternionf frame = frameOf(shaft, mirrored(BLADE_WAY_OUT, side));
        Quaternionf frameBack = frame.conjugate(new Quaternionf());

        poseStack.pushPose();
        poseStack.translate(0, -event.getEquipProgress() * EQUIP_DROP_BLOCKS, 0);
        // The swing turns the whole rig about the body: sideways about the vertical, up and down about the left-right axis, and a twist.
        poseStack.translate(BODY_PIVOT.x, BODY_PIVOT.y, BODY_PIVOT.z);
        poseStack.mulPose(Axis.YP.rotationDegrees((float) swing.yawDegrees() * side));
        poseStack.mulPose(Axis.XP.rotationDegrees((float) -swing.pitchDegrees()));
        poseStack.mulPose(Axis.ZP.rotationDegrees((float) swing.rollDegrees() * side));
        poseStack.translate(-BODY_PIVOT.x, -BODY_PIVOT.y, -BODY_PIVOT.z);
        poseStack.translate(0, 0, (float) -swing.lungeBlocks());
        // From here the rig is in the scythe's own frame: its up is the shaft, and the main hand is the origin.
        poseStack.translate(mainHand.x, mainHand.y, mainHand.z);
        poseStack.mulPose(frame);

        ItemStack stack = player.getMainHandItem();
        poseStack.pushPose();
        poseStack.translate(0, -ITEM_SLIDE, 0);
        ScytheHolder.set(player.getId());
        Minecraft.getInstance().gameRenderer.itemInHandRenderer.renderItem(player, stack, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, false, poseStack, buffers, light);
        ScytheHolder.clear();
        poseStack.popPose();

        HumanoidArm mainArm = player.getMainArm();
        drawArm(poseStack, buffers, light, player, mainArm, new Vector3f(0, 0, 0), towardHand(mainHand, mirrored(MAIN_SHOULDER, side), frameBack));
        Vector3f otherHand = new Vector3f(0, -HAND_GAP, 0);
        Vector3f otherHandInCamera = new Vector3f(otherHand).rotate(frame).add(mainHand);
        drawArm(poseStack, buffers, light, player, mainArm.getOpposite(), otherHand, towardHand(otherHandInCamera, mirrored(OTHER_SHOULDER, side), frameBack));
        poseStack.popPose();
    }

    /** The direction from a shoulder to a hand, turned into the scythe's own frame. */
    private static Vector3f towardHand(Vector3f hand, Vector3f shoulder, Quaternionf frameBack) {
        return new Vector3f(hand).sub(shoulder).normalize().rotate(frameBack);
    }

    /** Draws one of the player's arms with its hand at a point of the rig and the arm pointing from its shoulder to the hand. */
    private static void drawArm(PoseStack poseStack, MultiBufferSource buffers, int light, AbstractClientPlayer player, HumanoidArm arm,
            Vector3f hand, Vector3f direction) {
        PlayerRenderer renderer = (PlayerRenderer) Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player);
        boolean right = arm == HumanoidArm.RIGHT;
        poseStack.pushPose();
        // The arm model hangs from its pivot along its own +y, so put the pivot one grip behind the hand and turn +y toward the hand.
        poseStack.translate(hand.x - direction.x * PIVOT_TO_GRIP, hand.y - direction.y * PIVOT_TO_GRIP, hand.z - direction.z * PIVOT_TO_GRIP);
        poseStack.mulPose(new Quaternionf().rotationTo(0, 1, 0, direction.x, direction.y, direction.z));
        poseStack.mulPose(Axis.YP.rotationDegrees(ARM_SPIN_DEGREES * (right ? 1 : -1)));
        // The model puts the arm's pivot a few sixteenths off to the side, and its middle a little farther: undo that.
        poseStack.translate((right ? 6 : -6) / 16f, -2 / 16f, 0);
        drawingArms = true;
        try {
            if (right) {
                renderer.renderRightHand(poseStack, buffers, light, player);
            } else {
                renderer.renderLeftHand(poseStack, buffers, light, player);
            }
        } finally {
            drawingArms = false;
        }
        poseStack.popPose();
    }

    /**
     * The turn that makes a model's up the shaft and its -z, which is where the blade reaches, the way out the blade leaves the
     * shaft: the closest direction to the hint that is square to the shaft.
     */
    private static Quaternionf frameOf(Vector3f shaft, Vector3f wayOutHint) {
        Vector3f y = new Vector3f(shaft).normalize();
        Vector3f wayOut = new Vector3f(wayOutHint).sub(new Vector3f(y).mul(wayOutHint.dot(y))).normalize();
        Vector3f z = new Vector3f(wayOut).negate();
        Vector3f x = new Vector3f(y).cross(z);
        return new Quaternionf().setFromNormalized(new Matrix3f(x.x, x.y, x.z, y.x, y.y, y.z, z.x, z.y, z.z));
    }

    /** The same point for a left-handed player, who holds the scythe on the other side of the screen. */
    private static Vector3f mirrored(Vector3f v, float side) {
        return new Vector3f(v.x * side, v.y, v.z);
    }
}
