package com.micatechnologies.minecraft.ldic.client.hud;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Where LDIC's HUD elements draw while other mods reserve areas of the HUD
 * ({@code LdicApi.hud()}). Pure Java, in scaled GUI pixels.
 *
 * <p>All elements are placed together. One that overlaps no reserved area stays where the player
 * put it and becomes an obstacle for the others. Each one that does overlap is moved, top to
 * bottom, to the nearest spot on the screen that is clear of the reserved areas, the elements
 * that stay and the ones already moved, so a stack of rows moves as a stack. A straight move
 * (only up/down or only sideways) is tried first, a diagonal one only when no straight one is
 * free. If no spot avoids the other elements, it only avoids the reserved areas; if none does
 * that either, the element stays where it is.</p>
 *
 * <p>Text elements change width from frame to frame. To keep one from flipping between two
 * nearly equal spots, a move in the same direction as last frame's counts {@link #STICKY} pixels
 * shorter.</p>
 */
public final class HudAvoidance {

    /** How much shorter a move in last frame's direction counts. */
    public static final float STICKY = 8f;
    /** Edges this close count as touching, not overlapping. */
    static final float EPS = 0.01f;

    private HudAvoidance() {
    }

    /** An axis-aligned box. */
    public static final class Box {
        public final float x;
        public final float y;
        public final float w;
        public final float h;

        public Box(float x, float y, float w, float h) {
            this.x = x;
            this.y = y;
            this.w = Math.max(0, w);
            this.h = Math.max(0, h);
        }

        boolean overlaps(Box o) {
            return x < o.x + o.w - EPS && o.x < x + w - EPS && y < o.y + o.h - EPS && o.y < y + h - EPS;
        }

        boolean isEmpty() {
            return w <= 0 || h <= 0;
        }

        @Override
        public String toString() {
            return "Box[" + x + ", " + y + ", " + w + "x" + h + "]";
        }
    }

    /**
     * One element: where the player put it, and the direction it moved last frame (the signs of
     * last frame's offset, 0 for none).
     */
    public static final class Element {
        public final Box box;
        public final int lastDirX;
        public final int lastDirY;

        public Element(Box box, int lastDirX, int lastDirY) {
            this.box = box;
            this.lastDirX = lastDirX;
            this.lastDirY = lastDirY;
        }
    }

    /**
     * The offsets to draw each element at: {@code [dx0, dy0, dx1, dy1, ...]}, in the order of
     * {@code elements}; 0, 0 for one that stays.
     */
    public static float[] solve(float screenW, float screenH, List<Box> reserved, List<Element> elements) {
        int n = elements.size();
        float[] out = new float[2 * n];
        List<Box> areas = new ArrayList<>();
        for (Box r : reserved) {
            if (!r.isEmpty()) {
                areas.add(r);
            }
        }
        if (areas.isEmpty() || n == 0) {
            return out;
        }
        List<Box> obstacles = new ArrayList<>(areas);
        List<Integer> moving = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            Box b = elements.get(i).box;
            if (!b.isEmpty() && overlapsAny(b, areas)) {
                moving.add(i);
            } else if (!b.isEmpty()) {
                obstacles.add(b);
            }
        }
        // Top to bottom, then left to right, so a stack keeps its order.
        moving.sort((a, c) -> {
            Box p = elements.get(a).box;
            Box q = elements.get(c).box;
            int k = Float.compare(p.y, q.y);
            if (k == 0) {
                k = Float.compare(p.x, q.x);
            }
            return k != 0 ? k : Integer.compare(a, c);
        });
        for (int i : moving) {
            Element e = elements.get(i);
            Box placed = place(e, screenW, screenH, obstacles);
            if (placed == null) {
                placed = place(e, screenW, screenH, areas);
            }
            if (placed == null) {
                obstacles.add(e.box);
                continue;
            }
            out[2 * i] = placed.x - e.box.x;
            out[2 * i + 1] = placed.y - e.box.y;
            obstacles.add(placed);
        }
        return out;
    }

    /** The nearest free spot for {@code e} among {@code obstacles}, or null. */
    static Box place(Element e, float screenW, float screenH, List<Box> obstacles) {
        Box b = e.box;
        float[] xs = candidates(b.x, b.w, screenW, obstacles, true);
        float[] ys = candidates(b.y, b.h, screenH, obstacles, false);
        Best best = new Best();
        for (float y : ys) {
            consider(e, b.x, y, screenW, screenH, obstacles, best);
        }
        for (float x : xs) {
            consider(e, x, b.y, screenW, screenH, obstacles, best);
        }
        if (best.box == null) {
            for (float x : xs) {
                for (float y : ys) {
                    consider(e, x, y, screenW, screenH, obstacles, best);
                }
            }
        }
        return best.box;
    }

    private static final class Best {
        Box box;
        float cost = Float.MAX_VALUE;
        float sideways = Float.MAX_VALUE;
    }

    private static void consider(Element e, float x, float y, float screenW, float screenH, List<Box> obstacles,
            Best best) {
        Box b = e.box;
        float cx = clamp(x, 0, screenW - b.w);
        float cy = clamp(y, 0, screenH - b.h);
        Box c = new Box(cx, cy, b.w, b.h);
        if (overlapsAny(c, obstacles)) {
            return;
        }
        float dx = cx - b.x;
        float dy = cy - b.y;
        float cost = Math.abs(dx) + Math.abs(dy);
        if ((e.lastDirX != 0 || e.lastDirY != 0) && sign(dx) == e.lastDirX && sign(dy) == e.lastDirY) {
            cost -= STICKY;
        }
        float sideways = Math.abs(dx);
        // Equal cost: the smaller sideways move wins (elements in a column stay in it).
        if (cost < best.cost - EPS || (cost < best.cost + EPS && sideways < best.sideways - EPS)) {
            best.box = c;
            best.cost = cost;
            best.sideways = sideways;
        }
    }

    /** Positions along one axis worth trying: where it is, flush against each obstacle, the screen edges. */
    private static float[] candidates(float at, float size, float screen, List<Box> obstacles, boolean xAxis) {
        float[] out = new float[3 + 2 * obstacles.size()];
        int k = 0;
        out[k++] = at;
        out[k++] = 0;
        out[k++] = screen - size;
        for (Box o : obstacles) {
            float lo = xAxis ? o.x : o.y;
            float len = xAxis ? o.w : o.h;
            out[k++] = lo - size;
            out[k++] = lo + len;
        }
        return Arrays.copyOf(out, k);
    }

    private static boolean overlapsAny(Box b, List<Box> boxes) {
        for (Box o : boxes) {
            if (b.overlaps(o)) {
                return true;
            }
        }
        return false;
    }

    private static float clamp(float v, float lo, float hi) {
        if (hi < lo) {
            return lo;
        }
        return v < lo ? lo : (v > hi ? hi : v);
    }

    /** -1, 0 or 1; offsets under half a pixel count as 0. */
    public static int sign(float v) {
        return v > 0.5f ? 1 : (v < -0.5f ? -1 : 0);
    }
}
