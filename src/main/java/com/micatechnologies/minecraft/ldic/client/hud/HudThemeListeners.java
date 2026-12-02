package com.micatechnologies.minecraft.ldic.client.hud;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;

/**
 * Other mods' listeners for a change of the HUD theme colours ({@code LdicApi.hud()
 * .addThemeListener}). Pure, so it is tested without the game.
 */
public final class HudThemeListeners {

    /** The one used in the game. */
    public static final HudThemeListeners SHARED = new HudThemeListeners();

    private final CopyOnWriteArrayList<Runnable> listeners = new CopyOnWriteArrayList<>();
    /** Listeners that threw, reported once each. */
    private final Set<Runnable> failed = Collections.newSetFromMap(new IdentityHashMap<>());

    public HudThemeListeners() {
    }

    /** Adds {@code listener}; adding one that is already there does nothing. */
    public void add(Runnable listener) {
        listeners.addIfAbsent(listener);
    }

    /** Removes {@code listener}; returns whether it was there. */
    public boolean remove(Runnable listener) {
        return listeners.remove(listener);
    }

    /**
     * Runs every listener in the order added. One that throws is reported to {@code onError} the
     * first time only, and the others still run.
     */
    public void fire(BiConsumer<Runnable, Throwable> onError) {
        for (Runnable r : listeners) {
            try {
                r.run();
            } catch (RuntimeException | LinkageError t) {
                boolean first;
                synchronized (failed) {
                    first = failed.add(r);
                }
                if (first) {
                    onError.accept(r, t);
                }
            }
        }
    }
}
