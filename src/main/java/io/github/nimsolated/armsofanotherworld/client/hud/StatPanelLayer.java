package io.github.nimsolated.armsofanotherworld.client.hud;

import io.github.nimsolated.armsofanotherworld.classes.ClassWeaponItem;
import io.github.nimsolated.armsofanotherworld.config.ClientConfig;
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

/** The stats panel in the top left corner, shown while a class weapon is held. */
public final class StatPanelLayer implements LayeredDraw.Layer {

    private static final List<Stat> STATS = List.of(Stat.values());
    private static final int MARGIN = 4;
    /** Keeps the panel clear of the boss bar, which is 182 pixels wide in the middle of the top edge. */
    private static final int BOSS_BAR_HALF_WIDTH = 91;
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
        float scale = (float) HudFit.scale(ClientConfig.hudScale(), graphics.guiWidth() / 2.0 - BOSS_BAR_HALF_WIDTH - MARGIN * 2,
                panel.width());

        graphics.pose().pushPose();
        graphics.pose().translate(MARGIN, MARGIN, 0);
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
