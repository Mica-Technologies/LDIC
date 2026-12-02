package com.micatechnologies.minecraft.ldic.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.micatechnologies.minecraft.ldic.client.hud.HudAvoidance;
import com.micatechnologies.minecraft.ldic.client.hud.HudPlacement;
import com.micatechnologies.minecraft.ldic.client.hud.HudThemeListeners;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

class HudApiTest {

    @Test
    void reservationsKeepTheirFirstOrderAndReplaceById() {
        HudRegistry r = new HudRegistry();
        Supplier<HudRect> a = () -> HudRect.of(0, 0, 10, 10);
        Supplier<HudRect> b = () -> null;
        Supplier<HudRect> a2 = () -> HudRect.of(5, 5, 10, 10);
        r.reserve("m:a", a);
        r.reserve("m:b", b);
        r.reserve("m:a", a2);
        Map<String, Supplier<HudRect>> all = r.reservations();
        assertEquals(Arrays.asList("m:a", "m:b"), new ArrayList<>(all.keySet()));
        assertSame(a2, all.get("m:a"));
        assertTrue(r.release("m:a"));
        assertFalse(r.release("m:a"));
        assertEquals(Arrays.asList("m:b"), new ArrayList<>(r.reservations().keySet()));
        // What a caller read earlier is a snapshot: later changes do not show in it.
        assertEquals(2, all.size());
        assertThrows(UnsupportedOperationException.class, () -> r.reservations().clear());
    }

    @Test
    void aReservationNeedsAnIdAndASupplier() {
        HudRegistry r = new HudRegistry();
        assertThrows(IllegalArgumentException.class, () -> r.reserve("", () -> null));
        assertThrows(NullPointerException.class, () -> r.reserve(null, () -> null));
        assertThrows(NullPointerException.class, () -> r.reserve("m:a", null));
    }

    @Test
    void rectangles() {
        HudRect r = HudRect.of(10, 20, 30, 40);
        assertEquals(40, r.right());
        assertEquals(60, r.bottom());
        assertEquals(r, HudRect.fromEdges(10, 20, 40, 60));
        assertEquals(r.hashCode(), HudRect.fromEdges(10, 20, 40, 60).hashCode());
        assertNotEquals(r, HudRect.of(10, 20, 30, 41));
        assertEquals(HudRect.of(8, 18, 34, 44), r.grow(2));
        assertTrue(HudRect.of(0, 0, -5, 10).isEmpty());
        assertEquals(0, HudRect.of(0, 0, -5, 10).width());
        assertFalse(r.isEmpty());
    }

    @Test
    void theRegistryIsShared() {
        assertSame(LdicApi.hud(), LdicApi.hud());
        assertNull(LdicApi.hud().reservations().get("nobody:here"));
    }

    @Test
    void placingAHudAnswersItsOffsetFromTheNextFrame() {
        HudPlacement placement = new HudPlacement();
        HudRegistry r = new HudRegistry(placement, new HudThemeListeners());
        List<HudAvoidance.Box> map = Collections.singletonList(new HudAvoidance.Box(380, 170, 96, 96));
        placement.update(0, 480, 270, map);
        assertSame(HudOffset.NONE, r.place("m:hud", 400, 200, 60, 10));
        placement.update(16, 480, 270, map);
        HudOffset o = r.place("m:hud", 400, 200, 60, 10);
        assertFalse(o.isNone());
        assertEquals(0, o.x());
        assertEquals(-40, o.y());
        assertThrows(IllegalArgumentException.class, () -> r.place("", 0, 0, 1, 1));
        assertThrows(NullPointerException.class, () -> r.place(null, 0, 0, 1, 1));
    }

    @Test
    void themeListenersRunInOrderAndOneThatThrowsIsReportedOnce() {
        HudThemeListeners listeners = new HudThemeListeners();
        HudRegistry r = new HudRegistry(new HudPlacement(), listeners);
        List<String> calls = new ArrayList<>();
        List<Runnable> errors = new ArrayList<>();
        Runnable a = () -> calls.add("a");
        Runnable bad = () -> {
            throw new IllegalStateException("boom");
        };
        Runnable b = () -> calls.add("b");
        r.addThemeListener(a);
        r.addThemeListener(bad);
        r.addThemeListener(b);
        r.addThemeListener(a);
        listeners.fire((l, t) -> errors.add(l));
        listeners.fire((l, t) -> errors.add(l));
        assertEquals(Arrays.asList("a", "b", "a", "b"), calls);
        assertEquals(Collections.singletonList(bad), errors);
        assertTrue(r.removeThemeListener(a));
        assertFalse(r.removeThemeListener(a));
        calls.clear();
        listeners.fire((l, t) -> errors.add(l));
        assertEquals(Collections.singletonList("b"), calls);
        assertThrows(NullPointerException.class, () -> r.addThemeListener(null));
    }

    @Test
    void themeColoursAreValues() {
        assertEquals(new HudColours(1, 2, 3), new HudColours(1, 2, 3));
        assertNotEquals(new HudColours(1, 2, 3), new HudColours(1, 2, 4));
        assertEquals(0xA0101418, new HudColours(0xA0101418, 0, 0).background());
    }

    @Test
    void theVersionIsReadAtRunTimeNotInlined() throws ReflectiveOperationException {
        assertEquals(3, LdicApi.API_VERSION);
        // A compile-time constant would be copied into callers, which then could not tell an
        // older LDIC from a newer one. A field set by a method call is read from LDIC itself.
        Field f = LdicApi.class.getField("API_VERSION");
        assertEquals(3, f.getInt(null));
        LdicApi.class.getMethod("hud");
        HudRegistry.class.getMethod("place", String.class, float.class, float.class, float.class, float.class);
        HudRegistry.class.getMethod("themeColours");
        HudRegistry.class.getMethod("addThemeListener", Runnable.class);
    }
}
