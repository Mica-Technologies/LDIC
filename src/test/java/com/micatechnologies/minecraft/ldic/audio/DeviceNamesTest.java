package com.micatechnologies.minecraft.ldic.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class DeviceNamesTest {

    /** What Minecraft's OpenAL Soft 1.15.1 returned on a real machine: default first, then again in its place. */
    private static final String ALC_LIST = "SteelSeries Sonar - Gaming (SteelSeries Sonar Virtual Audio Device)\0"
            + "Headphones (Arctis Nova Pro Wireless)\0"
            + "Digital Output (Realtek USB2.0 Audio)\0"
            + "SteelSeries Sonar - Gaming (SteelSeries Sonar Virtual Audio Device)\0\0";

    /** Java Sound's playback mixers on the same machine (DirectSound, then truncated port mixers). */
    private static final List<String> MIXERS = Arrays.asList(
            "Primary Sound Driver",
            "SteelSeries Sonar - Gaming (SteelSeries Sonar Virtual Audio Device)",
            "Headphones (Arctis Nova Pro Wireless)",
            "Digital Output (Realtek USB2.0 Audio)",
            "Port LG ULTRAGEAR (NVIDIA High Defin");

    @Test
    void listDropsRepeatsAndStopsAtTheEmptyName() {
        assertEquals(Arrays.asList(
                "SteelSeries Sonar - Gaming (SteelSeries Sonar Virtual Audio Device)",
                "Headphones (Arctis Nova Pro Wireless)",
                "Digital Output (Realtek USB2.0 Audio)"), DeviceNames.parseList(ALC_LIST));
    }

    @Test
    void listOfNothing() {
        assertTrue(DeviceNames.parseList(null).isEmpty());
        assertTrue(DeviceNames.parseList("").isEmpty());
        assertTrue(DeviceNames.parseList("\0\0").isEmpty());
    }

    @Test
    void listWithGarbageAfterTheEnd() {
        assertEquals(Arrays.asList("A device name"), DeviceNames.parseList("A device name\0\0left over\0"));
    }

    @Test
    void sameNameMatches() {
        assertEquals(2, DeviceNames.matchMixer("Headphones (Arctis Nova Pro Wireless)", MIXERS));
    }

    @Test
    void newerOpenAlPrefixIsIgnored() {
        assertEquals(2, DeviceNames.matchMixer("OpenAL Soft on Headphones (Arctis Nova Pro Wireless)", MIXERS));
    }

    @Test
    void caseDoesNotMatter() {
        assertEquals(3, DeviceNames.matchMixer("digital output (realtek usb2.0 audio)", MIXERS));
    }

    @Test
    void longPrefixMatchesACutName() {
        List<String> cut = Arrays.asList("Primary Sound Driver", "LG ULTRAGEAR (NVIDIA High Defin");
        assertEquals(1, DeviceNames.matchMixer("LG ULTRAGEAR (NVIDIA High Definition Audio)", cut));
    }

    @Test
    void shortPrefixDoesNotMatch() {
        assertEquals(-1, DeviceNames.matchMixer("Speakers (USB Audio)", Arrays.asList("Speakers")));
    }

    @Test
    void noMatch() {
        assertEquals(-1, DeviceNames.matchMixer("Something else entirely", MIXERS));
        assertEquals(-1, DeviceNames.matchMixer(null, MIXERS));
        assertEquals(-1, DeviceNames.matchMixer("", MIXERS));
    }

    @Test
    void shorten() {
        assertEquals("Headphones", DeviceNames.shorten("Headphones", 20));
        assertEquals("Headphones (Arcti...", DeviceNames.shorten("Headphones (Arctis Nova Pro Wireless)", 20));
        assertEquals("", DeviceNames.shorten(null, 20));
    }
}
