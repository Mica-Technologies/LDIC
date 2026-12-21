package com.micatechnologies.minecraft.ldic.client.audio;

import com.micatechnologies.minecraft.ldic.Ldic;
import com.micatechnologies.minecraft.ldic.client.LdicSettings;
import com.micatechnologies.minecraft.ldic.mixin.AccessorSoundHandler;
import com.micatechnologies.minecraft.ldic.mixin.AccessorSoundManager;
import java.io.File;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.client.audio.SoundManager;
import net.minecraftforge.client.event.sound.SoundLoadEvent;
import net.minecraftforge.common.MinecraftForge;

/**
 * Starts {@link SoundDevices} and restarts the game's sound on the client thread when the device
 * it should play on changed: the same stop and start as vanilla's sound reload (F3+T), without
 * reloading resources or logging every missing sound event again.
 */
public final class SoundRestart {

    private SoundRestart() {
    }

    public static void start(LdicSettings settings, File dir) {
        Minecraft mc = Minecraft.getMinecraft();
        SoundDevices.SHARED.start(settings.soundDevicesEnabled, settings.soundGameOutput, settings.soundVoiceInput,
                settings.soundVoiceOutput, mc::addScheduledTask, reason -> mc.addScheduledTask(() -> restart(reason)),
                () -> {
                    SoundDevices d = SoundDevices.SHARED;
                    settings.soundGameOutput = d.gameOutputChoice() == null ? "" : d.gameOutputChoice();
                    settings.soundVoiceInput = d.voiceInputChoice() == null ? "" : d.voiceInputChoice();
                    settings.soundVoiceOutput = d.voiceOutputChoice() == null ? "" : d.voiceOutputChoice();
                    settings.saveSoundDevices(dir);
                });
    }

    private static void restart(String reason) {
        try {
            SoundHandler handler = Minecraft.getMinecraft().getSoundHandler();
            if (handler == null) {
                return;
            }
            SoundManager manager = ((AccessorSoundHandler) handler).ldic$getSndManager();
            AccessorSoundManager access = (AccessorSoundManager) manager;
            if (!access.ldic$isLoaded()) {
                // Still starting (or turned off after a failure): it opens the right device itself.
                return;
            }
            Ldic.LOGGER.info("LDIC: restarting the game's sound because {}", reason);
            SoundDevices.SHARED.restarting();
            manager.unloadSoundSystem();
            access.ldic$loadSoundSystem();
            MinecraftForge.EVENT_BUS.post(new SoundLoadEvent(manager));
        } catch (RuntimeException | LinkageError e) {
            Ldic.LOGGER.error("LDIC: restarting the game's sound failed", e);
        }
    }
}
