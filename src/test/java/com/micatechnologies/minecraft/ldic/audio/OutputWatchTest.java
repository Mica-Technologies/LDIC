package com.micatechnologies.minecraft.ldic.audio;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class OutputWatchTest {

    private static final String SONAR = "SteelSeries Sonar - Gaming (SteelSeries Sonar Virtual Audio Device)";
    private static final String HEADPHONES = "Headphones (Arctis Nova Pro Wireless)";
    private static final List<String> BOTH = Arrays.asList(SONAR, HEADPHONES);

    @Test
    void steadyStateNeverRestarts() {
        OutputWatch w = new OutputWatch();
        for (int i = 0; i < 10; i++) {
            assertNull(w.check(null, SONAR, SONAR, BOTH, true, 60_000 + i * 2_000L));
        }
    }

    @Test
    void defaultChangeRestartsOnTheSecondCheck() {
        OutputWatch w = new OutputWatch();
        assertNull(w.check(null, SONAR, HEADPHONES, BOTH, true, 60_000));
        assertNotNull(w.check(null, SONAR, HEADPHONES, BOTH, true, 62_000));
    }

    @Test
    void oneFlickerOfTheDefaultIsIgnored() {
        OutputWatch w = new OutputWatch();
        assertNull(w.check(null, SONAR, HEADPHONES, BOTH, true, 60_000));
        assertNull(w.check(null, SONAR, SONAR, BOTH, true, 62_000));
        assertNull(w.check(null, SONAR, HEADPHONES, BOTH, true, 64_000));
    }

    @Test
    void chosenDeviceIgnoresDefaultChanges() {
        OutputWatch w = new OutputWatch();
        for (int i = 0; i < 5; i++) {
            assertNull(w.check(HEADPHONES, HEADPHONES, SONAR, BOTH, true, 60_000 + i * 2_000L));
        }
    }

    @Test
    void chosenDeviceComingBackRestarts() {
        OutputWatch w = new OutputWatch();
        List<String> sonarOnly = Collections.singletonList(SONAR);
        // Unplugged: the game fell back to the default, which is right while it is away.
        assertNull(w.check(HEADPHONES, SONAR, SONAR, sonarOnly, true, 60_000));
        assertNull(w.check(HEADPHONES, SONAR, SONAR, sonarOnly, true, 62_000));
        assertNull(w.check(HEADPHONES, SONAR, SONAR, BOTH, true, 64_000));
        assertNotNull(w.check(HEADPHONES, SONAR, SONAR, BOTH, true, 66_000));
    }

    @Test
    void disconnectRestarts() {
        OutputWatch w = new OutputWatch();
        assertNull(w.check(null, HEADPHONES, SONAR, Collections.singletonList(SONAR), false, 60_000));
        assertNotNull(w.check(null, HEADPHONES, SONAR, Collections.singletonList(SONAR), false, 62_000));
    }

    @Test
    void nothingWhileTheSoundIsDown() {
        OutputWatch w = new OutputWatch();
        assertNull(w.check(null, null, HEADPHONES, BOTH, true, 60_000));
        assertNull(w.check(null, null, HEADPHONES, BOTH, true, 62_000));
    }

    @Test
    void restartsKeepAGap() {
        OutputWatch w = new OutputWatch();
        w.check(null, SONAR, HEADPHONES, BOTH, true, 60_000);
        assertNotNull(w.check(null, SONAR, HEADPHONES, BOTH, true, 62_000));
        // The restart opened the right device, then the default moved straight back.
        w.check(null, null, SONAR, BOTH, true, 63_000);
        assertNull(w.check(null, HEADPHONES, SONAR, BOTH, true, 64_000));
        assertNull(w.check(null, HEADPHONES, SONAR, BOTH, true, 66_000));
        assertNotNull(w.check(null, HEADPHONES, SONAR, BOTH, true, 72_000));
    }

    @Test
    void aDeviceThatWouldNotOpenIsNotRetriedUntilTheListChanges() {
        OutputWatch w = new OutputWatch();
        w.check(null, SONAR, HEADPHONES, BOTH, true, 60_000);
        assertNotNull(w.check(null, SONAR, HEADPHONES, BOTH, true, 62_000));
        w.check(null, null, HEADPHONES, BOTH, true, 63_000);
        // OpenAL fell back to Sonar: the headphones would not open.
        for (int i = 0; i < 10; i++) {
            assertNull(w.check(null, SONAR, HEADPHONES, BOTH, true, 80_000 + i * 2_000L));
        }
        List<String> more = Arrays.asList(SONAR, HEADPHONES, "Speakers (Realtek(R) Audio)");
        assertNull(w.check(null, SONAR, HEADPHONES, more, true, 110_000));
        assertNotNull(w.check(null, SONAR, HEADPHONES, more, true, 112_000));
    }

    @Test
    void openAlPrefixOnTheOpenDevice() {
        OutputWatch w = new OutputWatch();
        for (int i = 0; i < 5; i++) {
            assertNull(w.check(null, "OpenAL Soft on " + SONAR, "OpenAL Soft on " + SONAR, BOTH, true, 60_000 + i * 2_000L));
        }
    }

    @Test
    void aRestartThePlayerAskedForCountsForTheGap() {
        OutputWatch w = new OutputWatch();
        w.restarted(HEADPHONES, 60_000);
        w.check(null, null, SONAR, BOTH, true, 61_000);
        w.check(null, HEADPHONES, SONAR, BOTH, true, 62_000);
        assertNull(w.check(null, HEADPHONES, SONAR, BOTH, true, 64_000));
        assertNotNull(w.check(null, HEADPHONES, SONAR, BOTH, true, 70_000));
    }
}
