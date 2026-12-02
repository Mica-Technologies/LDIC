package com.micatechnologies.minecraft.ldic.client.hud;

import com.micatechnologies.minecraft.ldic.Ldic;
import com.micatechnologies.minecraft.ldic.api.HudRect;
import com.micatechnologies.minecraft.ldic.api.LdicApi;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * Keeps LDIC's HUD elements out of the areas other mods reserve ({@code LdicApi.hud()}). Names no
 * OneConfig type, so it is registered whether or not OneConfig is installed.
 *
 * <p>Once per frame, before anything draws, it reads the reserved areas (each mod's supplier,
 * guarded) and places the elements with {@link HudAvoidance} from the boxes they reported while
 * drawing the frame before. While drawing, each element asks for its offset ({@link #dx},
 * {@link #dy}) and reports where the player put it ({@link #report}). The saved positions are
 * never touched. Client thread only.</p>
 */
public final class HudReservations {

    private static final Set<String> FAILED = new HashSet<>();

    /** This frame's reports, filled while drawing: element -> {x, y, w, h}. */
    private static Map<Object, float[]> reported = new IdentityHashMap<>();
    /** Last frame's reports, the input of this frame's placement. */
    private static Map<Object, float[]> previous = new IdentityHashMap<>();
    /** This frame's offsets: element -> {dx, dy}. Empty when nothing is reserved. */
    private static final Map<Object, float[]> offsets = new IdentityHashMap<>();

    public HudReservations() {
    }

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            update();
        }
    }

    /** Offset to draw {@code element} at along x this frame; 0 when it stays. */
    public static float dx(Object element) {
        float[] o = offsets.isEmpty() ? null : offsets.get(element);
        return o == null ? 0 : o[0];
    }

    /** Offset to draw {@code element} at along y this frame; 0 when it stays. */
    public static float dy(Object element) {
        float[] o = offsets.isEmpty() ? null : offsets.get(element);
        return o == null ? 0 : o[1];
    }

    /** An element drew this frame; its box as the player placed it (before any offset). */
    public static void report(Object element, float x, float y, float w, float h) {
        reported.put(element, new float[] {x, y, w, h});
    }

    private static void update() {
        // Swap: what was drawn last frame is the input now; this frame's reports start empty. A
        // frame in which no element drew (HUD hidden, a cached HUD pass) keeps the boxes from
        // before, so the next frame that draws is already placed.
        if (!reported.isEmpty()) {
            Map<Object, float[]> swap = previous;
            previous = reported;
            reported = swap;
            reported.clear();
        }

        // Until an element has drawn (none enabled, no OneConfig) the mods' suppliers are not called.
        List<HudAvoidance.Box> areas = previous.isEmpty() ? Collections.emptyList() : reservedAreas();
        if (areas.isEmpty()) {
            offsets.clear();
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        ScaledResolution res = new ScaledResolution(mc);
        List<Object> keys = new ArrayList<>(previous.size());
        List<HudAvoidance.Element> elements = new ArrayList<>(previous.size());
        for (Map.Entry<Object, float[]> e : previous.entrySet()) {
            float[] r = e.getValue();
            float[] last = offsets.get(e.getKey());
            int dirX = last == null ? 0 : HudAvoidance.sign(last[0]);
            int dirY = last == null ? 0 : HudAvoidance.sign(last[1]);
            keys.add(e.getKey());
            elements.add(new HudAvoidance.Element(new HudAvoidance.Box(r[0], r[1], r[2], r[3]), dirX, dirY));
        }
        float[] out = HudAvoidance.solve(res.getScaledWidth(), res.getScaledHeight(), areas, elements);
        offsets.clear();
        for (int i = 0; i < keys.size(); i++) {
            if (out[2 * i] != 0 || out[2 * i + 1] != 0) {
                offsets.put(keys.get(i), new float[] {out[2 * i], out[2 * i + 1]});
            }
        }
    }

    /** Every non-empty reserved area this frame. A supplier that throws is logged once and skipped. */
    private static List<HudAvoidance.Box> reservedAreas() {
        Map<String, Supplier<HudRect>> all = LdicApi.hud().reservations();
        if (all.isEmpty()) {
            return Collections.emptyList();
        }
        List<HudAvoidance.Box> out = new ArrayList<>(all.size());
        for (Map.Entry<String, Supplier<HudRect>> e : all.entrySet()) {
            HudRect r;
            try {
                r = e.getValue().get();
            } catch (RuntimeException | LinkageError t) {
                if (FAILED.add(e.getKey())) {
                    Ldic.LOGGER.error("LDIC: the HUD area '{}' failed; treating it as free", e.getKey(), t);
                }
                continue;
            }
            if (r != null && !r.isEmpty()) {
                out.add(new HudAvoidance.Box(r.x(), r.y(), r.width(), r.height()));
            }
        }
        return out;
    }
}
