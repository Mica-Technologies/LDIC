package com.micatechnologies.minecraft.ldic.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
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
}
