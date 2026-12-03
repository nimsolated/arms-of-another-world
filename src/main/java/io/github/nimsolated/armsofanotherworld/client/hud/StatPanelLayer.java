package io.github.nimsolated.armsofanotherworld.client.hud;

import io.github.nimsolated.armsofanotherworld.classes.ClassWeaponItem;
import io.github.nimsolated.armsofanotherworld.config.ClientConfig;
import io.github.nimsolated.armsofanotherworld.framework.hud.HudCorner;
import io.github.nimsolated.armsofanotherworld.framework.hud.HudFit;
import io.github.nimsolated.armsofanotherworld.framework.hud.StatPanelLayout;
import io.github.nimsolated.armsofanotherworld.hud.StatSheetStore;
import io.github.nimsolated.armsofanotherworld.stats.Stat;
import io.github.nimsolated.armsofanotherworld.stats.StatSheet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.phys.Vec2;

/** The stats panel in the corner the client config picks (the top left one at first), shown while a class weapon is held. */
public final class StatPanelLayer implements LayeredDraw.Layer {

    private static final List<Stat> STATS = List.of(Stat.values());
    private static final int MARGIN = 4;
    /** Keeps the panel clear of the boss bar at the top and the hotbar at the bottom, both 182 pixels wide in the middle. */
    private static final int MIDDLE_BAR_HALF_WIDTH = 91;
    /** The off-hand slot, drawn left of the hotbar. */
    private static final int OFF_HAND_SLOT_WIDTH = 29;
    /** Vanilla's potion effect icons in the top right corner: a row of good ones 25 pixels high, and the bad ones below to 51. */
    private static final int GOOD_EFFECTS_BOTTOM = 25;
    private static final int BAD_EFFECTS_BOTTOM = 51;
    private static final int BACKGROUND = 0x90000000;
    private static final int TEXT_COLOR = 0xFFFFFFFF;

    // Rebuilt only when a new sheet arrives, so a frame does no string or layout work.
    @Nullable
    private static StatSheet shownSheet;
    private static String[] texts = new String[0];
    @Nullable
    private static StatPanelLayout.Layout layout;

    /** The texts the panel draws right now, in reading order, for the client test run; empty while it draws nothing. */
    private static List<String> drawnTexts = List.of();
    /** Where and at what scale it was drawn last, so the inspect screen can find the cell under the cursor. */
    private static float drawnX;
    private static float drawnY;
    private static float drawnScale = 1.0f;

    @Override
    public void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        StatSheet sheet = StatSheetStore.get();
        if (player == null || sheet == null || minecraft.options.hideGui || minecraft.getDebugOverlay().showDebugScreen()
                || !ClientConfig.statsPanelEnabled() || !(player.getMainHandItem().getItem() instanceof ClassWeaponItem)) {
            drawnTexts = List.of();
            return;
        }
        Font font = minecraft.font;
        if (sheet != shownSheet || layout == null) {
            rebuild(sheet, font);
        }
        StatPanelLayout.Layout panel = layout;
        HudCorner corner = ClientConfig.statsPanelCorner();
        int beside = corner == HudCorner.BOTTOM_LEFT ? MIDDLE_BAR_HALF_WIDTH + OFF_HAND_SLOT_WIDTH : MIDDLE_BAR_HALF_WIDTH;
        float scale = (float) HudFit.scale(ClientConfig.hudScale(), graphics.guiWidth() / 2.0 - beside - MARGIN * 2, panel.width());
        float x = (float) corner.x(graphics.guiWidth(), panel.width() * scale, MARGIN);
        float y = (float) corner.y(graphics.guiHeight(), panel.height() * scale, MARGIN,
                corner == HudCorner.TOP_RIGHT ? effectIconsBottom(player) : 0);

        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(scale, scale, 1.0f);
        graphics.fill(0, 0, panel.width(), panel.height(), BACKGROUND);
        for (int i = 0; i < STATS.size(); i++) {
            StatPanelLayout.Cell cell = panel.cells().get(i);
            graphics.blit(STATS.get(i).icon(), cell.iconX(), cell.iconY(), 0.0f, 0.0f, StatPanelLayout.ICON_SIZE,
                    StatPanelLayout.ICON_SIZE, StatPanelLayout.ICON_SIZE, StatPanelLayout.ICON_SIZE);
            graphics.drawString(font, texts[i], cell.textX(), cell.textY(), TEXT_COLOR, true);
        }
        graphics.pose().popPose();
        drawnTexts = List.of(texts);
        drawnX = x;
        drawnY = y;
        drawnScale = scale;
    }

    /** How far down vanilla draws potion effect icons in the top right corner: 0 with none, lower with a bad one. */
    private static int effectIconsBottom(LocalPlayer player) {
        int bottom = 0;
        for (MobEffectInstance effect : player.getActiveEffects()) {
            if (effect.showIcon()) {
                bottom = Math.max(bottom, effect.getEffect().value().isBeneficial() ? GOOD_EFFECTS_BOTTOM : BAD_EFFECTS_BOTTOM);
            }
        }
        return bottom;
    }

    /** The stat whose cell is drawn under a point of the screen, in GUI pixels, or null for none. */
    @Nullable
    public static Stat statAt(double guiX, double guiY) {
        StatPanelLayout.Layout panel = layout;
        if (panel == null || drawnTexts.isEmpty()) {
            return null;
        }
        int index = panel.cellAt((guiX - drawnX) / drawnScale, (guiY - drawnY) / drawnScale);
        return index < 0 ? null : STATS.get(index);
    }

    /** The middle of a stat's cell as it was drawn last, in GUI pixels, or null while the panel draws nothing. */
    @Nullable
    public static Vec2 cellCenter(Stat stat) {
        StatPanelLayout.Layout panel = layout;
        if (panel == null || drawnTexts.isEmpty()) {
            return null;
        }
        StatPanelLayout.Cell cell = panel.cells().get(stat.ordinal());
        return new Vec2(drawnX + (cell.x() + cell.width() / 2f) * drawnScale, drawnY + (cell.y() + cell.height() / 2f) * drawnScale);
    }

    private static void rebuild(StatSheet sheet, Font font) {
        String[] newTexts = new String[STATS.size()];
        int[] widths = new int[STATS.size()];
        for (int i = 0; i < STATS.size(); i++) {
            newTexts[i] = STATS.get(i).text(sheet);
            widths[i] = font.width(newTexts[i]);
        }
        texts = newTexts;
        layout = StatPanelLayout.of(widths, font.lineHeight);
        shownSheet = sheet;
    }

    public static List<String> drawnTexts() {
        return drawnTexts;
    }

    /** For when the player leaves the world. */
    public static void reset() {
        shownSheet = null;
        layout = null;
        texts = new String[0];
        drawnTexts = List.of();
    }
}
