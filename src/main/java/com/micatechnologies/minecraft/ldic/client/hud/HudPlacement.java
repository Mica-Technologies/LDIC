package com.micatechnologies.minecraft.ldic.client.hud;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The frame-to-frame state of the HUD placement: the boxes HUDs reported while drawing, and the
 * offsets each one draws at. Pure Java, so it can be tested without the game; one shared
 * instance ({@link #SHARED}) serves LDIC's own HUD elements and other mods' HUDs
 * ({@code LdicApi.hud().place}) alike, so they are all placed by one {@link HudAvoidance#solve}
 * and never pushed on top of each other.
 *
 * <p>A frame goes: {@link #update} at its start (render tick start), which places everything
 * from the boxes reported before; then the HUDs draw, each reading its offset ({@link #dx},
 * {@link #dy}) and reporting where its player put it ({@link #report}). A box reported in one
 * frame is used from the next frame on, so a HUD's offset is one frame behind its box.</p>
 *
 * <p>A HUD that stops reporting keeps its box, and stays an obstacle for the others, until it has
 * not reported for {@link #FORGET_MS} of drawing time. Time only counts in frames in which some
 * HUD reported: while the HUD is not drawn at all (F1, a screen that hides it, the HUD editor)
 * nothing is forgotten, so the first frame drawn after it is already placed. And a HUD that is
 * redrawn less often than the others (a cached HUD pass) keeps its place between its draws.</p>
 *
 * <p>Not thread-safe: client thread only.</p>
 */
public final class HudPlacement {

    /** How long a HUD that stopped reporting still counts, in milliseconds of drawing time. */
    public static final long FORGET_MS = 500;
    /**
     * The most one frame adds to the drawing time, so a single long frame (a lag spike) cannot
     * forget the HUDs that happened not to draw in it.
     */
    static final long MAX_FRAME_MS = 50;

    /** The one used in the game. */
    public static final HudPlacement SHARED = new HudPlacement();

    private static final class Entry {
        float x;
        float y;
        float w;
        float h;
        /** Drawing time of the last report. */
        long seen;
        /** Reported since the last {@link #update}. */
        boolean fresh;
        /** This frame's offset. */
        float dx;
        float dy;
    }

    /** Every known HUD by key, in the order first reported. */
    private final Map<Object, Entry> entries = new LinkedHashMap<>();
    /** Other mods' HUDs: one key object per id, so their keys never equal an LDIC element. */
    private final Map<String, Object> externalKeys = new HashMap<>();
    private boolean anyFresh;
    /** Milliseconds counted only across frames in which some HUD reported. */
    private long drawingTime;
    private long lastNow = Long.MIN_VALUE;

    public HudPlacement() {
    }

    /** Offset to draw {@code key} at along x this frame; 0 when it stays. */
    public float dx(Object key) {
        Entry e = entries.get(key);
        return e == null ? 0 : e.dx;
    }

    /** Offset to draw {@code key} at along y this frame; 0 when it stays. */
    public float dy(Object key) {
        Entry e = entries.get(key);
        return e == null ? 0 : e.dy;
    }

    /** {@code key} is drawn this frame; its box as the player placed it (before any offset). */
    public void report(Object key, float x, float y, float w, float h) {
        Entry e = entries.get(key);
        if (e == null) {
            e = new Entry();
            entries.put(key, e);
        }
        e.x = x;
        e.y = y;
        e.w = w;
        e.h = h;
        e.fresh = true;
        anyFresh = true;
    }

    /**
     * Another mod's HUD, by id: reports its box for the next frames and answers this frame's
     * offset as {@code {dx, dy}}.
     */
    public float[] place(String id, float x, float y, float w, float h) {
        Object key = externalKeys.get(id);
        if (key == null) {
            key = new Object();
            externalKeys.put(id, key);
        }
        report(key, x, y, w, h);
        Entry e = entries.get(key);
        return new float[] {e.dx, e.dy};
    }

    /** Whether any HUD's box is known; until then reserved areas need not be read. */
    public boolean isEmpty() {
        return entries.isEmpty();
    }

    /**
     * Starts a frame: forgets HUDs that stopped reporting and places the rest clear of
     * {@code areas}.
     *
     * @param nowMs  a millisecond clock (only differences count)
     */
    public void update(long nowMs, float screenW, float screenH, List<HudAvoidance.Box> areas) {
        if (anyFresh) {
            if (lastNow != Long.MIN_VALUE) {
                drawingTime += Math.max(0, Math.min(MAX_FRAME_MS, nowMs - lastNow));
            }
            for (Iterator<Entry> it = entries.values().iterator(); it.hasNext(); ) {
                Entry e = it.next();
                if (e.fresh) {
                    e.seen = drawingTime;
                    e.fresh = false;
                } else if (drawingTime - e.seen > FORGET_MS) {
                    it.remove();
                }
            }
            anyFresh = false;
        }
        lastNow = nowMs;

        if (areas.isEmpty()) {
            for (Entry e : entries.values()) {
                e.dx = 0;
                e.dy = 0;
            }
            return;
        }
        List<Entry> list = new ArrayList<>(entries.values());
        List<HudAvoidance.Element> elements = new ArrayList<>(list.size());
        for (Entry e : list) {
            elements.add(new HudAvoidance.Element(new HudAvoidance.Box(e.x, e.y, e.w, e.h),
                HudAvoidance.sign(e.dx), HudAvoidance.sign(e.dy)));
        }
        float[] out = HudAvoidance.solve(screenW, screenH, areas, elements);
        for (int i = 0; i < list.size(); i++) {
            Entry e = list.get(i);
            e.dx = out[2 * i];
            e.dy = out[2 * i + 1];
        }
    }

    /** Every known HUD's key, for tests. */
    List<Object> keys() {
        return Collections.unmodifiableList(new ArrayList<>(entries.keySet()));
    }
}
