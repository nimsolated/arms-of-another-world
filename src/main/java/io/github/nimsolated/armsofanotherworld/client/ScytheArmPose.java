package io.github.nimsolated.armsofanotherworld.client;

import io.github.nimsolated.armsofanotherworld.crimsonreaper.ScytheArms;
import io.github.nimsolated.armsofanotherworld.hud.ScytheSwingStore;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.fml.common.asm.enumextension.EnumProxy;
import net.neoforged.neoforge.client.IArmPoseTransformer;

/**
 * The arm pose of a player holding the scythe in two hands, which is a new entry of the model's pose list (declared in
 * {@code META-INF/enumextensions.json}, which points at {@link #PROXY} for its two parameters). The pose is given to the arm that
 * holds the scythe, and it also sets the other arm and the torso, which vanilla poses first when a pose is two-handed.
 */
public final class ScytheArmPose {

    /** Two-handed, so the other hand's item is not drawn in the pose. The enum entry is made from these two parameters. */
    public static final EnumProxy<HumanoidModel.ArmPose> PROXY = new EnumProxy<>(HumanoidModel.ArmPose.class, true, (IArmPoseTransformer) ScytheArmPose::apply);

    private ScytheArmPose() {
    }

    private static void apply(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm) {
        if (ScytheFirstPerson.drawingArms) {
            // The arms of the first person view are placed by that class, so they are left hanging here.
            place(model.rightArm, ScytheArms.RIGHT_SHOULDER, new ScytheArms.Angles(0, 0, 0));
            place(model.leftArm, ScytheArms.LEFT_SHOULDER, new ScytheArms.Angles(0, 0, 0));
            model.body.yRot = 0;
            return;
        }
        double gameTicks = entity.level().getGameTime() + Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
        ScytheArms.Pose pose = ScytheArms.pose(ScytheSwingStore.params(entity.getId(), gameTicks));
        // The pose is made for a right-handed player; a left-handed one gets the mirror image.
        if (arm == HumanoidArm.LEFT) {
            pose = pose.mirrored();
        }
        place(model.rightArm, pose.rightShoulder(), pose.right());
        place(model.leftArm, pose.leftShoulder(), pose.left());
        model.body.yRot = (float) pose.bodyYaw();
    }

    private static void place(ModelPart arm, ScytheArms.Vec shoulder, ScytheArms.Angles angles) {
        arm.x = (float) shoulder.x();
        arm.y = (float) shoulder.y();
        arm.z = (float) shoulder.z();
        arm.xRot = (float) angles.xRot();
        arm.yRot = (float) angles.yRot();
        arm.zRot = (float) angles.zRot();
    }
}
