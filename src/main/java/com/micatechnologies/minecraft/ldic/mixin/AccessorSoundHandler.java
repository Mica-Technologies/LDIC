package com.micatechnologies.minecraft.ldic.mixin;

import net.minecraft.client.audio.SoundHandler;
import net.minecraft.client.audio.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The sound manager, which LDIC restarts on another device. */
@Mixin(SoundHandler.class)
public interface AccessorSoundHandler {

    @Accessor("sndManager")
    SoundManager ldic$getSndManager();
}
