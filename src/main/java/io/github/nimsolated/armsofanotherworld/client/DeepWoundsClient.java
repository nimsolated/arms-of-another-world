package io.github.nimsolated.armsofanotherworld.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.DeepWoundsStacks;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ModParticles;
import io.github.nimsolated.armsofanotherworld.hud.DeepWoundsVisualStore;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

/**
 * Shows Deep Wounds on whatever is bleeding: a row of six blood drops over its head, one lit for each stack and the rest dark, a second row of
 * six above it once there are more than six stacks (the Deeper Wounds pick allows twelve), and blood dripping from its body that gets faster
 * with more stacks. What is shown comes from {@link DeepWoundsVisualStore}.
 */
@EventBusSubscriber(modid = ModIdentity.MOD_ID, value = Dist.CLIENT)
public final class DeepWoundsClient {

    private static final ResourceLocation DROP_LIT = ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "textures/effect/deep_wounds_drop_lit.png");
    private static final ResourceLocation DROP_UNLIT = ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "textures/effect/deep_wounds_drop_unlit.png");

    /** How big each drop is and how far apart their middles are, in blocks. */
    private static final float DROP_SIZE = 0.15f;
    private static final float DROP_STEP = 0.17f;
    /** How far above the top of the head the first row floats, and how far above it the second row floats. */
    private static final float ROW_HEIGHT_ABOVE_HEAD = 0.4f;
    private static final float ROW_STEP = 0.2f;
    /** The chance each tick that a drip falls off, for each stack: 6 stacks drip about 4 times a second, and 12 twice as often. */
    private static final float DRIP_CHANCE_PER_STACK = 0.03f;

    private DeepWoundsClient() {
    }

    /** Draws the row after the entity itself, from its own position, so it is where the entity is. */
    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity entity = event.getEntity();
        Minecraft minecraft = Minecraft.getInstance();
        if (entity.level() == null || entity.isInvisible()) {
            return;
        }
        int stacks = DeepWoundsVisualStore.stacks(entity.getId(), entity.level().getGameTime());
        if (stacks > 0) {
            drawDrops(event.getPoseStack(), event.getMultiBufferSource(), minecraft, entity, stacks);
        }
    }

    private static void drawDrops(PoseStack poseStack, MultiBufferSource buffers, Minecraft minecraft, LivingEntity entity, int stacks) {
        poseStack.pushPose();
        poseStack.translate(0.0, entity.getBbHeight() + ROW_HEIGHT_ABOVE_HEAD, 0.0);
        // Turn the row to face the camera, as a name tag does.
        poseStack.mulPose(minecraft.gameRenderer.getMainCamera().rotation());
        PoseStack.Pose pose = poseStack.last();
        float half = DROP_SIZE / 2;
        // The first row is always drawn, and the second above it only when there are more stacks than it holds.
        int rows = stacks > DeepWoundsStacks.DROPS_PER_ROW ? 2 : 1;
        for (int row = 0; row < rows; row++) {
            float middleY = row * ROW_STEP;
            for (int column = 0; column < DeepWoundsStacks.DROPS_PER_ROW; column++) {
                int drop = row * DeepWoundsStacks.DROPS_PER_ROW + column;
                float middleX = (column - (DeepWoundsStacks.DROPS_PER_ROW - 1) / 2.0f) * DROP_STEP;
                VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(drop < stacks ? DROP_LIT : DROP_UNLIT));
                vertex(consumer, pose, middleX - half, middleY - half, 0, 1);
                vertex(consumer, pose, middleX + half, middleY - half, 1, 1);
                vertex(consumer, pose, middleX + half, middleY + half, 1, 0);
                vertex(consumer, pose, middleX - half, middleY + half, 0, 0);
            }
        }
        poseStack.popPose();
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float u, float v) {
        consumer.addVertex(pose, x, y, 0.0f).setColor(255, 255, 255, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0.0f, 1.0f, 0.0f);
    }

    /** Forgets what has run out or is gone, and lets the bleeding entities drip. */
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || DeepWoundsVisualStore.entries().isEmpty()) {
            return;
        }
        long now = level.getGameTime();
        DeepWoundsVisualStore.prune(now, id -> level.getEntity(id) instanceof LivingEntity living && living.isAlive());
        for (Map.Entry<Integer, DeepWoundsVisualStore.Entry> entry : DeepWoundsVisualStore.entries().entrySet()) {
            Entity entity = level.getEntity(entry.getKey());
            if (entity != null && level.random.nextFloat() < entry.getValue().stacks() * DRIP_CHANCE_PER_STACK) {
                level.addParticle(ModParticles.BLOOD_DRIP.get(),
                        entity.getX() + (level.random.nextFloat() - 0.5) * entity.getBbWidth(),
                        entity.getY() + level.random.nextFloat() * entity.getBbHeight() * 0.9,
                        entity.getZ() + (level.random.nextFloat() - 0.5) * entity.getBbWidth(), 0.0, 0.0, 0.0);
            }
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        DeepWoundsVisualStore.clear();
    }
}
