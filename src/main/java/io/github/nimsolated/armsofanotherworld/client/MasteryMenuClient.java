package io.github.nimsolated.armsofanotherworld.client;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.hud.HudState;
import io.github.nimsolated.armsofanotherworld.hud.HudStore;
import io.github.nimsolated.armsofanotherworld.mastery.ClassPickBook;
import io.github.nimsolated.armsofanotherworld.mastery.PickBooks;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Opens the mastery menu on its key, for the class the player holds (or the first class when none is held). */
@EventBusSubscriber(modid = ModIdentity.MOD_ID, value = Dist.CLIENT)
public final class MasteryMenuClient {

    private MasteryMenuClient() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        // Presses are always used up, so one from before the game could take it does not open the menu later.
        while (AbilityKeys.MASTERY_MENU.consumeClick()) {
            if (minecraft.player != null && minecraft.screen == null) {
                open(minecraft);
            }
        }
    }

    public static void open(Minecraft minecraft) {
        HudState state = HudStore.get();
        ResourceLocation classId = state != null && state.heldClass().isPresent() ? state.heldClass().get() : ModClasses.ALL.get(0);
        PickBooks.of(classId).ifPresent(book -> minecraft.setScreen(new MasteryScreen(classId, book)));
    }
}
