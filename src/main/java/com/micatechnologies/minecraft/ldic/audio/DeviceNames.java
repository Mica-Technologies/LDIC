package com.micatechnologies.minecraft.ldic.audio;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Sound device names as OpenAL and Java Sound give them, and matching one to the other.
 *
 * <p>Minecraft's OpenAL Soft (1.15.1) names a Windows output the way DirectSound does
 * ({@code Headphones (Arctis Nova Pro Wireless)}), and Java Sound's DirectSound mixers carry the
 * same name. Newer OpenAL Soft builds put {@code OpenAL Soft on } in front, which is removed
 * before matching. Java Sound's port mixers cut names to 31 characters, so a name that is a
 * prefix of the other counts too, when nothing matches in full.</p>
 */
public final class DeviceNames {

    /** What newer OpenAL Soft builds put in front of a device name. */
    static final String OPENAL_PREFIX = "OpenAL Soft on ";
    /** The shortest prefix that counts as a match, so "Speakers" never matches "Speakers (USB)". */
    static final int MIN_PREFIX = 20;

    private DeviceNames() {
    }

    /**
     * An ALC device list: names separated by NUL, ended by an empty name. Blank names and
     * repeats are dropped (OpenAL Soft lists the default device first and again in its place).
     */
    public static List<String> parseList(String list) {
        Set<String> out = new LinkedHashSet<>();
        if (list != null) {
            for (String s : list.split("\0", -1)) {
                if (s.isEmpty()) {
                    break;
                }
                if (!s.trim().isEmpty()) {
                    out.add(s);
                }
            }
        }
        return new ArrayList<>(out);
    }

    /** A device name without OpenAL Soft's prefix. */
    public static String bare(String name) {
        if (name == null) {
            return null;
        }
        return name.startsWith(OPENAL_PREFIX) ? name.substring(OPENAL_PREFIX.length()) : name;
    }

    /**
     * The position in {@code mixers} of the Java Sound mixer that is the OpenAL device
     * {@code device}, or -1: the same name, then the same name in any case, then a long enough
     * prefix of one another.
     */
    public static int matchMixer(String device, List<String> mixers) {
        String d = bare(device);
        if (d == null || d.isEmpty() || mixers == null) {
            return -1;
        }
        for (int i = 0; i < mixers.size(); i++) {
            if (d.equals(mixers.get(i))) {
                return i;
            }
        }
        String lower = d.toLowerCase(Locale.ROOT);
        for (int i = 0; i < mixers.size(); i++) {
            String m = mixers.get(i);
            if (m != null && lower.equals(m.toLowerCase(Locale.ROOT))) {
                return i;
            }
        }
        for (int i = 0; i < mixers.size(); i++) {
            String m = mixers.get(i);
            if (m == null) {
                continue;
            }
            String ml = m.toLowerCase(Locale.ROOT);
            String shorter = ml.length() < lower.length() ? ml : lower;
            String longer = shorter == ml ? lower : ml;
            if (shorter.length() >= MIN_PREFIX && longer.startsWith(shorter)) {
                return i;
            }
        }
        return -1;
    }

    /** A name cut to {@code max} characters with "..." at the end, for a row that has to fit. */
    public static String shorten(String name, int max) {
        if (name == null) {
            return "";
        }
        if (name.length() <= max || max < 4) {
            return name;
        }
        return name.substring(0, max - 3).trim() + "...";
    }
}
