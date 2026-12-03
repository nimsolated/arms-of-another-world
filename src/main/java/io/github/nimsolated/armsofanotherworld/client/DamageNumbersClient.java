package io.github.nimsolated.armsofanotherworld.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.config.ClientConfig;
import io.github.nimsolated.armsofanotherworld.framework.hud.DamageNumberMotion;
import io.github.nimsolated.armsofanotherworld.hud.DamageNumberStore;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Draws the floating damage numbers in the world, turned to face the camera, and forgets them when their life is over. */
@EventBusSubscriber(modid = ModIdentity.MOD_ID, value = Dist.CLIENT)
public final class DamageNumbersClient {

    /** The size of the text in blocks per font pixel, like a name tag. */
    private static final float BASE_SCALE = 0.03f;
    /** Farther away a number is drawn larger, up to this many times, so that it stays readable. */
    private static final float MAX_DISTANCE_SCALE = 4.0f;
    private static final float DISTANCE_FOR_NORMAL_SIZE = 6.0f;
    /** A critical hit's number is this many times bigger, so a crit stands out in a crowd of numbers. */
    private static final float CRITICAL_SCALE = 1.5f;
    /** A critical number flashes this white-gold as it pops in, then turns into its damage type's colour. */
    private static final int CRITICAL_FLASH_RGB = 0xFFF2B0;
    /** An alpha of 3 or less is treated by the font as fully opaque, so a fading number never goes below this. */
    private static final int MIN_VISIBLE_ALPHA = 4;

    private DamageNumbersClient() {
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && DamageNumberStore.size() > 0) {
            DamageNumberStore.prune(minecraft.level.getGameTime());
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || minecraft.level == null || DamageNumberStore.size() == 0
                || !ClientConfig.damageNumbersEnabled()) {
            return;
        }
        Camera camera = event.getCamera();
        Vec3 eye = camera.getPosition();
        Font font = minecraft.font;
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        double now = minecraft.level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(true);
        // Anything else still waiting is drawn now with its own depth state, so only the numbers are drawn with the test off below.
        buffers.endBatch();

        for (DamageNumberStore.Number number : DamageNumberStore.numbers()) {
            double age = now - number.spawnedAt();
            if (DamageNumberMotion.expired(age)) {
                continue;
            }
            double x = number.x() + number.offsetX();
            double y = number.y() + DamageNumberMotion.rise(age);
            double z = number.z() + number.offsetZ();
            double distance = Math.sqrt((x - eye.x) * (x - eye.x) + (y - eye.y) * (y - eye.y) + (z - eye.z) * (z - eye.z));
            float pop = number.critical() ? (float) DamageNumberMotion.criticalPop(age) : 1f;
            float scale = BASE_SCALE * (float) Math.clamp(distance / DISTANCE_FOR_NORMAL_SIZE, 1.0, MAX_DISTANCE_SCALE)
                    * (number.critical() ? CRITICAL_SCALE * pop : 1f);
            // The pop grows upwards from where the bottom of the settled number is, so it never sinks into the target's head.
            float top = font.lineHeight * (0.5f / pop - 1f);
            int alpha = Math.max(MIN_VISIBLE_ALPHA, (int) Math.round(255 * DamageNumberMotion.alpha(age)));
            int rgb = number.critical() ? DamageNumberMotion.mix(number.rgb(), CRITICAL_FLASH_RGB, DamageNumberMotion.criticalFlash(age)) : number.rgb();

            pose.pushPose();
            pose.translate(x - eye.x, y - eye.y, z - eye.z);
            pose.mulPose(camera.rotation());
            // Like a name tag: only y is flipped. Mirroring x as well turns every glyph away from the camera, and the
            // see-through text type culls back faces, so nothing would be drawn.
            pose.scale(scale, -scale, scale);
            if (number.critical()) {
                Component bold = Component.literal(number.text()).withStyle(ChatFormatting.BOLD);
                font.drawInBatch(bold, -font.width(bold) / 2f, top, (alpha << 24) | rgb, true,
                        pose.last().pose(), buffers, Font.DisplayMode.SEE_THROUGH, 0, LightTexture.FULL_BRIGHT);
            } else {
                font.drawInBatch(number.text(), -font.width(number.text()) / 2f, top, (alpha << 24) | rgb, true,
                        pose.last().pose(), buffers, Font.DisplayMode.SEE_THROUGH, 0, LightTexture.FULL_BRIGHT);
            }
            pose.popPose();
        }
        // The see-through text type only skips turning the depth test on, and the particles drawn just before leave it on, so
        // without this a number is hidden by any face in front of it, like the pumpkin of the snow golem it hit.
        RenderSystem.disableDepthTest();
        buffers.endBatch();
        RenderSystem.enableDepthTest();
    }
}
