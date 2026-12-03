package io.github.nimsolated.armsofanotherworld.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ClassWeaponItem;
import javax.annotation.Nullable;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec2;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.lwjgl.glfw.GLFW;

/**
 * Opens the {@link InspectScreen} while the inspect key is held with a class weapon in hand, and closes it when the key is let go. The key
 * is read from the keyboard or mouse itself each tick, since an open screen takes the presses a key mapping would see. A press opens it
 * once: closing it with Escape while still holding does not open it again, and it never opens while the GUI is hidden. Opening a screen
 * frees the cursor and lets go of every key, and closing it takes the cursor back and presses the keys still held again.
 */
@EventBusSubscriber(modid = ModIdentity.MOD_ID, value = Dist.CLIENT)
public final class InspectClient {

    private static boolean wasHeld;
    // Test seams for the client test run, which has no hand on the keyboard or the mouse.
    private static boolean heldForTest;
    @Nullable
    private static Vec2 parkedPointer;

    private InspectClient() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        boolean held = heldForTest || isPhysicallyDown(minecraft, AbilityKeys.INSPECT);
        boolean pressed = held && !wasHeld;
        wasHeld = held;
        if (minecraft.screen instanceof InspectScreen) {
            if (!held || minecraft.options.hideGui) {
                minecraft.setScreen(null);
            }
            return;
        }
        if (pressed && minecraft.screen == null && minecraft.player != null && !minecraft.options.hideGui
                && minecraft.player.getMainHandItem().getItem() instanceof ClassWeaponItem) {
            minecraft.setScreen(new InspectScreen());
        }
    }

    // shortcut: a modifier on the binding (Ctrl + Alt) is not checked, only its key; check KeyMapping.getKeyModifier() if anyone binds one.
    private static boolean isPhysicallyDown(Minecraft minecraft, KeyMapping mapping) {
        InputConstants.Key key = mapping.getKey();
        if (key.getValue() < 0) {
            return false;
        }
        long window = minecraft.getWindow().getWindow();
        return switch (key.getType()) {
            case KEYSYM -> InputConstants.isKeyDown(window, key.getValue());
            case MOUSE -> GLFW.glfwGetMouseButton(window, key.getValue()) == GLFW.GLFW_PRESS;
            case SCANCODE -> false;
        };
    }

    /** Holds the key for the client test run, as a hand on the keyboard would. */
    public static void holdForTest(boolean held) {
        heldForTest = held;
    }

    /** Puts the pointer at a point of the screen in GUI pixels for the client test run, or gives it back to the mouse with null. */
    public static void parkPointerForTest(@Nullable Vec2 pointer) {
        parkedPointer = pointer;
    }

    @Nullable
    static Vec2 parkedPointer() {
        return parkedPointer;
    }
}
