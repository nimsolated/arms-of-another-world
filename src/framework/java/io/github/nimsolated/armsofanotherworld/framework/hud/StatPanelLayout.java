package io.github.nimsolated.armsofanotherworld.framework.hud;

import java.util.ArrayList;
import java.util.List;

/**
 * Where each cell of the stats panel goes: two cells per row, an icon and its text in each, the columns as wide as their
 * widest text. Measured in GUI pixels at scale 1 from the panel's top left corner, so the same rectangles serve drawing
 * and, later, finding the cell under the cursor.
 */
public final class StatPanelLayout {

    public static final int ICON_SIZE = 9;
    public static final int PADDING = 3;
    public static final int ICON_TEXT_GAP = 2;
    public static final int COLUMN_GAP = 6;
    public static final int ROW_HEIGHT = 11;
    public static final int COLUMNS = 2;

    /** One stat: its whole rectangle, where its icon goes and where its text starts (the text is drawn centred on the row). */
    public record Cell(int x, int y, int width, int height, int iconX, int iconY, int textX, int textY) {

        public boolean contains(double pointX, double pointY) {
            return pointX >= x && pointX < x + width && pointY >= y && pointY < y + height;
        }
    }

    public record Layout(int width, int height, List<Cell> cells) {

        /** @return the index of the cell under the point, or -1 */
        public int cellAt(double pointX, double pointY) {
            for (int i = 0; i < cells.size(); i++) {
                if (cells.get(i).contains(pointX, pointY)) {
                    return i;
                }
            }
            return -1;
        }
    }

    private StatPanelLayout() {
    }

    /**
     * @param textWidths the width of each cell's text, in reading order (row by row, left then right)
     * @param fontHeight the height of a line of text, so it can be centred on the icon
     */
    public static Layout of(int[] textWidths, int fontHeight) {
        if (textWidths.length == 0 || textWidths.length % COLUMNS != 0) {
            throw new IllegalArgumentException("the panel needs whole rows of " + COLUMNS + " cells, got " + textWidths.length);
        }
        int[] columnTextWidth = new int[COLUMNS];
        for (int i = 0; i < textWidths.length; i++) {
            columnTextWidth[i % COLUMNS] = Math.max(columnTextWidth[i % COLUMNS], Math.max(0, textWidths[i]));
        }
        int[] columnX = new int[COLUMNS];
        int[] columnWidth = new int[COLUMNS];
        int x = PADDING;
        for (int column = 0; column < COLUMNS; column++) {
            columnX[column] = x;
            columnWidth[column] = ICON_SIZE + ICON_TEXT_GAP + columnTextWidth[column];
            x += columnWidth[column] + COLUMN_GAP;
        }
        int width = x - COLUMN_GAP + PADDING;
        int rows = textWidths.length / COLUMNS;
        int textOffset = (ROW_HEIGHT - fontHeight) / 2 + 1;
        int iconOffset = (ROW_HEIGHT - ICON_SIZE) / 2;

        List<Cell> cells = new ArrayList<>(textWidths.length);
        for (int i = 0; i < textWidths.length; i++) {
            int column = i % COLUMNS;
            int y = PADDING + (i / COLUMNS) * ROW_HEIGHT;
            cells.add(new Cell(columnX[column], y, columnWidth[column], ROW_HEIGHT, columnX[column], y + iconOffset,
                    columnX[column] + ICON_SIZE + ICON_TEXT_GAP, y + textOffset));
        }
        return new Layout(width, PADDING * 2 + rows * ROW_HEIGHT, List.copyOf(cells));
    }
}
