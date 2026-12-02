package com.micatechnologies.minecraft.ldic.client.menu;

/**
 * Row geometry of a mod's page whose text rows wrap: every row is {@link #ROW} high plus
 * {@code lineHeight} for each wrapped line after the first, with {@link #GAP} between rows (the
 * 26 px pitch of the one-line layout). Pure, so it is unit-tested.
 */
final class PageLayout {

    /** A one-line row's height. */
    static final double ROW = 22;
    /** Space between two rows. */
    static final double GAP = 4;

    private PageLayout() {
    }

    /** A row's height with {@code lines} lines of text. */
    static double height(int lines, double lineHeight) {
        return ROW + Math.max(0, lines - 1) * lineHeight;
    }

    /** How many rows from {@code first} fit in {@code room}; at least one while any are left. */
    static int fit(double[] heights, int first, double room) {
        int n = 0;
        double used = -GAP;
        for (int i = first; i < heights.length; i++) {
            used += heights[i] + GAP;
            if (used > room + 1e-6 && n > 0) {
                break;
            }
            n++;
            if (used > room + 1e-6) {
                break;
            }
        }
        return n;
    }

    /** The first row of the last full view: scrolling stops there, with the last row in view. */
    static int maxScroll(double[] heights, double room) {
        double used = -GAP;
        for (int i = heights.length - 1; i >= 0; i--) {
            used += heights[i] + GAP;
            if (used > room + 1e-6) {
                return Math.min(heights.length - 1, i + 1);
            }
        }
        return 0;
    }

    /** The top of the row {@code visible} places below {@code first}. */
    static double y(double[] heights, int first, int visible) {
        double y = 0;
        for (int i = first; i < first + visible && i < heights.length; i++) {
            y += heights[i] + GAP;
        }
        return y;
    }
}
