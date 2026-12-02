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
     * keys, as a SUM newer than the move writes, migrates nothing (null), so LDIC's default presets
     * apply as on a fresh install; its preset indices then only describe SUM's own HUDs.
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
}
