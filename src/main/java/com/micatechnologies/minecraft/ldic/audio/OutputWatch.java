package com.micatechnologies.minecraft.ldic.audio;

import java.util.ArrayList;
import java.util.List;

/**
 * Decides when the game's sound output has to move to another device: the device it uses was
 * unplugged, Windows switched its default device while the player follows the default, or the
 * device the player chose came back.
 *
 * <p>Fed every few seconds with what OpenAL reports. A change has to show on two checks in a
 * row before it counts (a default device flickers while Windows reroutes), restarts are at least
 * {@link #MIN_GAP_MS} apart, and a device that would not open is not tried again until the
 * device list changes, so a broken device never makes the sound restart in a loop.</p>
 */
public final class OutputWatch {

    /** The least time between two restarts the watch asks for. */
    public static final long MIN_GAP_MS = 10_000;

    private int seen;
    private long lastRestart = Long.MIN_VALUE / 2;
    /** The device the last restart was for; checked once the sound runs again. */
    private String lastTarget;
    private String failed;
    private List<String> failedList;

    /**
     * Whether to restart the sound now, with the reason for the log; null when not.
     *
     * @param chosen        the player's device, null to follow the system default
     * @param inUse         the device OpenAL has open, null while the sound is not running
     * @param systemDefault the system's default output as OpenAL names it now, null if none
     * @param available     the outputs OpenAL lists now
     * @param connected     false once OpenAL reports the open device as lost
     */
    public String check(String chosen, String inUse, String systemDefault, List<String> available,
                        boolean connected, long now) {
        if (inUse == null) {
            seen = 0;
            return null;
        }
        String using = DeviceNames.bare(inUse);
        if (lastTarget != null) {
            if (!lastTarget.equals(using)) {
                failed = lastTarget;
                failedList = new ArrayList<>(available);
            }
            lastTarget = null;
        }
        if (failed != null && !failedList.equals(available)) {
            failed = null;
            failedList = null;
        }
        String wanted = chosen != null && available.contains(chosen) ? chosen : DeviceNames.bare(systemDefault);
        String reason = null;
        if (!connected) {
            reason = "the output device '" + using + "' was disconnected";
        } else if (wanted != null && !wanted.isEmpty() && !wanted.equals(using) && !wanted.equals(failed)) {
            reason = chosen != null && chosen.equals(wanted)
                    ? "the chosen output device '" + wanted + "' is available again"
                    : "the system default output changed to '" + wanted + "'";
        }
        if (reason == null) {
            seen = 0;
            return null;
        }
        if (++seen < 2 || now - lastRestart < MIN_GAP_MS) {
            return null;
        }
        seen = 0;
        lastRestart = now;
        lastTarget = connected ? wanted : null;
        return reason;
    }

    /** A restart the player asked for: counts for the gap, and its device is checked like the watch's own. */
    public void restarted(String target, long now) {
        seen = 0;
        lastRestart = now;
        lastTarget = target;
        failed = null;
        failedList = null;
    }
}
