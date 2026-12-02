package com.micatechnologies.minecraft.ldic.client.hud;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.micatechnologies.minecraft.ldic.client.hud.HudAvoidance.Box;
import com.micatechnologies.minecraft.ldic.client.hud.HudAvoidance.Element;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class HudAvoidanceTest {

    private static final float W = 480;
    private static final float H = 270;

    private static Element el(float x, float y, float w, float h) {
        return new Element(new Box(x, y, w, h), 0, 0);
    }

    private static Box moved(Element e, float[] out, int i) {
        return new Box(e.box.x + out[2 * i], e.box.y + out[2 * i + 1], e.box.w, e.box.h);
    }

    private static void assertClear(List<Element> elements, float[] out, List<Box> reserved) {
        List<Box> placed = new ArrayList<>();
        for (int i = 0; i < elements.size(); i++) {
            Box b = moved(elements.get(i), out, i);
            for (Box r : reserved) {
                assertFalse(b.overlaps(r), "element " + i + " " + b + " overlaps " + r);
            }
            for (Box p : placed) {
                assertFalse(b.overlaps(p), "element " + i + " " + b + " overlaps another at " + p);
            }
            assertTrue(b.x >= 0 && b.y >= 0 && b.x + b.w <= W && b.y + b.h <= H, "off screen: " + b);
            placed.add(b);
        }
    }

    @Test
    void nothingMovesWithoutAReservedArea() {
        List<Element> els = Arrays.asList(el(400, 200, 60, 10), el(5, 5, 40, 10));
        assertArrayEquals(new float[4], HudAvoidance.solve(W, H, Collections.emptyList(), els));
        // An empty area reserves nothing.
        assertArrayEquals(new float[4],
            HudAvoidance.solve(W, H, Collections.singletonList(new Box(400, 200, 0, 50)), els));
    }

    @Test
    void anElementClearOfTheAreaStays() {
        List<Box> map = Collections.singletonList(new Box(380, 170, 96, 96));
        float[] out = HudAvoidance.solve(W, H, map, Arrays.asList(el(5, 5, 40, 10), el(300, 250, 70, 10)));
        assertArrayEquals(new float[4], out);
    }

    @Test
    void touchingEdgesDoNotCountAsOverlap() {
        List<Box> map = Collections.singletonList(new Box(380, 170, 96, 96));
        // Ends exactly where the map starts.
        float[] out = HudAvoidance.solve(W, H, map, Collections.singletonList(el(320, 200, 60, 10)));
        assertArrayEquals(new float[2], out);
    }

    @Test
    void anOverlappingElementMovesTheShortestWay() {
        // Map in the lower right corner; an element just overlapping its top edge moves up.
        List<Box> map = Collections.singletonList(new Box(380, 170, 96, 96));
        List<Element> els = Collections.singletonList(el(400, 165, 50, 10));
        float[] out = HudAvoidance.solve(W, H, map, els);
        assertEquals(0, out[0], 0.001);
        assertEquals(-5, out[1], 0.001);
        assertClear(els, out, map);

        // One overlapping its left edge by a little moves left.
        els = Collections.singletonList(el(350, 200, 40, 10));
        out = HudAvoidance.solve(W, H, map, els);
        assertEquals(-10, out[0], 0.001);
        assertEquals(0, out[1], 0.001);
    }

    @Test
    void aMoveStaysOnTheScreen() {
        // Map across the whole top; an element in the corner can only go down.
        List<Box> map = Collections.singletonList(new Box(0, 0, W, 60));
        List<Element> els = Collections.singletonList(el(0, 0, 40, 10));
        float[] out = HudAvoidance.solve(W, H, map, els);
        assertArrayEquals(new float[] {0, 60}, out, 0.001f);
    }

    @Test
    void aStackOfRowsMovesAsAStack() {
        // Three rows stacked in the top right corner, the way the presets place them; a map
        // reserved over that corner. Each row moves, none lands on another, and the order stays.
        List<Box> map = Collections.singletonList(new Box(380, 0, 100, 100));
        List<Element> els = Arrays.asList(el(420, 4, 56, 10), el(420, 14, 56, 10), el(420, 24, 56, 10));
        float[] out = HudAvoidance.solve(W, H, map, els);
        assertClear(els, out, map);
        float y0 = els.get(0).box.y + out[1];
        float y1 = els.get(1).box.y + out[3];
        float y2 = els.get(2).box.y + out[5];
        assertTrue(y0 < y1 && y1 < y2, "rows keep their order: " + y0 + ", " + y1 + ", " + y2);
        // All three go the same way and stay in a column (below the map: a tie with moving left,
        // and the smaller sideways move wins).
        assertEquals(out[0], out[2], 0.001);
        assertEquals(out[2], out[4], 0.001);
    }

    @Test
    void aStackAboveACornerAreaMovesUpAsAStack() {
        // A minimap in the lower right corner, with three rows stacked over its top part. Moving
        // them one by one would send the first up, the next left and invert the rest; as a group
        // they go up together, in order and in their column.
        List<Box> map = Collections.singletonList(new Box(380, 170, 96, 96));
        List<Element> els = Arrays.asList(el(420, 255, 56, 10), el(420, 235, 56, 10), el(420, 245, 56, 10));
        float[] out = HudAvoidance.solve(W, H, map, els);
        assertClear(els, out, map);
        for (int i = 0; i < els.size(); i++) {
            assertEquals(0, out[2 * i], 0.001, "row " + i + " stays in its column");
            assertEquals(-95, out[2 * i + 1], 0.001, "row " + i);
        }
    }

    @Test
    void theRowsBelowAPushedRowMoveWithItAsOneColumn() {
        // A panel reserved over the top of a five-row column in the top right corner, the way a
        // target panel there met the Alto Compact rows: only the first two rows overlap it. They
        // must not jump below the rest; the whole column moves down together, in order.
        List<Box> panel = Collections.singletonList(new Box(380, 0, 100, 24));
        List<Element> els = Arrays.asList(el(420, 4, 56, 8), el(400, 14, 76, 8), el(430, 24, 46, 8),
            el(410, 34, 66, 8), el(420, 44, 56, 8));
        float[] out = HudAvoidance.solve(W, H, panel, els);
        assertClear(els, out, panel);
        for (int i = 0; i < els.size(); i++) {
            assertEquals(0, out[2 * i], 0.001, "row " + i + " stays in its column");
            assertEquals(out[1], out[2 * i + 1], 0.001, "row " + i + " moves with the column");
        }
        assertEquals(20, out[1], 0.001, "flush under the panel");
    }

    @Test
    void aColumnThatFitsNowhereLeavesItsOtherRowsWhereTheyAre() {
        // The column reaches the bottom of the screen, so it cannot move down as a block, and the
        // panel spans the screen's width: the overlapping row alone moves, the others stay.
        List<Box> panel = Collections.singletonList(new Box(0, 0, W, 20));
        List<Element> els = new ArrayList<>();
        for (float y = 10; y + 10 <= H; y += 10) {
            els.add(el(420, y, 56, 8));
        }
        float[] out = HudAvoidance.solve(W, H, panel, els);
        assertClear(els, out, panel);
        for (int i = 1; i < els.size(); i++) {
            if (els.get(i).box.y >= 20) {
                assertEquals(0, out[2 * i + 1], 0.001, "row " + i + " stays");
            }
        }
    }

    @Test
    void rowsSideBySideAreNotAColumn() {
        Box b = new Box(100, 10, 50, 8);
        assertTrue(HudAvoidance.stacked(b, new Box(110, 20, 50, 8)));
        assertTrue(HudAvoidance.stacked(b, new Box(90, 0, 20, 8)));
        assertFalse(HudAvoidance.stacked(b, new Box(160, 10, 50, 8)), "beside it");
        assertFalse(HudAvoidance.stacked(b, new Box(100, 30, 50, 8)), "too far below");
    }

    @Test
    void aGroupWithNoRoomMovesOneByOne() {
        // Two rows over a map that leaves no room for both together above or beside it, so each
        // finds its own spot; neither overlaps the map or the other.
        List<Box> map = Collections.singletonList(new Box(0, 20, W, H - 20));
        List<Element> els = Arrays.asList(el(10, 15, 40, 10), el(300, 40, 40, 10));
        float[] out = HudAvoidance.solve(W, H, map, els);
        assertClear(els, out, map);
        assertArrayEquals(new float[] {0, -5, 0, -30}, out, 0.001f);
    }

    @Test
    void aMovedElementAvoidsOnesThatStay() {
        // The nearest spot left of the map is taken by an element that does not overlap it.
        List<Box> map = Collections.singletonList(new Box(380, 170, 96, 96));
        List<Element> els = Arrays.asList(el(330, 200, 50, 10), el(370, 200, 30, 10));
        float[] out = HudAvoidance.solve(W, H, map, els);
        assertArrayEquals(new float[] {0, 0}, Arrays.copyOf(out, 2), 0.001f);
        assertClear(els, out, map);
    }

    @Test
    void anElementWithNowhereToGoStays() {
        List<Box> map = Collections.singletonList(new Box(0, 0, W, H));
        float[] out = HudAvoidance.solve(W, H, map, Collections.singletonList(el(10, 10, 40, 10)));
        assertArrayEquals(new float[2], out);
    }

    @Test
    void aWidthChangeDoesNotFlipSides() {
        // A text element left of the map, 10 px over its top edge. At width 45 it also reaches 10 px
        // into it, a tie that goes to the move up. As the text shrinks, moving left gets cheaper
        // (5 px at width 40, 3 at 38), but last frame's direction holds it, so it never flickers.
        List<Box> map = Collections.singletonList(new Box(380, 170, 96, 96));
        int lastDirX = 0;
        int lastDirY = 0;
        for (float w : new float[] {45, 40, 43, 38, 44, 39}) {
            Element e = new Element(new Box(345, 160, w, 20), lastDirX, lastDirY);
            float[] out = HudAvoidance.solve(W, H, map, Collections.singletonList(e));
            assertEquals(0, out[0], 0.001, "width " + w);
            assertEquals(-10, out[1], 0.001, "width " + w);
            lastDirX = HudAvoidance.sign(out[0]);
            lastDirY = HudAvoidance.sign(out[1]);
        }
        // Without that history, the cheaper move left wins at width 38.
        float[] fresh = HudAvoidance.solve(W, H, map, Collections.singletonList(el(345, 160, 38, 20)));
        assertArrayEquals(new float[] {-3, 0}, fresh, 0.001f);
    }

    @Test
    void withoutAHistoryTheCheaperSideWins() {
        List<Box> map = Collections.singletonList(new Box(380, 170, 96, 96));
        // 10 px over the left edge, 20 px over the top edge: left is cheaper.
        Element e = el(350, 150, 40, 40);
        float[] out = HudAvoidance.solve(W, H, map, Collections.singletonList(e));
        assertArrayEquals(new float[] {-10, 0}, out, 0.001f);
    }
}
