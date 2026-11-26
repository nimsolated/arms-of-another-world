package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {

    public static final DeferredRegister<EntityType<?>> REGISTER = DeferredRegister.create(Registries.ENTITY_TYPE, ModIdentity.MOD_ID);

    /** A planted flower is kept in the world until it bursts, so it is saved, and it is not something to summon by hand. */
    public static final DeferredHolder<EntityType<?>, EntityType<CrimsonFlowerEntity>> CRIMSON_FLOWER =
            REGISTER.register("crimson_flower", () -> EntityType.Builder.<CrimsonFlowerEntity>of(CrimsonFlowerEntity::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f)
                    .fireImmune()
                    .noSummon()
                    .clientTrackingRange(10)
                    .build("crimson_flower"));

    private ModEntities() {
    }
}
