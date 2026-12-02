package com.micatechnologies.minecraft.ldic.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.micatechnologies.minecraft.ldic.client.hud.presets.HudLayouts;
import com.google.gson.JsonParser;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class SumMigrationTest {

    private static final List<String> HUDS = Arrays.asList("coordsHud", "fpsHud");
    private static final List<String> PRESETS = Arrays.asList("stylePresetIndex", "layoutPresetIndex");

    private static JsonObject json(String s) {
        return new JsonParser().parse(s).getAsJsonObject();
    }

    @Test
    void anOldSumJsonMovesItsHudsAndItsPresets() {
        JsonObject to = SumMigration.hudSettings(json(
                "{\"coordsHud\": {\"enabled\": true}, \"stylePresetIndex\": 3, \"layoutPresetIndex\": 1,"
                        + " \"sumOnly\": 7}"), HUDS, PRESETS);
        assertEquals(3, to.size());
        assertTrue(to.get("coordsHud").getAsJsonObject().get("enabled").getAsBoolean());
        assertEquals(3, to.get("stylePresetIndex").getAsInt());
        assertEquals(1, to.get("layoutPresetIndex").getAsInt());
    }

    @Test
    void aNewSumJsonWithOnlyPresetIndicesMigratesNothing() {
        // A SUM newer than the move still saves preset indices for its own HUDs; copying only
        // those would leave every LDIC HUD off at its default spot.
        assertNull(SumMigration.hudSettings(json("{\"stylePresetIndex\": 8, \"layoutPresetIndex\": 2}"),
                HUDS, PRESETS));
        assertNull(SumMigration.hudSettings(json("{}"), HUDS, PRESETS));
    }

    @Test
    void aFirstBootStartsOnSumsPresetsAndOnTheDefaultsWithoutThem() {
        int alto = HudLayouts.indexOf(HudLayouts.FRESH_INSTALL);
        int explorer2 = HudLayouts.indexOf("Explorer 2 (SUM)");
        JsonObject saved = json("{\"stylePresetIndex\": 8, \"layoutPresetIndex\": " + explorer2 + "}");
        assertEquals(explorer2, SumMigration.presetIndex(saved, "layoutPresetIndex", 19, alto));
        assertEquals(8, SumMigration.presetIndex(saved, "stylePresetIndex", 11, 6));
        // sum.json without the index: SUM is on its own default, Alto Compact now.
        assertEquals(alto, SumMigration.presetIndex(json("{\"stylePresetIndex\": 8}"), "layoutPresetIndex", 19, alto));
        // No sum.json (a fresh install).
        assertEquals(alto, SumMigration.presetIndex(null, "layoutPresetIndex", 19, alto));
        // Out of range, fractional or not a number: the default.
        for (String bad : new String[] {"19", "-1", "2.5", "\"15\"", "null", "[]"}) {
            assertEquals(alto, SumMigration.presetIndex(json("{\"layoutPresetIndex\": " + bad + "}"),
                    "layoutPresetIndex", 19, alto), bad);
        }
    }
}
