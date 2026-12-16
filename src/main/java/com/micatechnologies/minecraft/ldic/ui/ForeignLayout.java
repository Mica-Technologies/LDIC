package com.micatechnologies.minecraft.ldic.ui;

/**
 * Places other mods' buttons in a theme's {@code foreign_buttons} area, in GUI pixels.
 *
 * <p>The area is a wish, not a limit: a theme cannot know how many buttons the installed mods
 * add. Whatever the count, every button ends up fully on screen and no two share a place, so each
 * one can be clicked. A column or row that does not fit where the theme asked is moved along its
 * axis first, and wrapped into more columns or rows when the screen is too small for one.</p>
 */
public final class ForeignLayout {

    /** Narrowest a button is made when columns must share the screen's width. */
    static final int MIN_WIDTH = 40;
    /** Narrowest a button is made for the two columns inside the theme's own area. */
    static final int MIN_HALF = 60;

    private ForeignLayout() {
    }

    /** Where one button goes; a width that differs from the button's own is to be applied. */
    public static final class Box {
        public final int x;
        public final int y;
        public final int width;

        Box(int x, int y, int width) {
            this.x = x;
            this.y = y;
            this.width = width;
        }
    }

    /**
     * @param widths  the buttons' widths, in the order they are shown
     * @param heights their heights
     * @param ax      the area's left, top, width and height
     * @param row     a row (left to right) instead of a column
     * @param align   start, center or end, along the layout's axis
     * @param spacing space between two buttons
     * @param sw      the screen's width and height
     * @param contain a column that is taller than the area (a panel the theme draws around it)
     *                becomes two columns inside it
     */
    public static Box[] place(int[] widths, int[] heights, double ax, double ay, double aw, double ah,
            boolean row, String align, double spacing, int sw, int sh, boolean contain) {
        int n = widths.length;
        Box[] out = new Box[n];
        if (n == 0) {
            return out;
        }
        if (row) {
            placeRow(out, widths, heights, ax, ay, aw, ah, align, spacing, sw, sh);
        } else {
            placeColumn(out, widths, heights, ax, ay, aw, ah, align, spacing, sw, sh, contain);
        }
        return out;
    }

    private static double start(String align, double room, double total) {
        return "center".equals(align) ? (room - total) / 2 : "end".equals(align) ? room - total : 0;
    }

    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(v, max));
    }

    private static void placeColumn(Box[] out, int[] widths, int[] heights, double ax, double ay, double aw, double ah,
            String align, double spacing, int sw, int sh, boolean contain) {
        int n = widths.length;
        double total = -spacing;
        int maxH = 0;
        int maxW = 0;
        for (int i = 0; i < n; i++) {
            total += heights[i] + spacing;
            maxH = Math.max(maxH, heights[i]);
            maxW = Math.max(maxW, widths[i]);
        }
        int half = (int) Math.floor((aw - spacing) / 2);
        double pairs = (n + 1) / 2 * (maxH + spacing) - spacing;
        if ((ay + total > sh || contain && total > ah + 0.5) && n > 1 && half >= MIN_HALF && ay >= 0 && ay + pairs <= sh && ax >= 0 && ax + aw <= sw) {
            // More buttons than fit between the area's top and the bottom of the screen (several
            // mods' settings buttons, plus entries, in a small window): two narrower columns
            // inside the area. A button narrower than its column (an icon) keeps its width.
            for (int i = 0; i < n; i++) {
                out[i] = new Box((int) Math.floor(ax + (i % 2) * (half + spacing)), (int) Math.floor(ay + (i / 2) * (maxH + spacing)),
                        Math.min(widths[i], half));
            }
            return;
        }
        if (total <= sh) {
            // One column, moved up or down as a whole when it would leave the screen.
            double pos = clamp(ay + start(align, ah, total), 0, sh - total);
            for (int i = 0; i < n; i++) {
                int w = Math.min(widths[i], sw);
                // A button wider than the area (a 200 px vanilla button at a small UI scale) must
                // still fit on screen, or part of it cannot be clicked.
                int x = (int) Math.round(clamp(ax + (aw - w) / 2, 0, sw - w));
                out[i] = new Box(x, (int) Math.floor(pos), w);
                pos += heights[i] + spacing;
            }
            return;
        }
        // Too many for one column of the screen's height: as many columns as it takes, on the
        // area's side of the screen.
        int perColumn = Math.max(1, (int) Math.floor((sh + spacing) / (maxH + spacing)));
        int columns = (n + perColumn - 1) / perColumn;
        int w = (int) Math.max(MIN_WIDTH, Math.min(maxW, Math.floor((sw - spacing * (columns - 1)) / columns)));
        double block = columns * w + spacing * (columns - 1);
        boolean right = ax + aw / 2 > sw / 2.0;
        double left = clamp(right ? ax + aw - block : ax, 0, Math.max(0, sw - block));
        int rows = Math.min(n, perColumn);
        double top = clamp(ay, 0, Math.max(0, sh - (rows * (maxH + spacing) - spacing)));
        for (int i = 0; i < n; i++) {
            out[i] = new Box((int) Math.floor(left + (i / perColumn) * (w + spacing)), (int) Math.floor(top + (i % perColumn) * (maxH + spacing)), w);
        }
    }

    private static void placeRow(Box[] out, int[] widths, int[] heights, double ax, double ay, double aw, double ah,
            String align, double spacing, int sw, int sh) {
        int n = widths.length;
        double total = -spacing;
        int maxH = 0;
        for (int i = 0; i < n; i++) {
            total += Math.min(widths[i], sw) + spacing;
            maxH = Math.max(maxH, heights[i]);
        }
        if (total <= sw) {
            double pos = clamp(ax + start(align, aw, total), 0, sw - total);
            for (int i = 0; i < n; i++) {
                int w = Math.min(widths[i], sw);
                int y = (int) Math.floor(clamp(ay + (ah - heights[i]) / 2, 0, Math.max(0, sh - heights[i])));
                out[i] = new Box((int) Math.floor(pos), y, w);
                pos += w + spacing;
            }
            return;
        }
        // Wider than the screen: wrapped into rows from the screen's left edge.
        int[] line = new int[n];
        int lines = 1;
        double x = 0;
        for (int i = 0; i < n; i++) {
            int w = Math.min(widths[i], sw);
            if (x > 0 && x + w > sw) {
                lines++;
                x = 0;
            }
            line[i] = lines - 1;
            x += w + spacing;
        }
        double top = clamp(ay + (ah - maxH) / 2, 0, Math.max(0, sh - (lines * (maxH + spacing) - spacing)));
        x = 0;
        for (int i = 0; i < n; i++) {
            int w = Math.min(widths[i], sw);
            if (i > 0 && line[i] != line[i - 1]) {
                x = 0;
            }
            out[i] = new Box((int) Math.floor(x), (int) Math.floor(top + line[i] * (maxH + spacing)), w);
            x += w + spacing;
        }
    }
}
