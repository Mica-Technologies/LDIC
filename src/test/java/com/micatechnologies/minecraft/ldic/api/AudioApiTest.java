package com.micatechnologies.minecraft.ldic.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import javax.sound.sampled.Mixer;
import org.junit.jupiter.api.Test;

class AudioApiTest {

    /**
     * Other mods reach the audio API by reflection, by these names: a rename would fail
     * silently on their side, so the names are fixed.
     */
    @Test
    void reflectionFindsTheFixedNames() throws ReflectiveOperationException {
        assertTrue(LdicApi.class.getField("API_VERSION").getInt(null) >= 4);
        Method audio = LdicApi.class.getMethod("audio");
        assertTrue(Modifier.isStatic(audio.getModifiers()));
        Object devices = audio.invoke(null);
        assertTrue(Modifier.isPublic(AudioDevices.class.getModifiers()));
        assertTrue(AudioDevices.class.isInstance(devices));
        assertEquals(Mixer.Info.class, AudioDevices.class.getMethod("voiceCaptureMixer").getReturnType());
        assertEquals(Mixer.Info.class, AudioDevices.class.getMethod("voicePlaybackMixer").getReturnType());
        assertEquals(String.class, AudioDevices.class.getMethod("gameOutputDevice").getReturnType());
        AudioDevices.class.getMethod("addListener", Runnable.class);
        AudioDevices.class.getMethod("removeListener", Runnable.class);
    }

    @Test
    void beforeTheGameStartsEverythingIsTheDefault() {
        AudioDevices d = LdicApi.audio();
        assertSame(d, LdicApi.audio());
        assertNull(d.voiceCaptureMixer());
        assertNull(d.gameOutputDevice());
        Runnable r = () -> { };
        d.addListener(r);
        d.removeListener(r);
        d.addListener(null);
    }
}
