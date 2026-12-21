package com.micatechnologies.minecraft.ldic.mixin;

import com.micatechnologies.minecraft.ldic.client.audio.OpenAl;
import com.micatechnologies.minecraft.ldic.client.audio.SoundDevices;
import org.lwjgl.LWJGLException;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import paulscode.sound.libraries.LibraryLWJGLOpenAL;

/**
 * Paulscode opens OpenAL on the player's chosen device instead of always the default, and opens
 * and closes it under {@link SoundDevices#AL_LOCK} so LDIC's device checks never meet a half
 * closed OpenAL. A library class, not obfuscated. Optional: if another mod already redirects
 * these calls, the game's sound keeps working and LDIC only reports it does not control it.
 */
@Mixin(value = LibraryLWJGLOpenAL.class, remap = false)
public abstract class MixinLibraryLWJGLOpenAL {

    @Redirect(method = "init", at = @At(value = "INVOKE", target = "Lorg/lwjgl/openal/AL;create()V"), require = 0)
    private void ldic$create() throws LWJGLException {
        OpenAl.create();
    }

    @Redirect(method = "cleanup", at = @At(value = "INVOKE", target = "Lorg/lwjgl/openal/AL;destroy()V"), require = 0)
    private void ldic$destroy() {
        OpenAl.destroy();
    }
}
