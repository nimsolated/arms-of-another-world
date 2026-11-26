package io.github.nimsolated.armsofanotherworld.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.nimsolated.armsofanotherworld.classes.ClassWeaponItem;
import io.github.nimsolated.armsofanotherworld.client.AbilityKeys;
import io.github.nimsolated.armsofanotherworld.config.ClientConfig;
import io.github.nimsolated.armsofanotherworld.framework.hud.CooldownText;
import io.github.nimsolated.armsofanotherworld.framework.hud.KeyLabel;
import io.github.nimsolated.armsofanotherworld.framework.hud.RadialSweep;
import io.github.nimsolated.armsofanotherworld.framework.switching.ClassSwitchState.Phase;
import io.github.nimsolated.armsofanotherworld.hud.HudState;
import io.github.nimsolated.armsofanotherworld.hud.HudStore;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * The class HUD: four ability slots to the right of the hotbar with cooldown sweeps and key labels, the ultimate's lock,
 * and the attunement bar. It draws nothing unless a class weapon is held and the server has sent a state.
 */
public final class ClassHudLayer implements LayeredDraw.Layer {

    private static final int SLOT_SIZE = 20;
    private static final int ULTIMATE_SIZE = 26;
    private static final int GAP = 3;
    private static final int BAR_HEIGHT = 5;
    private static final int GAP_FROM_HOTBAR = 10;
    private static final int BOTTOM_MARGIN = 3;
    private static final int TICKS_PER_SECOND = 20;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int GRAY = 0xFF555555;
    private static final int GOLD = 0xFFFFD54A;
    private static final int SWEEP_ALPHA = 170;

    /** Whether the ultimate was ready the last time it was drawn, to play a sound once when it becomes ready. */
    private static boolean ultimateWasReady;
    private static boolean ultimateSeen;

    /** Forgets what was seen, for a new world. */
    public static void reset() {
        ultimateSeen = false;
        ultimateWasReady = false;
    }

    @Override
    public void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        HudState state = HudStore.get();
        if (player == null || minecraft.level == null || state == null || minecraft.options.hideGui
                || !(player.getMainHandItem().getItem() instanceof ClassWeaponItem weapon)) {
            return;
        }
        List<ClassHudSlots.Slot> slots = ClassHudSlots.of(weapon.classId());
        if (slots == null) {
            return;
        }

        long now = minecraft.level.getGameTime();
        boolean inert = state.phase() == Phase.INERT;
        Font font = minecraft.font;

        graphics.pose().pushPose();
        // The slots are placed from the bottom left corner, so scaling grows the HUD up and to the right.
        graphics.pose().translate(graphics.guiWidth() / 2 + 91 + GAP_FROM_HOTBAR, graphics.guiHeight() - BOTTOM_MARGIN, 0);
        float scale = ClientConfig.hudScale();
        graphics.pose().scale(scale, scale, 1.0f);

        int x = 0;
        for (int index = 0; index < slots.size(); index++) {
            ClassHudSlots.Slot slot = slots.get(index);
            int size = slot.ultimate() ? ULTIMATE_SIZE : SLOT_SIZE;
            drawSlot(graphics, font, state, slot, AbilityKeys.BY_SLOT[index].getTranslatedKeyMessage().getString(), x, -size, size, now, inert);
            x += size + GAP;
        }
        int totalWidth = x - GAP;

        if (state.phase() == Phase.ATTUNING && state.phaseTotalTicks() > 0) {
            float progress = 1.0f - Mth.clamp((state.phaseEndsAt() - now) / (float) state.phaseTotalTicks(), 0.0f, 1.0f);
            drawBar(graphics, font, Component.translatable("hud.armsofanotherworld.attuning"), 0, -ULTIMATE_SIZE - 14, totalWidth, progress);
        } else if (inert) {
            long seconds = Math.max(0, (state.phaseEndsAt() - now + TICKS_PER_SECOND - 1) / TICKS_PER_SECOND);
            graphics.drawString(font, Component.translatable("hud.armsofanotherworld.swap_locked", seconds), 0, -ULTIMATE_SIZE - 12, GRAY);
        }
        graphics.pose().popPose();
    }

    private void drawSlot(GuiGraphics graphics, Font font, HudState state, ClassHudSlots.Slot slot, String keyName, int x, int y, int size,
            long now, boolean inert) {
        boolean locked = slot.ultimate() && state.masteryLevel() < state.ultimateUnlockLevel();
        HudState.AbilityCooldown cooldown = state.cooldowns().get(slot.ability());
        long remaining = cooldown == null ? 0 : cooldown.readyAt() - now;
        boolean ready = !locked && !inert && remaining <= 0;
        int right = x + size;
        int bottom = y + size;

        graphics.fill(x - 1, y - 1, right + 1, bottom + 1, 0xCC000000);
        graphics.fill(x, y, right, bottom, inert || locked ? GRAY : slot.color());
        graphics.drawCenteredString(font, slot.initial(), x + size / 2, y + size / 2 - 4, WHITE);

        if (remaining > 0 && cooldown != null) {
            float left = Mth.clamp(remaining / (float) Math.max(1, cooldown.totalTicks()), 0.0f, 1.0f);
            drawSweep(graphics, x, y, size, 1.0f - left);
            graphics.drawCenteredString(font, CooldownText.of(remaining), x + size / 2, y + size / 2 - 4, WHITE);
        }

        if (slot.ultimate()) {
            if (locked) {
                graphics.fill(x, y, right, bottom, 0xCC000000);
                drawPadlock(graphics, x + size / 2, y + size / 2);
            } else if (ready) {
                float pulse = 0.5f + 0.5f * (float) Math.sin(Util.getMillis() / 200.0);
                int alpha = (int) (80 + 175 * pulse);
                drawBorder(graphics, x - 1, y - 1, right + 1, bottom + 1, (alpha << 24) | (GOLD & 0xFFFFFF));
            }
            playSoundWhenItBecomesReady(ready);
        }

        // The label above the slot is the key, or what the ultimate still needs.
        Component label = locked
                ? Component.translatable("hud.armsofanotherworld.mastery_required", state.ultimateUnlockLevel())
                : Component.literal(KeyLabel.shorten(keyName));
        graphics.drawCenteredString(font, label, x + size / 2, y - 10, ready || remaining > 0 ? WHITE : GRAY);
    }

    private static void playSoundWhenItBecomesReady(boolean ready) {
        // The first time it is seen does not count, so joining a world with a ready ultimate is silent.
        if (ultimateSeen && ready && !ultimateWasReady) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_CHIME.value(), 0.7f, 1.0f));
        }
        ultimateSeen = true;
        ultimateWasReady = ready;
    }

    /** A dark fan over the part of the slot that is still cooling down, which shrinks clockwise until it ends at the top. */
    private static void drawSweep(GuiGraphics graphics, int x, int y, int size, float elapsedFraction) {
        List<RadialSweep.Point> points = RadialSweep.wedge(elapsedFraction, 1.0);
        if (points.size() < 3) {
            return;
        }
        Matrix4f matrix = graphics.pose().last().pose();
        RenderSystem.enableBlend();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
        for (RadialSweep.Point point : points) {
            buffer.addVertex(matrix, (float) (x + point.x() * size), (float) (y + point.y() * size), 0.0f).setColor(0, 0, 0, SWEEP_ALPHA);
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        RenderSystem.disableBlend();
    }

    private static void drawPadlock(GuiGraphics graphics, int centerX, int centerY) {
        int color = 0xFFBBBBBB;
        graphics.fill(centerX - 4, centerY - 1, centerX + 4, centerY + 5, color);
        graphics.fill(centerX - 3, centerY - 5, centerX + 3, centerY - 4, color);
        graphics.fill(centerX - 3, centerY - 5, centerX - 2, centerY - 1, color);
        graphics.fill(centerX + 2, centerY - 5, centerX + 3, centerY - 1, color);
    }

    private static void drawBorder(GuiGraphics graphics, int left, int top, int right, int bottom, int color) {
        graphics.fill(left, top, right, top + 1, color);
        graphics.fill(left, bottom - 1, right, bottom, color);
        graphics.fill(left, top, left + 1, bottom, color);
        graphics.fill(right - 1, top, right, bottom, color);
    }

    private static void drawBar(GuiGraphics graphics, Font font, Component label, int x, int y, int width, float progress) {
        graphics.fill(x - 1, y - 1, x + width + 1, y + BAR_HEIGHT + 1, 0xCC000000);
        graphics.fill(x, y, x + (int) (width * progress), y + BAR_HEIGHT, GOLD);
        graphics.drawCenteredString(font, label, x + width / 2, y - 10, WHITE);
    }
}
