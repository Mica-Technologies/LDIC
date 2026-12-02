package com.micatechnologies.minecraft.ldic.api;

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
 * as the area is free again. Other mods' HUDs are not moved.</p>
 *
 * <p>{@link #reserve} and {@link #release} are safe to call from any thread, at any time. The
 * area supplier is called on the client thread once per frame, before the HUD is drawn, so it
 * must be cheap: return a rectangle you already know, or null when you draw nothing this frame
 * (your HUD is off, a screen is open, the debug screen hides it, ...). If it throws, LDIC logs it
 * once and treats the area as free.</p>
 */
public final class HudRegistry {

    private final Map<String, Supplier<HudRect>> areas = new LinkedHashMap<>();
    /** A copy for the per-frame read: replaced on every change, never modified. */
    private volatile Map<String, Supplier<HudRect>> snapshot = Collections.emptyMap();

    HudRegistry() {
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

    /** Every reservation by id, in the order they were first made. Unmodifiable. */
    public Map<String, Supplier<HudRect>> reservations() {
        return snapshot;
    }
}
