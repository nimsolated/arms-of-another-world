package io.github.nimsolated.armsofanotherworld.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.nimsolated.armsofanotherworld.ModIdentity;
import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

/** The four rebindable ability keys. Slot 4 is the ultimate. */
@EventBusSubscriber(modid = ModIdentity.MOD_ID, value = Dist.CLIENT)
public final class AbilityKeys {

    private static final String CATEGORY = "key.categories." + ModIdentity.MOD_ID;

    public static final KeyMapping ABILITY_1 = mouseKey("ability_1", GLFW.GLFW_MOUSE_BUTTON_RIGHT);
    public static final KeyMapping ABILITY_2 = keyboardKey("ability_2", GLFW.GLFW_KEY_LEFT_SHIFT);
    public static final KeyMapping ABILITY_3 = keyboardKey("ability_3", GLFW.GLFW_KEY_E);
    public static final KeyMapping ABILITY_4 = keyboardKey("ability_4", GLFW.GLFW_KEY_R);

    /** Opens the inventory while ability 3 has taken the inventory key, so G by default (Tab is the player list's). */
    public static final KeyMapping OPEN_INVENTORY = keyboardKey("open_inventory", GLFW.GLFW_KEY_G);

    /** Opens the menu where the mastery picks are seen and made. */
    public static final KeyMapping MASTERY_MENU = keyboardKey("mastery_menu", GLFW.GLFW_KEY_M);

    /**
     * Held to inspect the HUD: the cursor is free and a tooltip shows what is under it. It is read from the physical key or button
     * each tick ({@link InspectClient}), because a key mapping is not told about presses while a screen is open.
     */
    public static final KeyMapping INSPECT = keyboardKey("inspect", GLFW.GLFW_KEY_LEFT_ALT);

    /** In slot order, so a key's index plus one is the slot the server is told about. */
    public static final KeyMapping[] BY_SLOT = {ABILITY_1, ABILITY_2, ABILITY_3, ABILITY_4};

    private AbilityKeys() {
    }

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        for (KeyMapping key : BY_SLOT) {
            event.register(key);
        }
        event.register(OPEN_INVENTORY);
        event.register(MASTERY_MENU);
        event.register(INSPECT);
    }

    private static KeyMapping keyboardKey(String name, int glfwKey) {
        return new KeyMapping("key." + ModIdentity.MOD_ID + "." + name, KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, glfwKey, CATEGORY);
    }

    private static KeyMapping mouseKey(String name, int glfwButton) {
        return new KeyMapping("key." + ModIdentity.MOD_ID + "." + name, KeyConflictContext.IN_GAME, InputConstants.Type.MOUSE, glfwButton, CATEGORY);
    }
}
