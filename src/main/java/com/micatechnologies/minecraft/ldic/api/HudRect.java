package com.micatechnologies.minecraft.ldic.api;

/**
 * A rectangle of the in-game HUD in scaled GUI pixels (the coordinates of
 * {@code ScaledResolution}, the ones {@code RenderGameOverlayEvent} draws in), with the origin at
 * the top left of the screen. Immutable.
 *
 * <p>A negative width or height counts as 0, and an empty rectangle reserves nothing.</p>
 */
public final class HudRect {

    private final int x;
    private final int y;
    private final int width;
    private final int height;

    private HudRect(int x, int y, int width, int height) {
        this.x = x;
        this.y = y;
        this.width = Math.max(0, width);
        this.height = Math.max(0, height);
    }

    /** The rectangle with its top-left corner at ({@code x}, {@code y}). */
    public static HudRect of(int x, int y, int width, int height) {
        return new HudRect(x, y, width, height);
    }

    /** The rectangle from ({@code left}, {@code top}) up to, not including, ({@code right}, {@code bottom}). */
    public static HudRect fromEdges(int left, int top, int right, int bottom) {
        return new HudRect(left, top, right - left, bottom - top);
    }

    public int x() {
        return x;
    }

    public int y() {
        return y;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    /** {@code x + width}: the first column right of the rectangle. */
    public int right() {
        return x + width;
    }

    /** {@code y + height}: the first row below the rectangle. */
    public int bottom() {
        return y + height;
    }

    public boolean isEmpty() {
        return width == 0 || height == 0;
    }

    /** This rectangle grown by {@code margin} on every side (shrunk when negative). */
    public HudRect grow(int margin) {
        return new HudRect(x - margin, y - margin, width + 2 * margin, height + 2 * margin);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof HudRect)) {
            return false;
        }
        HudRect r = (HudRect) o;
        return x == r.x && y == r.y && width == r.width && height == r.height;
    }

    @Override
    public int hashCode() {
        return ((x * 31 + y) * 31 + width) * 31 + height;
    }

    @Override
    public String toString() {
        return "HudRect[" + x + ", " + y + ", " + width + "x" + height + "]";
    }
}
