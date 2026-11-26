package io.github.nimsolated.armsofanotherworld.classes;

import io.github.nimsolated.armsofanotherworld.crimsonreaper.ScytheAnimations;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * A weapon that gives its holder a class. Its attack button is for attacking, so it never mines or breaks a block. It has an
 * animated model, and the server tells it which animation to play for each swing.
 */
public final class ClassWeaponItem extends Item implements GeoItem {

    private final ResourceLocation classId;
    private final AnimatableInstanceCache animations = GeckoLibUtil.createInstanceCache(this);

    public ClassWeaponItem(Properties properties, ResourceLocation classId) {
        super(properties);
        this.classId = classId;
        // Without this the server cannot send an animation to the clients.
        GeoItem.registerSyncedAnimatable(this);
    }

    public ResourceLocation classId() {
        return classId;
    }

    /** Checked by the client before it starts to dig and by the server before it breaks, in every game mode. */
    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        return false;
    }

    /** Nothing plays by itself: every animation is started by the server for a swing, and a swing ends it. */
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AnimationController<ClassWeaponItem> attack = new AnimationController<>(this, ScytheAnimations.CONTROLLER, state -> PlayState.STOP);
        for (String trigger : ScytheAnimations.ALL) {
            String animation = ScytheAnimations.animationName(trigger);
            attack.triggerableAnim(trigger, ScytheAnimations.holdsLastPose(trigger)
                    ? RawAnimation.begin().thenPlayAndHold(animation)
                    : RawAnimation.begin().thenPlay(animation));
        }
        controllers.add(attack);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animations;
    }
}
