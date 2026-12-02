package com.micatechnologies.minecraft.ldic.client.hud;

import com.micatechnologies.minecraft.ldic.Ldic;
import com.micatechnologies.minecraft.ldic.api.HudRect;
import com.micatechnologies.minecraft.ldic.api.LdicApi;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * Keeps HUDs out of the areas other mods reserve ({@code LdicApi.hud()}). Names no OneConfig
 * type, so it is registered whether or not OneConfig is installed.
 *
 * <p>Once per frame, before anything draws, it reads the reserved areas (each mod's supplier,
 * guarded) and places every HUD with {@link HudPlacement} from the boxes reported while drawing
 * the frames before: LDIC's own elements and other mods' HUDs that take part through
 * {@code LdicApi.hud().place}. While drawing, each element asks for its offset ({@link #dx},
 * {@link #dy}) and reports where the player put it ({@link #report}). The saved positions are
 * never touched. Client thread only.</p>
 */
public final class HudReservations {

    private static final Set<String> FAILED = new HashSet<>();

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
        return HudPlacement.SHARED.dx(element);
    }

    /** Offset to draw {@code element} at along y this frame; 0 when it stays. */
    public static float dy(Object element) {
        return HudPlacement.SHARED.dy(element);
    }

    /** An element drew this frame; its box as the player placed it (before any offset). */
    public static void report(Object element, float x, float y, float w, float h) {
        HudPlacement.SHARED.report(element, x, y, w, h);
    }

    private static void update() {
        HudPlacement placement = HudPlacement.SHARED;
        // Until a HUD has drawn (none enabled, no OneConfig) the mods' suppliers are not called.
        List<HudAvoidance.Box> areas = placement.isEmpty() ? Collections.emptyList() : reservedAreas();
        ScaledResolution res = new ScaledResolution(Minecraft.getMinecraft());
        placement.update(System.nanoTime() / 1_000_000L, res.getScaledWidth(), res.getScaledHeight(), areas);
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
