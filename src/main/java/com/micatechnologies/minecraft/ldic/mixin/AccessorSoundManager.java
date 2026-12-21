package com.micatechnologies.minecraft.ldic.mixin;

import net.minecraft.client.audio.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Whether the sound system is running, and starting it: LDIC restarts it without
 * {@code reloadSoundSystem}, which logs every missing sound event again.
 */
@Mixin(SoundManager.class)
public interface AccessorSoundManager {

    @Accessor("loaded")
    boolean ldic$isLoaded();

    @Invoker("loadSoundSystem")
    void ldic$loadSoundSystem();
}
