package io.github.nimsolated.armsofanotherworld.classes;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * A weapon that gives its holder a class. Its attack button is for attacking, so it never mines or breaks a block. GeckoLib draws
 * its model; the way it is held and swung is done by the player's arms (see ScytheArms), not by animations of the model.
 */
public final class ClassWeaponItem extends Item implements GeoItem {

    private final ResourceLocation classId;
    private final AnimatableInstanceCache animations = GeckoLibUtil.createInstanceCache(this);

    public ClassWeaponItem(Properties properties, ResourceLocation classId) {
        super(properties);
        this.classId = classId;
    }

    public ResourceLocation classId() {
        return classId;
    }

    /** Checked by the client before it starts to dig and by the server before it breaks, in every game mode. */
    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        return false;
    }

    /** The model has no animations of its own, so there is nothing to register. */
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animations;
    }
}
