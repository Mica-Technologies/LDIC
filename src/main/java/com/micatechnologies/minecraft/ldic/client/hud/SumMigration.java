package com.micatechnologies.minecraft.ldic.client.hud;

import com.google.gson.JsonObject;
import java.util.Collection;

/**
 * Which of SUM's {@code sum.json} settings move to LDIC's {@code ldic.json} on LDIC's first boot,
 * from the time the HUD elements lived in SUM. Pure, so it is tested without OneConfig.
 */
public final class SumMigration {

    private SumMigration() {
    }

    /**
     * The settings to copy: every HUD key {@code sum} has, plus the {@code extras} (the selected
     * presets) it has, but only when it has at least one HUD key. A {@code sum.json} without HUD
     * keys, as a SUM newer than the move writes, migrates nothing (null); LDIC then applies the
     * presets SUM is on ({@link #presetIndex}) to its own HUDs.
     */
    public static JsonObject hudSettings(JsonObject sum, Collection<String> hudKeys, Collection<String> extras) {
        JsonObject to = new JsonObject();
        for (String k : hudKeys) {
            if (sum.has(k)) {
                to.add(k, sum.get(k));
            }
        }
        if (to.size() == 0) {
            return null;
        }
        for (String k : extras) {
            if (sum.has(k)) {
                to.add(k, sum.get(k));
            }
        }
        return to;
    }

    /**
     * SUM's saved preset index under {@code key} when it is a whole number in {@code [0, count)},
     * else {@code fallback}. The style and layout lists are the same in both mods, index for index,
     * so LDIC starts on the presets SUM is on and the two mods' HUDs land in one layout. A
     * {@code sum.json} without the key means SUM is on its own default, which is LDIC's too.
     */
    public static int presetIndex(JsonObject sum, String key, int count, int fallback) {
        if (sum == null || !sum.has(key) || !sum.get(key).isJsonPrimitive()
                || !sum.get(key).getAsJsonPrimitive().isNumber()) {
            return fallback;
        }
        double v = sum.get(key).getAsDouble();
        if (v != Math.floor(v) || v < 0 || v >= count) {
            return fallback;
        }
        return (int) v;
    }
}
