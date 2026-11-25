package io.github.nimsolated.armsofanotherworld.classes;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {

    public static final DeferredRegister.Items REGISTER = DeferredRegister.createItems(ModIdentity.MOD_ID);

    /** One per stack, with no durability: a class weapon is never used up. */
    public static final DeferredItem<ClassWeaponItem> CRIMSON_REAPER_SCYTHE = REGISTER.registerItem(
            "crimson_reaper_scythe",
            properties -> new ClassWeaponItem(properties, ModClasses.CRIMSON_REAPER),
            new Item.Properties().stacksTo(1));

    private ModItems() {
    }
}
