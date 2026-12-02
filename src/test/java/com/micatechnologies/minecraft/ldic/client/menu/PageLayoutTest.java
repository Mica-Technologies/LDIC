package com.micatechnologies.minecraft.ldic.client.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class PageLayoutTest {

    private static final double LINE = 12.5;

    @Test
    void oneLineRowsKeepTheOld26PixelPitch() {
        double[] h = {22, 22, 22, 22, 22};
        // The old count: floor((room + 4) / 26).
        for (double room = 22; room < 140; room += 3) {
            assertEquals(Math.min(5, (int) Math.floor((room + 4) / 26)), PageLayout.fit(h, 0, room), "room " + room);
        }
        assertEquals(52, PageLayout.y(h, 0, 2), 1e-9);
    }

    @Test
    void aWrappedRowIsTallerAndPushesTheRowsBelowDown() {
        double[] h = {22, PageLayout.height(3, LINE), 22};
        assertEquals(47, h[1], 1e-9);
        assertEquals(26, PageLayout.y(h, 0, 1), 1e-9);
        assertEquals(26 + 47 + 4, PageLayout.y(h, 0, 2), 1e-9);
        assertEquals(2, PageLayout.fit(h, 0, 80));
        assertEquals(3, PageLayout.fit(h, 0, 101));
    }

    @Test
    void scrollingStopsWithTheLastRowInViewAndMoreIsFalseThere() {
        double[] h = new double[10];
        java.util.Arrays.fill(h, 22);
        h[9] = PageLayout.height(2, LINE);
        // 100 px: four one-line rows, or the two-line last row and two above it.
        int max = PageLayout.maxScroll(h, 100);
        assertEquals(7, max);
        int fit = PageLayout.fit(h, max, 100);
        assertEquals(3, fit);
        assertEquals(h.length, max + fit);
    }

    @Test
    void aRowTallerThanTheViewStillShows() {
        double[] h = {22, PageLayout.height(20, LINE)};
        assertEquals(1, PageLayout.fit(h, 1, 100));
        assertEquals(1, PageLayout.maxScroll(h, 100));
        assertEquals(0, PageLayout.maxScroll(new double[] {22, 22}, 100));
    }
}
