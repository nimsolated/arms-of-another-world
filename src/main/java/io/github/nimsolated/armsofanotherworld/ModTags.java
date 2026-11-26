package io.github.nimsolated.armsofanotherworld;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;

public final class ModTags {

    /** Creatures with no blood to lose, which are immune to bleeding. Data packs can add to it. */
    public static final TagKey<EntityType<?>> BLOODLESS =
            TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "bloodless"));

    private ModTags() {
    }
}
