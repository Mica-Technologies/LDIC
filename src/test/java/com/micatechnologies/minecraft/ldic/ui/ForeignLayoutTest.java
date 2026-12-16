package com.micatechnologies.minecraft.ldic.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

class ForeignLayoutTest {

    private static int[] all(int n, int v) {
        int[] a = new int[n];
        Arrays.fill(a, v);
        return a;
    }

    /** Every button fully on screen, and no two overlapping. */
    private static void assertReachable(ForeignLayout.Box[] boxes, int[] heights, int sw, int sh) {
        for (int i = 0; i < boxes.length; i++) {
            ForeignLayout.Box a = boxes[i];
            assertTrue(a.x >= 0 && a.y >= 0 && a.x + a.width <= sw && a.y + heights[i] <= sh,
                    "button " + i + " off screen: " + a.x + "," + a.y + " " + a.width + "x" + heights[i]);
            for (int j = 0; j < i; j++) {
                ForeignLayout.Box b = boxes[j];
                boolean apart = a.x + a.width <= b.x || b.x + b.width <= a.x || a.y + heights[i] <= b.y || b.y + heights[j] <= a.y;
                assertTrue(apart, "buttons " + j + " and " + i + " overlap");
            }
        }
    }

    @Test
    void aColumnThatFitsKeepsItsAlignmentAndWidths() {
        int[] w = all(2, 100);
        int[] h = all(2, 20);
        ForeignLayout.Box[] end = ForeignLayout.place(w, h, 300, 10, 120, 100, false, "end", 4, 480, 270, false);
        assertEquals(110 - 20, end[1].y);
        assertEquals(end[1].y - 24, end[0].y);
        assertEquals(310, end[0].x);
        assertEquals(100, end[0].width);
        ForeignLayout.Box[] start = ForeignLayout.place(w, h, 300, 10, 120, 100, false, "start", 4, 480, 270, false);
        assertEquals(10, start[0].y);
    }

    /** OptiFine's video settings: 20 buttons of 150 px sent to a small end-aligned corner area. */
    @Test
    void manyButtonsInAnEndAlignedCornerNeverStack() {
        int[] w = all(20, 150);
        int[] h = all(20, 20);
        ForeignLayout.Box[] boxes = ForeignLayout.place(w, h, 386, 6, 120, 90, false, "end", 3, 512, 274, false);
        assertReachable(boxes, h, 512, 274);
    }

    @Test
    void aColumnLongerThanItsAreaMovesAsAWhole() {
        int[] w = all(6, 100);
        int[] h = all(6, 20);
        ForeignLayout.Box[] boxes = ForeignLayout.place(w, h, 300, 8, 110, 60, false, "end", 4, 480, 270, false);
        assertReachable(boxes, h, 480, 270);
        assertEquals(0, boxes[0].y);
        assertEquals(boxes[0].x, boxes[5].x);
    }

    @Test
    void twoColumnsInsideARoomyAreaWhenOneRunsOffTheBottom() {
        int[] w = all(8, 200);
        int[] h = all(8, 20);
        ForeignLayout.Box[] boxes = ForeignLayout.place(w, h, 200, 150, 200, 100, false, "start", 4, 480, 270, false);
        assertReachable(boxes, h, 480, 270);
        assertEquals(98, boxes[0].width);
        assertEquals(200, boxes[0].x);
        assertEquals(302, boxes[1].x);
        assertEquals(boxes[0].y, boxes[1].y);
    }

    @Test
    void everySizeOfScreenAndCountStaysReachable() {
        for (int sw : new int[] { 320, 427, 512, 640, 960 }) {
            for (int sh : new int[] { 180, 240, 274, 360, 540 }) {
                for (int n = 1; n <= 30; n++) {
                    if ((long) n * 23 * 43 > (long) sw * sh) {
                        continue; // more buttons than a screen can hold at the narrowest width
                    }
                    int[] w = all(n, 150);
                    int[] h = all(n, 20);
                    for (String align : new String[] { "start", "center", "end" }) {
                        assertReachable(ForeignLayout.place(w, h, sw - 128, 6, 120, 90, false, align, 3, sw, sh, false), h, sw, sh);
                        // Rows keep the buttons' widths, so they hold fewer than columns do.
                        int perRow = (sw + 3) / 153;
                        if ((n + perRow - 1) / perRow * 23 - 3 <= sh) {
                            assertReachable(ForeignLayout.place(w, h, 8, sh - 40, 200, 24, true, align, 3, sw, sh, false), h, sw, sh);
                        }
                    }
                }
            }
        }
    }

    @Test
    void aRowWiderThanTheScreenWraps() {
        int[] w = all(5, 200);
        int[] h = all(5, 20);
        ForeignLayout.Box[] boxes = ForeignLayout.place(w, h, 100, 200, 300, 24, true, "center", 4, 480, 270, false);
        assertReachable(boxes, h, 480, 270);
        assertFalse(boxes[0].y == boxes[4].y);
    }

    @Test
    void aContainedColumnTallerThanItsAreaBecomesTwoColumnsInsideIt() {
        // The options panel at a small UI scale: three 20 px buttons, room for two.
        int[] w = { 150, 20, 150 };
        int[] h = all(3, 20);
        ForeignLayout.Box[] boxes = ForeignLayout.place(w, h, 323, 180, 182, 59, false, "start", 3, 512, 274, true);
        assertReachable(boxes, h, 512, 274);
        for (int i = 0; i < boxes.length; i++) {
            assertTrue(boxes[i].y + h[i] <= 180 + 59, "button " + i + " leaves the area");
            assertTrue(boxes[i].x >= 323 && boxes[i].x + boxes[i].width <= 323 + 182, "button " + i + " leaves the area");
        }
        assertEquals(20, boxes[1].width, "an icon button keeps its width");
        // Without the flag (a corner area nothing is drawn around), it stays one column.
        ForeignLayout.Box[] loose = ForeignLayout.place(w, h, 323, 180, 182, 59, false, "start", 3, 512, 274, false);
        assertEquals(loose[0].x + (150 - 20) / 2, loose[1].x);
        assertEquals(150, loose[0].width);
    }

    @Test
    void noButtonsIsFine() {
        assertEquals(0, ForeignLayout.place(new int[0], new int[0], 0, 0, 10, 10, false, "start", 4, 100, 100, false).length);
    }
}
