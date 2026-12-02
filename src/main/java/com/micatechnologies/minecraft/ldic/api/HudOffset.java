package com.micatechnologies.minecraft.ldic.api;

/**
 * How far to draw a HUD from where the player put it this frame, in scaled GUI pixels: the answer
 * of {@link HudRegistry#place}. Immutable. Since API version 3.
 */
public final class HudOffset {

    /** No move: draw where the player put it. */
    public static final HudOffset NONE = new HudOffset(0, 0);

    private final float x;
    private final float y;

    private HudOffset(float x, float y) {
        this.x = x;
        this.y = y;
    }

    static HudOffset of(float x, float y) {
        return x == 0 && y == 0 ? NONE : new HudOffset(x, y);
    }

    /** Add to the x the HUD is drawn at. */
    public float x() {
        return x;
    }

    /** Add to the y the HUD is drawn at. */
    public float y() {
        return y;
    }

    /** Whether the HUD stays where the player put it. */
    public boolean isNone() {
        return x == 0 && y == 0;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof HudOffset)) {
            return false;
        }
        HudOffset h = (HudOffset) o;
        return Float.compare(x, h.x) == 0 && Float.compare(y, h.y) == 0;
    }

    @Override
    public int hashCode() {
        return Float.floatToIntBits(x) * 31 + Float.floatToIntBits(y);
    }

    @Override
    public String toString() {
        return "HudOffset[" + x + ", " + y + "]";
    }
}
