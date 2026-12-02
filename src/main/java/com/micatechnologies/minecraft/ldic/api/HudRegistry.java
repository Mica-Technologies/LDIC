package com.micatechnologies.minecraft.ldic.api;

import com.micatechnologies.minecraft.ldic.client.hud.HudPlacement;
import com.micatechnologies.minecraft.ldic.client.hud.HudThemeColours;
import com.micatechnologies.minecraft.ldic.client.hud.HudThemeListeners;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Areas of the in-game HUD that other mods draw in, which LDIC's own HUD elements keep out of.
 * Get it from {@link LdicApi#hud()}.
 *
 * <p>A mod that draws something fixed on the HUD (a minimap in a corner, say) reserves its area
 * here. LDIC's HUD elements are placed by the player, so one can sit where the mod draws; while
 * an area is reserved, LDIC draws any of its elements that would overlap it at the nearest free
 * spot instead: beside it or above or below it, on the screen, clear of LDIC's other elements.
 * The player's saved positions never change, and an element goes back to its own place as soon
 * as the area is free again.</p>
 *
 * <p>Another mod's movable HUD (a OneConfig HUD the player places, say) can take part in the same
 * placement with {@link #place}: it then moves clear of reserved areas just like LDIC's elements,
 * together with them, and LDIC's elements and it never get pushed on top of each other. HUDs that
 * do not call {@link #place} are not moved.</p>
 *
 * <p>{@link #reserve} and {@link #release} are safe to call from any thread, at any time. The
 * area supplier is called on the client thread once per frame, before the HUD is drawn, so it
 * must be cheap: return a rectangle you already know, or null when you draw nothing this frame
 * (your HUD is off, a screen is open, the debug screen hides it, ...). If it throws, LDIC logs it
 * once and treats the area as free. {@link #place} is for the client thread only.</p>
 */
public final class HudRegistry {

    private final Map<String, Supplier<HudRect>> areas = new LinkedHashMap<>();
    /** A copy for the per-frame read: replaced on every change, never modified. */
    private volatile Map<String, Supplier<HudRect>> snapshot = Collections.emptyMap();
    private final HudPlacement placement;
    private final HudThemeListeners themeListeners;

    HudRegistry() {
        this(HudPlacement.SHARED, HudThemeListeners.SHARED);
    }

    HudRegistry(HudPlacement placement, HudThemeListeners themeListeners) {
        this.placement = placement;
        this.themeListeners = themeListeners;
    }

    /**
     * Reserves an area of the HUD, read every frame from {@code area} in scaled GUI pixels (null
     * or an empty rectangle reserves nothing that frame). Include any margin you want kept
     * clear, such as a panel's border. Reserving an id again replaces its supplier.
     *
     * @param id    the reservation's id; use {@code modid:name}
     * @param area  where your HUD is this frame, or null
     */
    public synchronized void reserve(String id, Supplier<HudRect> area) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(area, "area");
        if (id.isEmpty()) {
            throw new IllegalArgumentException("A reservation needs an id");
        }
        areas.put(id, area);
        snapshot = Collections.unmodifiableMap(new LinkedHashMap<>(areas));
    }

    /** Ends a reservation; returns whether it was there. */
    public synchronized boolean release(String id) {
        if (areas.remove(id) == null) {
            return false;
        }
        snapshot = Collections.unmodifiableMap(new LinkedHashMap<>(areas));
        return true;
    }

    /**
     * Where to draw a movable HUD of your own this frame, so it keeps out of the reserved areas
     * the way LDIC's HUD elements do, placed together with them. Since API version 3.
     *
     * <p>Call it once in every frame in which your HUD draws, before drawing it, with the box the
     * player put it at (its saved position and its size, in scaled GUI pixels), and draw it, its
     * background included, moved by the answer. The box you pass is used from the next frame on,
     * so the answer is one frame behind it; a HUD that stops calling is forgotten after half a
     * second of drawn frames. Do not call it, and do not move your HUD, on OneConfig's Edit HUD
     * screen (where OneConfig passes {@code example = true}), so the player always edits the
     * saved position. Nothing is saved: your HUD goes back to its own place as soon as the area is
     * free again.</p>
     *
     * <p>Client thread only.</p>
     *
     * @param id      your HUD's id, the same every frame; use {@code modid:name}
     * @param x       the left edge the player put your HUD at
     * @param y       the top edge the player put your HUD at
     * @param width   your HUD's width as drawn, background included
     * @param height  your HUD's height as drawn, background included
     * @return the offset to add to x and y this frame; {@link HudOffset#NONE} when it stays
     */
    public HudOffset place(String id, float x, float y, float width, float height) {
        Objects.requireNonNull(id, "id");
        if (id.isEmpty()) {
            throw new IllegalArgumentException("A HUD needs an id");
        }
        float[] o = placement.place(id, x, y, width, height);
        return HudOffset.of(o[0], o[1]);
    }

    /**
     * The current menu theme's HUD colours, the ones LDIC's "Theme" HUD style uses, so your HUDs
     * can match it. Since API version 3. Client thread only; read them again after a
     * {@linkplain #addThemeListener theme change}.
     */
    public HudColours themeColours() {
        int[] c = HudThemeColours.colours();
        return new HudColours(c[0], c[1], c[2]);
    }

    /**
     * Runs {@code listener} on the client thread each time a menu theme is loaded (the player
     * picks another one, or resources reload), after LDIC's own HUDs under the "Theme" style have
     * taken the new colours; read {@link #themeColours} in it. Adding the same listener again
     * does nothing. If it throws, LDIC logs it once and goes on. Safe to call from any thread.
     * Since API version 3.
     */
    public void addThemeListener(Runnable listener) {
        Objects.requireNonNull(listener, "listener");
        themeListeners.add(listener);
    }

    /** Removes a listener added with {@link #addThemeListener}; returns whether it was there. */
    public boolean removeThemeListener(Runnable listener) {
        return themeListeners.remove(listener);
    }

    /** Every reservation by id, in the order they were first made. Unmodifiable. */
    public Map<String, Supplier<HudRect>> reservations() {
        return snapshot;
    }
}
