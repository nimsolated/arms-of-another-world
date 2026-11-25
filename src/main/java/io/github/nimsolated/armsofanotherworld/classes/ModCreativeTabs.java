package io.github.nimsolated.armsofanotherworld.classes;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> REGISTER =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ModIdentity.MOD_ID);

    /** Every item the mod registers is a class weapon so far, so the tab simply lists them all. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = REGISTER.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + ModIdentity.MOD_ID))
                    .icon(() -> new ItemStack(ModItems.CRIMSON_REAPER_SCYTHE.get()))
                    .displayItems((parameters, output) ->
                            ModItems.REGISTER.getEntries().forEach(entry -> output.accept(entry.get())))
                    .build());

    private ModCreativeTabs() {
    }
}
