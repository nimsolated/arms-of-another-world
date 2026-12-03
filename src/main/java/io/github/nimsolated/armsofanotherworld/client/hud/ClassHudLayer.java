package io.github.nimsolated.armsofanotherworld.client.hud;

import io.github.nimsolated.armsofanotherworld.classes.ClassWeaponItem;
import io.github.nimsolated.armsofanotherworld.client.AbilityKeys;
import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.config.ClientConfig;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperCombat;
import io.github.nimsolated.armsofanotherworld.framework.hud.ComboDisplay;
import io.github.nimsolated.armsofanotherworld.framework.hud.CooldownText;
import io.github.nimsolated.armsofanotherworld.stats.DamageNumberKind;
import io.github.nimsolated.armsofanotherworld.framework.hud.HudFit;
import io.github.nimsolated.armsofanotherworld.framework.hud.HudLayout;
import io.github.nimsolated.armsofanotherworld.framework.hud.HudLayout.Rect;
import io.github.nimsolated.armsofanotherworld.framework.hud.KeyLabel;
import io.github.nimsolated.armsofanotherworld.framework.hud.LabelFit;
import io.github.nimsolated.armsofanotherworld.framework.hud.RadialSweep;
import io.github.nimsolated.armsofanotherworld.framework.hud.StackDisplay;
import io.github.nimsolated.armsofanotherworld.framework.mastery.MasteryProgress;
import io.github.nimsolated.armsofanotherworld.framework.switching.ClassSwitchState.Phase;
import io.github.nimsolated.armsofanotherworld.hud.ComboHudStore;
import io.github.nimsolated.armsofanotherworld.hud.DeepWoundsHudStore;
import io.github.nimsolated.armsofanotherworld.hud.HudState;
import io.github.nimsolated.armsofanotherworld.hud.HudStore;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import java.util.stream.Collectors;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec2;
import net.neoforged.neoforge.client.settings.KeyModifier;

/**
 * The class HUD: slots to the right of the hotbar, left to right the passive, three abilities and the ultimate, each with
 * its icon at the icon's own size and its label above it. An ability that cools down gets a darkened icon, a clockwise
 * sweep and the seconds at the bottom. The passive shows how many Deep Wounds stacks the target has. It also draws the
 * ultimate's lock and the attunement bar. Where everything goes comes from {@link HudLayout}, which is tested so that
 * nothing overlaps. It draws nothing unless a class weapon is held and the server has sent a state.
 */
public final class ClassHudLayer implements LayeredDraw.Layer {

    private static final HudLayout LAYOUT = HudLayout.standard();

    private static final int GAP_FROM_HOTBAR = 10;
    /** Space kept free under the footer, at the bottom edge of the screen. */
    private static final int BOTTOM_MARGIN = 2;
    /** Room kept free at the right edge of the screen. */
    private static final int RIGHT_MARGIN = 2;
    /** Every icon is this many pixels square, and is drawn at that size. */
    private static final int ICON_SIZE = 32;
    private static final int TIMER_STRIP_HEIGHT = 10;
    private static final int BAR_TOP_IN_STATUS = 10;
    private static final int BAR_HEIGHT = 5;
    private static final int FONT_HEIGHT = 8;
    private static final float MIN_TEXT_SCALE = 0.5f;
    private static final float COOLDOWN_BRIGHTNESS = 0.4f;
    private static final float LOCKED_BRIGHTNESS = 0.3f;
    private static final float NO_STACKS_BRIGHTNESS = 0.45f;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int LIGHT_GRAY = 0xFFCCCCCC;
    private static final int GOLD = 0xFFFFD54A;
    /** The color of Weapon Power (and Weapon Damage), from the one place that says what it is. */
    private static final int WEAPON_POWER = 0xFF000000 | DamageNumberKind.WEAPON.rgb();
    /** The color of Otherworldly Power (and Otherworldly Damage), from the one place that says what it is. */
    private static final int OTHERWORLDLY_POWER = 0xFF000000 | DamageNumberKind.OTHERWORLDLY.rgb();
    private static final int DARK_GOLD = 0xFF8A6A1F;
    private static final int SWEEP_ALPHA = 110;
    private static final int COMBO_LABEL_WIDTH = 50;
    private static final int PIP_SIZE = 8;
    private static final int PIP_GAP = 3;
    /** The effect icons (the Crimson Pact's, the Crimson Flower's resistance) are 16 by 16 textures of their own, drawn at that size. */
    private static final int BUFF_ICON_SIZE = 16;
    /** A second effect that runs at the same time is drawn on a row of its own this far above the first. */
    private static final int BUFF_ROW_GAP = 3;
    private static final int LEVEL_TEXT_WIDTH = 30;
    private static final int XP_BAR_HEIGHT = 4;
    private static final int XP_COLOR = 0xFFD6546C;
    private static final int UNLIT_PIP = 0xFF444444;
    private static final ResourceLocation PACT_ICON = ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "textures/gui/effect/crimson_pact.png");
    private static final ResourceLocation FLOWER_GUARD_ICON = ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "textures/gui/effect/crimson_flower_guard.png");

    /** Whether the ultimate was ready the last time it was drawn, to play a sound once when it becomes ready. */
    private static boolean ultimateWasReady;
    private static boolean ultimateSeen;

    // Where the slots were drawn last, so the inspect screen drawn over them can find the one under the cursor. Null while nothing is drawn.
    @Nullable
    private static List<ClassHudSlots.Slot> drawnSlots;
    private static float drawnOriginX;
    private static float drawnOriginY;
    private static float drawnScale = 1.0f;

    /** Forgets what was seen, for a new world. */
    public static void reset() {
        ultimateSeen = false;
        ultimateWasReady = false;
        drawnSlots = null;
    }

    /** The slot drawn under a point of the screen, in GUI pixels, or null for none. */
    @Nullable
    public static ClassHudSlots.Slot slotAt(double guiX, double guiY) {
        List<ClassHudSlots.Slot> slots = drawnSlots;
        if (slots == null) {
            return null;
        }
        double x = (guiX - drawnOriginX) / drawnScale;
        double y = (guiY - drawnOriginY) / drawnScale;
        for (int index = 0; index < slots.size(); index++) {
            if (LAYOUT.slots().get(index).contains(x, y)) {
                return slots.get(index);
            }
        }
        return null;
    }

    /** The middle of the slot at this place from the left as it was drawn last, in GUI pixels, or null while none is drawn there. */
    @Nullable
    public static Vec2 slotCenter(int index) {
        List<ClassHudSlots.Slot> slots = drawnSlots;
        if (slots == null || index < 0 || index >= slots.size()) {
            return null;
        }
        Rect slot = LAYOUT.slots().get(index);
        return new Vec2(drawnOriginX + (slot.x() + slot.width() / 2f) * drawnScale, drawnOriginY + (slot.y() + slot.height() / 2f) * drawnScale);
    }

    @Override
    public void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        HudState state = HudStore.get();
        drawnSlots = null;
        if (player == null || minecraft.level == null || state == null || minecraft.options.hideGui
                || !(player.getMainHandItem().getItem() instanceof ClassWeaponItem weapon)) {
            return;
        }
        List<ClassHudSlots.Slot> slots = ClassHudSlots.of(weapon.classId());
        if (slots == null) {
            return;
        }

        long now = minecraft.level.getGameTime();
        Font font = minecraft.font;

        int originX = graphics.guiWidth() / 2 + 91 + GAP_FROM_HOTBAR;
        // The player's scale, made smaller if the HUD would not fit in the room to the right of the hotbar.
        float scale = (float) HudFit.scale(ClientConfig.hudScale(), graphics.guiWidth() - originX - RIGHT_MARGIN, LAYOUT.totalWidth());

        int originY = graphics.guiHeight() - BOTTOM_MARGIN - LAYOUT.footer().bottom();
        drawnSlots = slots;
        drawnOriginX = originX;
        drawnOriginY = originY;
        drawnScale = scale;

        graphics.pose().pushPose();
        // The layout is measured from the bottom left corner of the first slot, so scaling grows the HUD up and to the right.
        graphics.pose().translate(originX, originY, 0);
        graphics.pose().scale(scale, scale, 1.0f);

        Optional<StackDisplay.Entry> stacks = chooseStacks(minecraft, now);
        for (int index = 0; index < slots.size(); index++) {
            ClassHudSlots.Slot slot = slots.get(index);
            Rect slotRect = LAYOUT.slots().get(index);
            Rect labelRect = LAYOUT.labels().get(index);
            boolean ultimate = slot.kind() == ClassHudSlots.Kind.ULTIMATE;
            int unlockLevel = slot.keyIndex() >= 0 && slot.keyIndex() < state.unlockLevels().size() ? state.unlockLevels().get(slot.keyIndex()) : 0;
            boolean locked = slot.kind() != ClassHudSlots.Kind.PASSIVE && state.masteryLevel() < unlockLevel;
            HudState.AbilityCooldown cooldown = state.cooldowns().get(slot.id());
            long remaining = cooldown == null ? 0 : cooldown.readyAt() - now;

            drawSlot(graphics, font, slot, slotRect, cooldown, remaining, locked, stacks);

            String label;
            int labelColor = WHITE;
            if (slot.kind() == ClassHudSlots.Kind.PASSIVE) {
                label = Component.translatable("hud.armsofanotherworld.passive").getString();
            } else if (locked) {
                label = Component.translatable("hud.armsofanotherworld.mastery_required", unlockLevel).getString();
                labelColor = LIGHT_GRAY;
            } else {
                KeyMapping key = AbilityKeys.BY_SLOT[slot.keyIndex()];
                // A binding with a modifier ("Ctrl + E") is more than its key, so only its shown name can say it.
                String keyId = key.getKeyModifier() == KeyModifier.NONE ? key.getKey().getName() : null;
                label = KeyLabel.shorten(keyId, key.getTranslatedKeyMessage().getString());
            }
            drawFitted(graphics, font, label, labelRect.x() + labelRect.width() / 2f, labelRect.y(), labelRect.width(), labelColor, labelRect.height());

            if (ultimate) {
                playSoundWhenItBecomesReady(!locked && remaining <= 0);
            }
        }

        Rect status = LAYOUT.status();
        if (state.phase() == Phase.ATTUNING && state.phaseTotalTicks() > 0) {
            float progress = 1.0f - Mth.clamp((state.phaseEndsAt() - now) / (float) state.phaseTotalTicks(), 0.0f, 1.0f);
            drawFitted(graphics, font, Component.translatable("hud.armsofanotherworld.attuning").getString(), status.x() + status.width() / 2f,
                    status.y(), status.width(), WHITE, 0);
            graphics.fill(status.x() - 1, status.y() + BAR_TOP_IN_STATUS - 1, status.right() + 1, status.y() + BAR_TOP_IN_STATUS + BAR_HEIGHT + 1, 0xCC000000);
            graphics.fill(status.x(), status.y() + BAR_TOP_IN_STATUS, status.x() + (int) (status.width() * progress),
                    status.y() + BAR_TOP_IN_STATUS + BAR_HEIGHT, GOLD);
        } else {
            // No ability can be used while attuning, so this row is free for these two the rest of the time.
            List<Rect> halves = LAYOUT.statusHalves(HudLayout.STATUS_HALVES_GAP);
            drawCombo(graphics, font, halves.get(0), now);
            drawBuffs(graphics, font, halves.get(1), state, now);
        }
        drawFooter(graphics, font, LAYOUT.footer(), state);
        graphics.pose().popPose();
    }

    /** Three pips and a label, lit for each hit of the string done so far, and nothing at all while no combo is running. */
    private static void drawCombo(GuiGraphics graphics, Font font, Rect area, long now) {
        int lit = ComboDisplay.litPips(ComboHudStore.hitNumber(), ReaperCombat.HITS_IN_STRING, ComboHudStore.endsAt(), now);
        if (lit == 0) {
            return;
        }
        drawFitted(graphics, font, Component.translatable("hud.armsofanotherworld.combo").getString(), area.x() + COMBO_LABEL_WIDTH / 2f,
                area.y(), COMBO_LABEL_WIDTH, WHITE, area.height());
        int top = area.y() + (area.height() - PIP_SIZE) / 2;
        for (int pip = 0; pip < ReaperCombat.HITS_IN_STRING; pip++) {
            int left = area.x() + COMBO_LABEL_WIDTH + 4 + pip * (PIP_SIZE + PIP_GAP);
            graphics.fill(left - 1, top - 1, left + PIP_SIZE + 1, top + PIP_SIZE + 1, 0xCC000000);
            graphics.fill(left, top, left + PIP_SIZE, top + PIP_SIZE, pip < lit ? GOLD : UNLIT_PIP);
        }
    }

    /**
     * The effects that are running, each with its own small icon, what it gives and the seconds left: the Crimson Pact's power, and the resistance from the
     * player's own Crimson Flower burst (level 10). The first takes the right half of the status row, and one more is drawn on a row above it.
     */
    private static void drawBuffs(GuiGraphics graphics, Font font, Rect area, HudState state, long now) {
        long pactLeft = state.pactEndsAt() - now;
        if (state.pactEndsAt() != 0 && pactLeft > 0) {
            // The power bonus is written in the color of the power it gives (Otherworldly Power, or Weapon Power with the Pact of the Blade pick).
            String powerKey = state.pactWeaponPower() ? "hud.armsofanotherworld.pact_weapon_power" : "hud.armsofanotherworld.pact_power";
            drawBuff(graphics, font, area, PACT_ICON, List.of(new TextPart(Component.translatable(powerKey, state.pactPower()).getString(),
                    state.pactWeaponPower() ? WEAPON_POWER : OTHERWORLDLY_POWER), new TextPart("  " + CooldownText.of(pactLeft), GOLD)));
            area = new Rect(area.x(), area.y() - area.height() - BUFF_ROW_GAP, area.width(), area.height());
        }
        long guardLeft = state.guardEndsAt() - now;
        if (state.guardEndsAt() != 0 && guardLeft > 0) {
            // Each resistance in the color of the damage it stands against.
            drawBuff(graphics, font, area, FLOWER_GUARD_ICON, List.of(
                    new TextPart(Component.translatable("hud.armsofanotherworld.flower_guard_weapon_resistance", state.guardResistance()).getString(), WEAPON_POWER),
                    new TextPart(" " + Component.translatable("hud.armsofanotherworld.flower_guard_otherworldly_resistance", state.guardResistance()).getString(), OTHERWORLDLY_POWER),
                    new TextPart("  " + CooldownText.of(guardLeft), GOLD)));
        }
    }

    /** One effect: its icon at the left of the area, and its text fitted into the rest, the time left in gold. */
    private static void drawBuff(GuiGraphics graphics, Font font, Rect area, ResourceLocation icon, List<TextPart> text) {
        int iconTop = area.y() + (area.height() - BUFF_ICON_SIZE) / 2;
        graphics.blit(icon, area.x(), iconTop, 0.0f, 0.0f, BUFF_ICON_SIZE, BUFF_ICON_SIZE, BUFF_ICON_SIZE, BUFF_ICON_SIZE);
        int textWidth = area.width() - BUFF_ICON_SIZE - 3;
        drawFitted(graphics, font, text, area.x() + BUFF_ICON_SIZE + 3 + textWidth / 2f, area.y(), textWidth, area.height());
    }

    /** The mastery bar across the HUD, and the level at its right end, or "Max" at the top. */
    private static void drawFooter(GuiGraphics graphics, Font font, Rect footer, HudState state) {
        int barWidth = footer.width() - LEVEL_TEXT_WIDTH - 4;
        int barTop = footer.y() + (footer.height() - XP_BAR_HEIGHT) / 2;
        graphics.fill(footer.x() - 1, barTop - 1, footer.x() + barWidth + 1, barTop + XP_BAR_HEIGHT + 1, 0xCC000000);
        graphics.fill(footer.x(), barTop, footer.x() + barWidth * state.xpPermille() / MasteryProgress.FULL, barTop + XP_BAR_HEIGHT, XP_COLOR);
        String level = state.xpPermille() >= MasteryProgress.FULL
                ? Component.translatable("hud.armsofanotherworld.level_max").getString()
                : Component.translatable("hud.armsofanotherworld.level", state.masteryLevel()).getString();
        drawFitted(graphics, font, level, footer.right() - LEVEL_TEXT_WIDTH / 2f, footer.y(), LEVEL_TEXT_WIDTH, WHITE, footer.height());
    }

    /** The target whose Deep Wounds the passive slot shows: the one under the crosshair, or else the one hit last. */
    public static Optional<StackDisplay.Entry> chooseStacks(Minecraft minecraft, long now) {
        // A target that died or left the world has nothing left to show, whatever time its stacks had left.
        DeepWoundsHudStore.prune(id -> {
            Entity entity = minecraft.level.getEntity(id);
            return entity != null && entity.isAlive();
        });
        Entity aimedAt = minecraft.crosshairPickEntity;
        return StackDisplay.choose(DeepWoundsHudStore.entries(), aimedAt == null ? null : aimedAt.getId(), now);
    }

    private void drawSlot(GuiGraphics graphics, Font font, ClassHudSlots.Slot slot, Rect slotRect, HudState.AbilityCooldown cooldown,
            long remaining, boolean locked, Optional<StackDisplay.Entry> stacks) {
        boolean passive = slot.kind() == ClassHudSlots.Kind.PASSIVE;
        boolean ultimate = slot.kind() == ClassHudSlots.Kind.ULTIMATE;
        // The icon has its own frame, and a slot that is larger than the icon keeps it in the middle.
        int iconX = slotRect.x() + (slotRect.width() - ICON_SIZE) / 2;
        int iconY = slotRect.y() + (slotRect.height() - ICON_SIZE) / 2;
        boolean coolingDown = !passive && remaining > 0 && cooldown != null;

        // A dark backing, one pixel wider than the icon, or the whole slot for the larger ultimate with a gold edge.
        if (ultimate) {
            graphics.fill(slotRect.x(), slotRect.y(), slotRect.right(), slotRect.bottom(), 0xCC000000);
            drawBorder(graphics, slotRect, DARK_GOLD);
        } else {
            graphics.fill(iconX - 1, iconY - 1, iconX + ICON_SIZE + 1, iconY + ICON_SIZE + 1, 0xCC000000);
        }

        // A dark icon says "not usable now": cooling down, locked, or a passive with nothing to show.
        float brightness = locked ? LOCKED_BRIGHTNESS
                : passive ? (stacks.isPresent() ? 1.0f : NO_STACKS_BRIGHTNESS) : coolingDown ? COOLDOWN_BRIGHTNESS : 1.0f;
        graphics.setColor(brightness, brightness, brightness, 1.0f);
        graphics.blit(slot.icon(), iconX, iconY, 0.0f, 0.0f, ICON_SIZE, ICON_SIZE, ICON_SIZE, ICON_SIZE);
        graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);

        if (coolingDown) {
            float left = Mth.clamp(remaining / (float) Math.max(1, cooldown.totalTicks()), 0.0f, 1.0f);
            drawSweep(graphics, iconX, iconY, ICON_SIZE, 1.0f - left);
            drawBottomText(graphics, font, CooldownText.of(remaining), iconX, iconY);
        } else if (passive && stacks.isPresent()) {
            drawBottomText(graphics, font, stacks.get().stacks() + "/" + stacks.get().max(), iconX, iconY);
        }

        if (locked) {
            drawPadlock(graphics, iconX + ICON_SIZE / 2, iconY + ICON_SIZE / 2);
        }
        if (ultimate) {
            if (!locked && !coolingDown) {
                float pulse = 0.5f + 0.5f * (float) Math.sin(Util.getMillis() / 200.0);
                int alpha = (int) (80 + 175 * pulse);
                drawBorder(graphics, slotRect, (alpha << 24) | (GOLD & 0xFFFFFF));
            }
        }
    }

    /** A line of text on a dark strip along the bottom of an icon, centered across it. */
    private static void drawBottomText(GuiGraphics graphics, Font font, String text, int iconX, int iconY) {
        int stripTop = iconY + ICON_SIZE - TIMER_STRIP_HEIGHT;
        graphics.fill(iconX, stripTop, iconX + ICON_SIZE, iconY + ICON_SIZE, 0xAA000000);
        drawFitted(graphics, font, text, iconX + ICON_SIZE / 2f, stripTop + (TIMER_STRIP_HEIGHT - FONT_HEIGHT) / 2f, ICON_SIZE - 2, WHITE, 0);
    }

    /**
     * Draws a text centered on {@code centerX}, shrunk if it is wider than {@code maxWidth}, and cut short if it still does
     * not fit at the smallest size. With a {@code rowHeight} above 0 the text is also centered vertically in a row of that
     * height that starts at {@code top}.
     */
    private static void drawFitted(GuiGraphics graphics, Font font, String text, float centerX, float top, float maxWidth, int color,
            int rowHeight) {
        drawFitted(graphics, font, List.of(new TextPart(text, color)), centerX, top, maxWidth, rowHeight);
    }

    /** A piece of a line of text with its own color. */
    private record TextPart(String text, int color) {
    }

    /** Draws a line made of colored parts, centered and shrunk or cut to fit like a line of one color. */
    private static void drawFitted(GuiGraphics graphics, Font font, List<TextPart> parts, float centerX, float top, float maxWidth, int rowHeight) {
        String text = parts.stream().map(TextPart::text).collect(Collectors.joining());
        if (text.isEmpty()) {
            return;
        }
        int width = font.width(text);
        float scale = (float) LabelFit.scale(width, maxWidth, MIN_TEXT_SCALE);
        if (width * scale > maxWidth) {
            // Still too wide at the smallest size, so the text itself is cut to the room there is.
            text = font.plainSubstrByWidth(text, (int) (maxWidth / scale));
            width = font.width(text);
        }
        float y = rowHeight > 0 ? top + (rowHeight - FONT_HEIGHT * scale) / 2f : top;
        graphics.pose().pushPose();
        graphics.pose().translate(centerX, y, 0);
        graphics.pose().scale(scale, scale, 1.0f);
        int x = -width / 2;
        int drawn = 0;
        for (TextPart part : parts) {
            int length = Math.min(part.text().length(), text.length() - drawn);
            if (length <= 0) {
                break;
            }
            String shown = part.text().substring(0, length);
            graphics.drawString(font, shown, x, 0, part.color(), true);
            x += font.width(shown);
            drawn += length;
        }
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

    /**
     * A dark layer over the part of the icon that is still cooling down, which shrinks clockwise until it ends at the top. It
     * is drawn as rows of filled runs, with the same call that draws everything else here.
     */
    private static void drawSweep(GuiGraphics graphics, int x, int y, int size, float elapsedFraction) {
        int color = SWEEP_ALPHA << 24;
        RadialSweep.forEachSpan(size, elapsedFraction, (row, start, end) -> graphics.fill(x + start, y + row, x + end, y + row + 1, color));
    }

    private static void drawPadlock(GuiGraphics graphics, int centerX, int centerY) {
        int color = 0xFFDDDDDD;
        graphics.fill(centerX - 6, centerY - 1, centerX + 6, centerY + 8, color);
        graphics.fill(centerX - 4, centerY - 8, centerX + 4, centerY - 6, color);
        graphics.fill(centerX - 4, centerY - 8, centerX - 2, centerY - 1, color);
        graphics.fill(centerX + 2, centerY - 8, centerX + 4, centerY - 1, color);
    }

    private static void drawBorder(GuiGraphics graphics, Rect rect, int color) {
        graphics.fill(rect.x(), rect.y(), rect.right(), rect.y() + 1, color);
        graphics.fill(rect.x(), rect.bottom() - 1, rect.right(), rect.bottom(), color);
        graphics.fill(rect.x(), rect.y(), rect.x() + 1, rect.bottom(), color);
        graphics.fill(rect.right() - 1, rect.y(), rect.right(), rect.bottom(), color);
    }
}
