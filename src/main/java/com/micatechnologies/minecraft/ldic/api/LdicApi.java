package com.micatechnologies.minecraft.ldic.api;

import com.micatechnologies.minecraft.ldic.client.audio.SoundDevices;

/**
 * The entry point for other mods.
 *
 * <p>LDIC is a client-only mod, so call this from client-side code only (a client proxy, or
 * behind {@code event.getSide().isClient()}), and only when {@code Loader.isModLoaded("ldic")}
 * if LDIC is an optional dependency. Registration works at any time, in any load order: before
 * LDIC's own pre-init, during init, or later while the game runs.</p>
 *
 * <pre>{@code
 * LdicApi.menus().add(MenuLocation.PAUSE,
 *     MenuEntry.builder("mymod:settings")
 *         .label(() -> I18n.format("mymod.settings"))
 *         .opens(parent -> new MyModScreen(parent))
 *         .build());
 * }</pre>
 *
 * <p>Everything in this package is the supported API. Classes outside it are LDIC's internals
 * and change without notice.</p>
 */
public final class LdicApi {

    /**
     * Raised when something is added to the API, so a mod can check it at run time before using
     * a newer part: 1 = {@link #menus()}, 2 = {@link #hud()}, 3 = {@link HudRegistry#place}
     * (other mods' HUDs placed together with LDIC's), {@link HudRegistry#themeColours} and
     * {@link HudRegistry#addThemeListener}, 4 = {@link #audio()} (the player's sound devices).
     *
     * <p>Up to version 1 this was a compile-time constant, which the compiler copies into the
     * calling mod: a mod built against version 1 always reads 1. From version 2 on it is set
     * when LDIC loads, so a mod built against version 2 or later reads the version of the LDIC
     * that is actually installed, older ones included.</p>
     */
    public static final int API_VERSION = version();

    private static final MenuRegistry MENUS = new MenuRegistry();
    private static final HudRegistry HUD = new HudRegistry();

    private LdicApi() {
    }

    /** A method call, so that {@link #API_VERSION} is not a constant the compiler inlines. */
    private static int version() {
        return 4;
    }

    /** Entries on the title screen, the pause menu and the options screen. */
    public static MenuRegistry menus() {
        return MENUS;
    }

    /**
     * Areas of the in-game HUD that LDIC's HUD elements keep out of. Since API version 2; other
     * mods' HUDs take part in the placement since version 3 ({@link HudRegistry#place}).
     */
    public static HudRegistry hud() {
        return HUD;
    }

    /**
     * The sound devices the player picked for voice (microphone and voice output), and the device
     * the game's own sound plays on. Since API version 4.
     */
    public static AudioDevices audio() {
        return SoundDevices.SHARED;
    }
}
