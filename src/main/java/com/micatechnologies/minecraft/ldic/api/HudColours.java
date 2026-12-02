package com.micatechnologies.minecraft.ldic.api;

/**
 * The HUD colours of the current menu theme, as ARGB ints: what LDIC's "Theme" HUD style and its
 * drawn HUDs use. Read them with {@link HudRegistry#themeColours}. Immutable. Since API version 3.
 */
public final class HudColours {

    private final int background;
    private final int text;
    private final int accent;

    HudColours(int background, int text, int accent) {
        this.background = background;
        this.text = text;
        this.accent = accent;
    }

    /** A panel's background, usually translucent (the theme's {@code hud_background}). */
    public int background() {
        return background;
    }

    /** Text, opaque (the theme's {@code hud_text}). */
    public int text() {
        return text;
    }

    /** Highlights, opaque (the theme's {@code hud_accent}, else its {@code accent}). */
    public int accent() {
        return accent;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof HudColours)) {
            return false;
        }
        HudColours c = (HudColours) o;
        return background == c.background && text == c.text && accent == c.accent;
    }

    @Override
    public int hashCode() {
        return (background * 31 + text) * 31 + accent;
    }

    @Override
    public String toString() {
        return String.format("HudColours[background=%08X, text=%08X, accent=%08X]", background, text, accent);
    }
}
