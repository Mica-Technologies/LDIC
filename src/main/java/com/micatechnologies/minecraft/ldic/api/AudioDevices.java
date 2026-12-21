package com.micatechnologies.minecraft.ldic.api;

import javax.sound.sampled.Mixer;

/**
 * The sound devices the player picked in LDIC (Options, Music &amp; Sounds, Sound Devices), for
 * mods that capture or play audio themselves through Java Sound: voice chat, radios, music
 * players. Get it from {@link LdicApi#audio()}. Since API version 4.
 *
 * <pre>{@code
 * Mixer.Info mic = LdicApi.audio().voiceCaptureMixer();
 * TargetDataLine line = mic == null
 *     ? AudioSystem.getTargetDataLine(format)
 *     : AudioSystem.getTargetDataLine(format, mic);
 * }</pre>
 *
 * <p>Every method is safe to call from any thread, at any time, and never throws. A mixer
 * returned here is one that {@link javax.sound.sampled.AudioSystem#getMixerInfo()} lists at the
 * moment of the call; when the player's device is unplugged the method returns null (use the
 * default) instead of a stale one. Opening a line can still fail if the device goes away in
 * between, so keep a fall-back to the default.</p>
 *
 * <p>The method names and their meaning do not change, so a mod may also reach them by
 * reflection when LDIC is an optional dependency.</p>
 */
public interface AudioDevices {

    /**
     * The microphone to capture from, or null to use Java Sound's default (the system's default
     * recording device). Cheap enough to call each time a mod opens its microphone.
     */
    Mixer.Info voiceCaptureMixer();

    /**
     * The device to play voice and other mod audio on, or null to use Java Sound's default. By
     * default this is the device the game's own sound plays on, so a player hears everything in
     * one place.
     */
    Mixer.Info voicePlaybackMixer();

    /**
     * The name of the device the game's own sound (OpenAL) plays on right now, for showing to a
     * player; null while the game's sound is not running.
     */
    String gameOutputDevice();

    /**
     * Runs {@code listener} on the client thread after either mixer above may have changed: the
     * player picked another device, the game's sound moved to another device, or a device was
     * plugged in or out. A mod keeping a line open closes it and opens it again. A listener that
     * throws is logged once and kept.
     */
    void addListener(Runnable listener);

    /** Stops calling a listener added with {@link #addListener}. */
    void removeListener(Runnable listener);
}
