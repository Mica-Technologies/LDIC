package com.micatechnologies.minecraft.ldic.client.audio;

import com.micatechnologies.minecraft.ldic.Ldic;
import com.micatechnologies.minecraft.ldic.api.AudioDevices;
import com.micatechnologies.minecraft.ldic.audio.DeviceNames;
import com.micatechnologies.minecraft.ldic.audio.OutputWatch;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.Line;
import javax.sound.sampled.Mixer;
import javax.sound.sampled.SourceDataLine;
import javax.sound.sampled.TargetDataLine;

/**
 * The player's sound devices: the one the game's own sound (OpenAL) opens, and the microphone
 * and voice output other mods read through {@link AudioDevices}.
 *
 * <p>Paulscode opens and closes OpenAL through {@link OpenAl} ({@code MixinLibraryLWJGLOpenAL}),
 * which opens the player's device and falls back to the
 * system default when it will not open. A daemon thread checks every {@link #POLL_MS} what
 * OpenAL and Java Sound list; {@link OutputWatch} decides when the game's sound has to move,
 * and the restart runs on the client thread ({@code SoundRestart}). Every OpenAL call LDIC
 * makes, and paulscode's create and destroy, hold {@link #AL_LOCK}: an ALC call while OpenAL is
 * being destroyed would crash the game.</p>
 *
 * <p>Nothing here uses Minecraft's or LWJGL's types (the API returns this class, and has to load
 * without them); the client wires in the client thread and the restart
 * through {@link #start}.</p>
 */
public final class SoundDevices implements AudioDevices {

    public static final SoundDevices SHARED = new SoundDevices();

    /** Held around every OpenAL call LDIC makes, and around paulscode's create and destroy. */
    public static final Object AL_LOCK = new Object();

    /** The voice output choice that follows the game's sound device (the default). */
    public static final String FOLLOW_GAME = "@game";

    static final long POLL_MS = 2_000;

    /** Formats a mod's microphone may open: mono 16-bit at the usual voice rates. */
    private static final AudioFormat[] CAPTURE_FORMATS = {
            new AudioFormat(8_000, 16, 1, true, false),
            new AudioFormat(16_000, 16, 1, true, false),
            new AudioFormat(48_000, 16, 1, true, false),
            new AudioFormat(44_100, 16, 1, true, false),
    };
    /** Formats a mod's playback may open: 16-bit stereo, voice rate and CD rate. */
    private static final AudioFormat[] PLAYBACK_FORMATS = {
            new AudioFormat(16_000, 16, 2, true, false),
            new AudioFormat(44_100, 16, 2, true, false),
    };

    // The player's choices. Null: the system default.
    private volatile boolean enabled = true;
    private volatile String gameOutput;
    private volatile String voiceInput;
    private volatile String voiceOutput = FOLLOW_GAME;

    // What OpenAL reports. Written under AL_LOCK.
    /** Whether paulscode opened OpenAL through LDIC (false: another mod or a failed mixin owns it). */
    private volatile boolean hooked;
    /** The device OpenAL has open; null while the game's sound is not running. */
    private volatile String inUse;
    /** The last device the game's sound used; kept through a restart so voice output does not flicker. */
    private volatile String lastGameDevice;
    private volatile List<String> outputs = Collections.emptyList();
    private volatile String systemDefault;
    private boolean disconnectExt;
    /** Counts the times the game's sound opened a device, so LDIC's music can follow it. */
    private volatile int generation;
    private final OutputWatch watch = new OutputWatch();

    // Java Sound.
    private final Map<String, Boolean> support = new ConcurrentHashMap<>();
    private volatile List<String> captureMixers = Collections.emptyList();
    private volatile List<String> playbackMixers = Collections.emptyList();

    private final List<Runnable> listeners = new CopyOnWriteArrayList<>();
    private final Set<Runnable> failedListeners = ConcurrentHashMap.newKeySet();
    private volatile String lastSignature;

    private volatile Executor clientThread;
    private volatile Consumer<String> restarter;
    private volatile Runnable saver;
    private Thread poller;

    private SoundDevices() {
    }

    // -------------------------------------------------------------------------------------
    // Set-up

    /**
     * Starts watching the devices. {@code clientThread} runs tasks on the client thread,
     * {@code restarter} restarts the game's sound there (with a reason for the log), and
     * {@code saver} writes the player's choices.
     */
    public synchronized void start(boolean enabled, String gameOutput, String voiceInput, String voiceOutput,
                                   Executor clientThread, Consumer<String> restarter, Runnable saver) {
        this.enabled = enabled;
        this.gameOutput = blankToNull(gameOutput);
        this.voiceInput = blankToNull(voiceInput);
        String vo = voiceOutput == null ? FOLLOW_GAME : voiceOutput;
        this.voiceOutput = vo.isEmpty() ? null : vo;
        this.clientThread = clientThread;
        this.restarter = restarter;
        this.saver = saver;
        if (enabled && poller == null) {
            poller = new Thread(this::pollLoop, "LDIC sound devices");
            poller.setDaemon(true);
            poller.setPriority(Thread.MIN_PRIORITY);
            poller.start();
        }
    }

    public boolean enabled() {
        return enabled;
    }

    /** Whether LDIC opens the game's sound device (false when another mod does). */
    public boolean controlsGameOutput() {
        return enabled && hooked;
    }

    // -------------------------------------------------------------------------------------
    // Called by paulscode, through the mixin

    /** Paulscode is opening OpenAL through LDIC: the device to try first, null for the default. */
    String opening() {
        hooked = true;
        return enabled ? gameOutput : null;
    }

    /** OpenAL is open on {@code device}; under AL_LOCK. */
    void opened(String device, boolean disconnectExt, List<String> outputs, String systemDefault) {
        inUse = device;
        lastGameDevice = device;
        this.disconnectExt = disconnectExt;
        this.outputs = Collections.unmodifiableList(outputs);
        this.systemDefault = systemDefault;
        generation++;
        Ldic.LOGGER.info("LDIC: game sound plays on '{}'", device);
    }

    /** OpenAL is about to close; under AL_LOCK. */
    void closing() {
        inUse = null;
    }

    // -------------------------------------------------------------------------------------
    // Watching

    private void pollLoop() {
        while (true) {
            try {
                Thread.sleep(POLL_MS);
                pollOpenAl();
                pollJavaSound();
                changed();
            } catch (InterruptedException e) {
                return;
            } catch (RuntimeException | LinkageError e) {
                Ldic.LOGGER.warn("LDIC: checking sound devices failed", e);
            }
        }
    }

    private void pollOpenAl() {
        String reason;
        synchronized (AL_LOCK) {
            if (inUse == null || !OpenAl.isCreated()) {
                watch.check(null, null, null, outputs, true, System.currentTimeMillis());
                return;
            }
            outputs = Collections.unmodifiableList(OpenAl.outputs());
            systemDefault = OpenAl.systemDefault();
            boolean connected = !disconnectExt || OpenAl.connected();
            reason = watch.check(gameOutput, inUse, systemDefault, outputs, connected, System.currentTimeMillis());
        }
        if (reason != null) {
            requestRestart(reason);
        }
    }

    private void pollJavaSound() {
        List<String> capture = new ArrayList<>();
        List<String> playback = new ArrayList<>();
        for (Mixer.Info info : AudioSystem.getMixerInfo()) {
            if (isPrimary(info)) {
                continue;
            }
            if (supports(info, true)) {
                capture.add(info.getName());
            }
            if (supports(info, false)) {
                playback.add(info.getName());
            }
        }
        captureMixers = Collections.unmodifiableList(capture);
        playbackMixers = Collections.unmodifiableList(playback);
    }

    /** DirectSound's own entries for the default devices: the "system default" choice stands for them. */
    private static boolean isPrimary(Mixer.Info info) {
        String n = info.getName();
        return n.startsWith("Primary Sound Driver") || n.startsWith("Primary Sound Capture Driver");
    }

    /** Whether a mixer can open a microphone ({@code capture}) or a playback line in a format mods use. */
    private boolean supports(Mixer.Info info, boolean capture) {
        String key = (capture ? "C:" : "P:") + info.getName() + "|" + info.getDescription();
        Boolean known = support.get(key);
        if (known != null) {
            return known;
        }
        boolean ok = false;
        try {
            Mixer mixer = AudioSystem.getMixer(info);
            Class<? extends Line> type = capture ? TargetDataLine.class : SourceDataLine.class;
            for (AudioFormat f : capture ? CAPTURE_FORMATS : PLAYBACK_FORMATS) {
                if (mixer.isLineSupported(new DataLine.Info(type, f))) {
                    ok = true;
                    break;
                }
            }
        } catch (RuntimeException e) {
            ok = false;
        }
        support.put(key, ok);
        return ok;
    }

    // -------------------------------------------------------------------------------------
    // Restarting the game's sound

    private void requestRestart(String reason) {
        Consumer<String> r = restarter;
        if (r != null) {
            r.accept(reason);
        }
    }

    /**
     * On the client thread, just before the game's sound is closed for a restart: from here until
     * it is open again the watch sees no device.
     */
    public void restarting() {
        synchronized (AL_LOCK) {
            inUse = null;
            watch.restarted(gameOutput != null && outputs.contains(gameOutput) ? gameOutput : null, System.currentTimeMillis());
        }
    }

    // -------------------------------------------------------------------------------------
    // The player's choices

    /** The device the game's sound should open; null for the system default. */
    public String gameOutputChoice() {
        return gameOutput;
    }

    public String voiceInputChoice() {
        return voiceInput;
    }

    /** {@link #FOLLOW_GAME}, a device name, or null for the system default. */
    public String voiceOutputChoice() {
        return voiceOutput;
    }

    /** Picks the game's output device (null: the system default) and moves the sound there. */
    public void chooseGameOutput(String device) {
        String d = blankToNull(device);
        if (Objects.equals(d, gameOutput)) {
            return;
        }
        gameOutput = d;
        save();
        requestRestart("the player chose " + (d == null ? "the system default" : "'" + d + "'"));
    }

    public void chooseVoiceInput(String device) {
        voiceInput = blankToNull(device);
        save();
        changed();
    }

    public void chooseVoiceOutput(String device) {
        voiceOutput = device == null || device.isEmpty() ? null : device;
        save();
        changed();
    }

    private void save() {
        Runnable s = saver;
        if (s != null) {
            try {
                s.run();
            } catch (RuntimeException e) {
                Ldic.LOGGER.warn("LDIC: could not save the sound devices", e);
            }
        }
    }

    /** Changes each time the game's sound opens a device. */
    public int generation() {
        return generation;
    }

    /** The game's output devices OpenAL lists, as of the last check. */
    public List<String> outputDevices() {
        return outputs;
    }

    /** The system's default output, as OpenAL named it at the last check; null if unknown. */
    public String systemDefaultOutput() {
        return DeviceNames.bare(systemDefault);
    }

    /** Microphones mods can open, as of the last check. */
    public List<String> captureDevices() {
        return captureMixers;
    }

    /** Outputs mods can play on, as of the last check. */
    public List<String> playbackDevices() {
        return playbackMixers;
    }

    // -------------------------------------------------------------------------------------
    // AudioDevices

    @Override
    public Mixer.Info voiceCaptureMixer() {
        try {
            String want = voiceInput;
            return enabled && want != null ? find(want, true) : null;
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }

    @Override
    public Mixer.Info voicePlaybackMixer() {
        try {
            String want = voiceOutput;
            if (!enabled || want == null) {
                return null;
            }
            return FOLLOW_GAME.equals(want) ? gameMixer() : find(want, false);
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }

    @Override
    public String gameOutputDevice() {
        return DeviceNames.bare(inUse);
    }

    @Override
    public void addListener(Runnable listener) {
        if (listener != null) {
            listeners.add(listener);
        }
    }

    @Override
    public void removeListener(Runnable listener) {
        listeners.remove(listener);
        failedListeners.remove(listener);
    }

    /**
     * The Java Sound mixer that is the device the game's sound plays on, for LDIC's own music
     * and voice output that follows the game; null for the default.
     */
    public Mixer.Info gameMixer() {
        try {
            String game = lastGameDevice;
            if (game == null) {
                return null;
            }
            List<Mixer.Info> infos = new ArrayList<>();
            List<String> names = new ArrayList<>();
            for (Mixer.Info info : AudioSystem.getMixerInfo()) {
                if (!isPrimary(info) && supports(info, false)) {
                    infos.add(info);
                    names.add(info.getName());
                }
            }
            int i = DeviceNames.matchMixer(game, names);
            return i < 0 ? null : infos.get(i);
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }

    /** The mixer with this name that Java Sound lists now and that supports the line; null if none. */
    private Mixer.Info find(String name, boolean capture) {
        for (Mixer.Info info : AudioSystem.getMixerInfo()) {
            if (name.equals(info.getName()) && supports(info, capture)) {
                return info;
            }
        }
        return null;
    }

    /** Runs the listeners on the client thread when what the mixers resolve to changed. */
    void changed() {
        Mixer.Info c = voiceCaptureMixer();
        Mixer.Info p = voicePlaybackMixer();
        String sig = (c == null ? "-" : c.getName()) + "\n" + (p == null ? "-" : p.getName());
        if (sig.equals(lastSignature)) {
            return;
        }
        boolean first = lastSignature == null;
        lastSignature = sig;
        if (first || listeners.isEmpty()) {
            return;
        }
        Executor e = clientThread;
        Runnable fire = () -> {
            for (Runnable l : listeners) {
                try {
                    l.run();
                } catch (RuntimeException | LinkageError ex) {
                    if (failedListeners.add(l)) {
                        Ldic.LOGGER.error("LDIC: a sound device listener failed (logged once per listener)", ex);
                    }
                }
            }
        };
        if (e != null) {
            e.execute(fire);
        } else {
            fire.run();
        }
    }

    private static String blankToNull(String s) {
        return s == null || s.trim().isEmpty() ? null : s;
    }
}
