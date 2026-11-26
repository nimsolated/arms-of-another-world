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
import io.github.nimsolated.armsofanotherworld.framework.hud.HudLayout;
import io.github.nimsolated.armsofanotherworld.framework.hud.HudLayout.Rect;
import io.github.nimsolated.armsofanotherworld.framework.hud.KeyLabel;
import io.github.nimsolated.armsofanotherworld.framework.hud.LabelFit;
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
 * The class HUD: four ability slots to the right of the hotbar, each with its icon, its key label above it and, while it
 * cools down, a darkened icon, a clockwise sweep and the seconds at the bottom. It also draws the ultimate's lock and the
 * attunement bar. Where everything goes comes from {@link HudLayout}, which is tested so that nothing overlaps. It draws
 * nothing unless a class weapon is held and the server has sent a state.
 */
public final class ClassHudLayer implements LayeredDraw.Layer {

    private static final HudLayout LAYOUT = HudLayout.standard();

    private static final int GAP_FROM_HOTBAR = 10;
    private static final int BOTTOM_MARGIN = 3;
    private static final int TICKS_PER_SECOND = 20;
    /** The icon is drawn this far inside its slot, which is what the slot's frame takes. */
    private static final int ICON_INSET = 2;
    private static final int TIMER_STRIP_HEIGHT = 10;
    private static final int BAR_TOP_IN_STATUS = 10;
    private static final int BAR_HEIGHT = 5;
    private static final int FONT_HEIGHT = 8;
    private static final float MIN_TEXT_SCALE = 0.5f;
    private static final float COOLDOWN_BRIGHTNESS = 0.4f;
    private static final float LOCKED_BRIGHTNESS = 0.3f;
    private static final float INERT_BRIGHTNESS = 0.5f;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int LIGHT_GRAY = 0xFFCCCCCC;
    private static final int GRAY = 0xFF888888;
    private static final int GOLD = 0xFFFFD54A;
    private static final int SWEEP_ALPHA = 110;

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
        // The layout is measured from the bottom left corner of the first slot, so scaling grows the HUD up and to the right.
        graphics.pose().translate(graphics.guiWidth() / 2 + 91 + GAP_FROM_HOTBAR, graphics.guiHeight() - BOTTOM_MARGIN, 0);
        float scale = ClientConfig.hudScale();
        graphics.pose().scale(scale, scale, 1.0f);

        for (int index = 0; index < slots.size(); index++) {
            ClassHudSlots.Slot slot = slots.get(index);
            Rect slotRect = LAYOUT.slots().get(index);
            Rect labelRect = LAYOUT.labels().get(index);
            boolean locked = slot.ultimate() && state.masteryLevel() < state.ultimateUnlockLevel();
            HudState.AbilityCooldown cooldown = state.cooldowns().get(slot.ability());
            long remaining = cooldown == null ? 0 : cooldown.readyAt() - now;

            drawSlot(graphics, font, slot, slotRect, cooldown, remaining, locked, inert);
            drawLabel(graphics, font, labelRect, locked
                    ? Component.translatable("hud.armsofanotherworld.mastery_required", state.ultimateUnlockLevel()).getString()
                    : KeyLabel.shorten(AbilityKeys.BY_SLOT[index].getTranslatedKeyMessage().getString()),
                    locked ? LIGHT_GRAY : inert ? GRAY : WHITE);
            if (slot.ultimate()) {
                playSoundWhenItBecomesReady(!locked && !inert && remaining <= 0);
            }
        }

        Rect status = LAYOUT.status();
        if (state.phase() == Phase.ATTUNING && state.phaseTotalTicks() > 0) {
            float progress = 1.0f - Mth.clamp((state.phaseEndsAt() - now) / (float) state.phaseTotalTicks(), 0.0f, 1.0f);
            drawFitted(graphics, font, Component.translatable("hud.armsofanotherworld.attuning").getString(), status.x() + status.width() / 2f,
                    status.y(), status.width(), WHITE);
            graphics.fill(status.x() - 1, status.y() + BAR_TOP_IN_STATUS - 1, status.right() + 1, status.y() + BAR_TOP_IN_STATUS + BAR_HEIGHT + 1, 0xCC000000);
            graphics.fill(status.x(), status.y() + BAR_TOP_IN_STATUS, status.x() + (int) (status.width() * progress),
                    status.y() + BAR_TOP_IN_STATUS + BAR_HEIGHT, GOLD);
        } else if (inert) {
            long seconds = Math.max(0, (state.phaseEndsAt() - now + TICKS_PER_SECOND - 1) / TICKS_PER_SECOND);
            drawFitted(graphics, font, Component.translatable("hud.armsofanotherworld.swap_locked", seconds).getString(),
                    status.x() + status.width() / 2f, status.y() + BAR_TOP_IN_STATUS, status.width(), GRAY);
        }
        graphics.pose().popPose();
    }

    private void drawSlot(GuiGraphics graphics, Font font, ClassHudSlots.Slot slot, Rect slotRect, HudState.AbilityCooldown cooldown,
            long remaining, boolean locked, boolean inert) {
        int iconSize = slotRect.width() - 2 * ICON_INSET;
        int iconX = slotRect.x() + ICON_INSET;
        int iconY = slotRect.y() + ICON_INSET;
        boolean coolingDown = remaining > 0 && cooldown != null;

        graphics.fill(slotRect.x(), slotRect.y(), slotRect.right(), slotRect.bottom(), 0xCC000000);

        // A dark icon says "not usable now": cooling down, locked or swap-locked.
        float brightness = locked ? LOCKED_BRIGHTNESS : inert ? INERT_BRIGHTNESS : coolingDown ? COOLDOWN_BRIGHTNESS : 1.0f;
        graphics.setColor(brightness, brightness, brightness, 1.0f);
        graphics.blit(slot.icon(), iconX, iconY, 0.0f, 0.0f, iconSize, iconSize, iconSize, iconSize);
        graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);

        if (coolingDown) {
            float left = Mth.clamp(remaining / (float) Math.max(1, cooldown.totalTicks()), 0.0f, 1.0f);
            drawSweep(graphics, iconX, iconY, iconSize, 1.0f - left);
            // The seconds sit on a dark strip along the bottom of the icon, centered across it.
            graphics.fill(iconX, iconY + iconSize - TIMER_STRIP_HEIGHT, iconX + iconSize, iconY + iconSize, 0xAA000000);
            drawFitted(graphics, font, CooldownText.of(remaining), iconX + iconSize / 2f,
                    iconY + iconSize - TIMER_STRIP_HEIGHT + (TIMER_STRIP_HEIGHT - FONT_HEIGHT) / 2f, iconSize - 2, WHITE);
        }

        if (slot.ultimate()) {
            if (locked) {
                drawPadlock(graphics, iconX + iconSize / 2, iconY + iconSize / 2);
            } else if (!inert && !coolingDown) {
                float pulse = 0.5f + 0.5f * (float) Math.sin(Util.getMillis() / 200.0);
                int alpha = (int) (80 + 175 * pulse);
                drawBorder(graphics, slotRect, (alpha << 24) | (GOLD & 0xFFFFFF));
            }
        }
    }

    /** The label is drawn shrunk to fit its own column and clipped to it, so it can never reach a neighbor. */
    private void drawLabel(GuiGraphics graphics, Font font, Rect labelRect, String text, int color) {
        graphics.enableScissor(labelRect.x(), labelRect.y(), labelRect.right(), labelRect.bottom());
        drawFitted(graphics, font, text, labelRect.x() + labelRect.width() / 2f, labelRect.y(), labelRect.width(), color, labelRect.height());
        graphics.disableScissor();
    }

    private static void drawFitted(GuiGraphics graphics, Font font, String text, float centerX, float top, float maxWidth, int color) {
        drawFitted(graphics, font, text, centerX, top, maxWidth, color, 0);
    }

    /**
     * Draws a text centered on {@code centerX}, shrunk if it is wider than {@code maxWidth}. With a {@code rowHeight} above
     * 0 the text is also centered vertically in a row of that height that starts at {@code top}.
     */
    private static void drawFitted(GuiGraphics graphics, Font font, String text, float centerX, float top, float maxWidth, int color,
            int rowHeight) {
        if (text.isEmpty()) {
            return;
        }
        int width = font.width(text);
        float scale = (float) LabelFit.scale(width, maxWidth, MIN_TEXT_SCALE);
        float y = rowHeight > 0 ? top + (rowHeight - FONT_HEIGHT * scale) / 2f : top;
        graphics.pose().pushPose();
        graphics.pose().translate(centerX, y, 0);
        graphics.pose().scale(scale, scale, 1.0f);
        graphics.drawString(font, text, -width / 2, 0, color, true);
        graphics.pose().popPose();
    }

    private static void playSoundWhenItBecomesReady(boolean ready) {
        // The first time it is seen does not count, so joining a world with a ready ultimate is silent.
        if (ultimateSeen && ready && !ultimateWasReady) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_CHIME.value(), 0.7f, 1.0f));
        }
        ultimateSeen = true;
        ultimateWasReady = ready;
    }

    /** A dark fan over the part of the icon that is still cooling down, which shrinks clockwise until it ends at the top. */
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
        int color = 0xFFDDDDDD;
        graphics.fill(centerX - 5, centerY - 1, centerX + 5, centerY + 6, color);
        graphics.fill(centerX - 3, centerY - 6, centerX + 3, centerY - 5, color);
        graphics.fill(centerX - 3, centerY - 6, centerX - 2, centerY - 1, color);
        graphics.fill(centerX + 2, centerY - 6, centerX + 3, centerY - 1, color);
    }

    private static void drawBorder(GuiGraphics graphics, Rect rect, int color) {
        graphics.fill(rect.x(), rect.y(), rect.right(), rect.y() + 1, color);
        graphics.fill(rect.x(), rect.bottom() - 1, rect.right(), rect.bottom(), color);
        graphics.fill(rect.x(), rect.y(), rect.x() + 1, rect.bottom(), color);
        graphics.fill(rect.right() - 1, rect.y(), rect.right(), rect.bottom(), color);
    }
}
