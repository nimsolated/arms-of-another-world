package io.github.nimsolated.armsofanotherworld.classes;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** A weapon that gives its holder a class. Its attack button is for attacking, so it never mines or breaks a block. */
public final class ClassWeaponItem extends Item {

    private final ResourceLocation classId;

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
}
