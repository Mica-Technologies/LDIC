package com.micatechnologies.minecraft.ldic.client.audio;

import com.micatechnologies.minecraft.ldic.Ldic;
import com.micatechnologies.minecraft.ldic.audio.DeviceNames;
import java.nio.IntBuffer;
import java.util.List;
import org.lwjgl.BufferUtils;
import org.lwjgl.LWJGLException;
import org.lwjgl.openal.AL;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.ALC11;
import org.lwjgl.openal.ALCdevice;

/**
 * Every OpenAL (LWJGL) call LDIC makes about sound devices, kept out of {@link SoundDevices} so
 * that class, which the API hands out, loads without LWJGL. Paulscode reaches {@link #create()}
 * and {@link #destroy()} through {@code MixinLibraryLWJGLOpenAL}; the other methods run under
 * {@link SoundDevices#AL_LOCK} with OpenAL created.
 */
public final class OpenAl {

    /** {@code ALC_CONNECTED} from ALC_EXT_disconnect: 0 once the open device is lost. */
    private static final int ALC_CONNECTED = 0x313;

    private OpenAl() {
    }

    /** In place of paulscode's {@code AL.create()}: opens the player's device, or the default. */
    public static void create() throws LWJGLException {
        SoundDevices devices = SoundDevices.SHARED;
        synchronized (SoundDevices.AL_LOCK) {
            String want = devices.opening();
            if (want != null) {
                try {
                    AL.create(want, 44100, 60, false);
                } catch (LWJGLException | RuntimeException e) {
                    Ldic.LOGGER.warn("LDIC: could not open the sound device '{}' ({}); using the system default", want, e.getMessage());
                }
            }
            if (!AL.isCreated()) {
                AL.create();
            }
            try {
                ALCdevice device = AL.getDevice();
                devices.opened(deviceName(device), ALC10.alcIsExtensionPresent(device, "ALC_EXT_disconnect"),
                        outputs(), systemDefault());
            } catch (RuntimeException e) {
                Ldic.LOGGER.warn("LDIC: could not read the open sound device", e);
            }
        }
        devices.changed();
    }

    /** In place of paulscode's {@code AL.destroy()}. */
    public static void destroy() {
        synchronized (SoundDevices.AL_LOCK) {
            SoundDevices.SHARED.closing();
            AL.destroy();
        }
    }

    static boolean isCreated() {
        return AL.isCreated() && AL.getDevice() != null;
    }

    /** The open device's name: its entry in the full device list, which names the real device. */
    private static String deviceName(ALCdevice device) {
        String s = ALC10.alcGetString(device, ALC11.ALC_ALL_DEVICES_SPECIFIER);
        if (s == null || s.isEmpty()) {
            s = ALC10.alcGetString(device, ALC10.ALC_DEVICE_SPECIFIER);
        }
        List<String> names = DeviceNames.parseList(s);
        return names.isEmpty() ? s : names.get(0);
    }

    /** The outputs OpenAL lists; asking for the list makes OpenAL Soft look for devices again. */
    static List<String> outputs() {
        return DeviceNames.parseList(ALC10.alcGetString(null, ALC11.ALC_ALL_DEVICES_SPECIFIER));
    }

    /** The system's default output, as of the last {@link #outputs()}. */
    static String systemDefault() {
        return ALC10.alcGetString(null, ALC11.ALC_DEFAULT_ALL_DEVICES_SPECIFIER);
    }

    /** Whether the open device is still there (needs ALC_EXT_disconnect). */
    static boolean connected() {
        IntBuffer b = BufferUtils.createIntBuffer(1);
        ALC10.alcGetInteger(AL.getDevice(), ALC_CONNECTED, b);
        return b.get(0) != 0;
    }
}
