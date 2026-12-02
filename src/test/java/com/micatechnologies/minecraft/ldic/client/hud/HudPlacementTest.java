package com.micatechnologies.minecraft.ldic.client.hud;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.micatechnologies.minecraft.ldic.client.hud.HudAvoidance.Box;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class HudPlacementTest {

    private static final float W = 480;
    private static final float H = 270;
    /** A minimap in the bottom-right corner. */
    private static final List<Box> MAP = Collections.singletonList(new Box(380, 170, 96, 96));
    private static final List<Box> NONE = Collections.emptyList();

    private final Object ldicElement = new Object();
    private long now = 1000;

    /** One frame: {@code update} at its start, after advancing the clock by 16 ms. */
    private void frame(HudPlacement p, List<Box> areas) {
        now += 16;
        p.update(now, W, H, areas);
    }

    @Test
    void aBoxIsUsedFromTheNextFrame() {
        HudPlacement p = new HudPlacement();
        frame(p, MAP);
        // First frame drawn: the box is new, so it is not placed yet.
        assertArrayEquals(new float[2], p.place("m:hud", 400, 200, 60, 10));
        frame(p, MAP);
        float[] o = p.place("m:hud", 400, 200, 60, 10);
        assertFalse(new Box(400 + o[0], 200 + o[1], 60, 10).overlaps(MAP.get(0)));
        // The area goes away: back at once.
        frame(p, NONE);
        assertArrayEquals(new float[2], p.place("m:hud", 400, 200, 60, 10));
    }

    @Test
    void anotherModsHudAndLdicsElementMoveAsOneGroup() {
        HudPlacement p = new HudPlacement();
        for (int i = 0; i < 3; i++) {
            frame(p, MAP);
            p.report(ldicElement, 400, 200, 60, 10);
            p.place("m:hud", 400, 212, 60, 10);
        }
        float[] o = p.place("m:hud", 400, 212, 60, 10);
        // One shared offset: the stack keeps its order and its column.
        assertEquals(p.dx(ldicElement), o[0]);
        assertEquals(p.dy(ldicElement), o[1]);
        assertEquals(0, o[0]);
        assertTrue(o[1] < 0, "moved up, above the map");
        Box a = new Box(400 + p.dx(ldicElement), 200 + p.dy(ldicElement), 60, 10);
        Box b = new Box(400 + o[0], 212 + o[1], 60, 10);
        assertFalse(a.overlaps(b));
        assertFalse(a.overlaps(MAP.get(0)));
        assertFalse(b.overlaps(MAP.get(0)));
    }

    @Test
    void anotherModsHudThatStaysIsAnObstacleForLdicsElements() {
        HudPlacement p = new HudPlacement();
        for (int i = 0; i < 3; i++) {
            frame(p, MAP);
            p.report(ldicElement, 400, 200, 60, 10);
            // Just above the map, where LDIC's element would go otherwise.
            p.place("m:hud", 400, 150, 60, 20);
        }
        float[] o = p.place("m:hud", 400, 150, 60, 20);
        assertArrayEquals(new float[2], o);
        Box a = new Box(400 + p.dx(ldicElement), 200 + p.dy(ldicElement), 60, 10);
        assertFalse(a.overlaps(new Box(400, 150, 60, 20)));
        assertFalse(a.overlaps(MAP.get(0)));
    }

    @Test
    void aHudThatStopsReportingKeepsItsPlaceForAWhileThenIsForgotten() {
        HudPlacement p = new HudPlacement();
        frame(p, MAP);
        p.report(ldicElement, 400, 200, 60, 10);
        p.place("m:hud", 400, 212, 60, 10);
        frame(p, MAP);
        float dy = p.dy(ldicElement);
        assertTrue(dy < 0);
        // Only the other mod's HUD draws from now on (say, LDIC's pass is cached).
        long start = now;
        while (now - start < HudPlacement.FORGET_MS - 32) {
            p.place("m:hud", 400, 212, 60, 10);
            frame(p, MAP);
            assertEquals(dy, p.dy(ldicElement), "kept between its draws");
        }
        assertEquals(2, p.keys().size());
        for (int i = 0; i < 10; i++) {
            p.place("m:hud", 400, 212, 60, 10);
            frame(p, MAP);
        }
        assertEquals(1, p.keys().size(), "forgotten");
        assertEquals(0, p.dy(ldicElement));
    }

    @Test
    void framesInWhichNothingDrawsChangeNothing() {
        HudPlacement p = new HudPlacement();
        frame(p, MAP);
        p.report(ldicElement, 400, 200, 60, 10);
        frame(p, MAP);
        float dy = p.dy(ldicElement);
        assertTrue(dy < 0);
        // The HUD is hidden (F1, the Edit HUD screen) for ten seconds.
        now += 10_000;
        for (int i = 0; i < 100; i++) {
            frame(p, MAP);
        }
        assertEquals(dy, p.dy(ldicElement), "placed on the first frame it draws again");
        // And drawing again does not count the hidden time.
        p.report(ldicElement, 400, 200, 60, 10);
        frame(p, MAP);
        assertEquals(dy, p.dy(ldicElement));
    }

    @Test
    void oneLongFrameForgetsNothing() {
        HudPlacement p = new HudPlacement();
        frame(p, MAP);
        p.report(ldicElement, 400, 200, 60, 10);
        p.place("m:hud", 400, 212, 60, 10);
        frame(p, MAP);
        float dy = p.dy(ldicElement);
        // A two-second hitch in a frame where only the other mod's HUD drew.
        p.place("m:hud", 400, 212, 60, 10);
        now += 2000;
        frame(p, MAP);
        assertEquals(2, p.keys().size());
        assertEquals(dy, p.dy(ldicElement));
    }

    @Test
    void theDirectionOfLastFramesMoveIsKept() {
        HudPlacement p = new HudPlacement();
        // A row in an area 8 px nearer its bottom edge than its top: it moves down.
        List<Box> first = Collections.singletonList(new Box(0, 96, 480, 30));
        frame(p, first);
        p.place("m:hud", 200, 110, 60, 10);
        frame(p, first);
        float[] o = p.place("m:hud", 200, 110, 60, 10);
        assertEquals(16, o[1]);
        // Now the top edge is nearer by 4 px; a fresh HUD goes up, this one stays below.
        List<Box> second = Collections.singletonList(new Box(0, 102, 480, 30));
        frame(p, second);
        o = p.place("m:hud", 200, 110, 60, 10);
        assertEquals(22, o[1]);
        HudPlacement fresh = new HudPlacement();
        fresh.place("m:hud", 200, 110, 60, 10);
        fresh.update(0, W, H, second);
        assertEquals(-18, fresh.place("m:hud", 200, 110, 60, 10)[1]);
    }

    @Test
    void anIdIsOneHudHoweverTheStringWasMade() {
        HudPlacement p = new HudPlacement();
        String a = "m:hud";
        String b = new StringBuilder("m:").append("hud").toString();
        frame(p, MAP);
        p.place(a, 400, 200, 60, 10);
        frame(p, MAP);
        p.place(b, 400, 200, 60, 10);
        assertEquals(1, p.keys().size());
        // An LDIC element's key never equals another mod's HUD, even a String with its id.
        p.report("m:hud", 0, 0, 10, 10);
        assertEquals(2, p.keys().size());
    }
}
