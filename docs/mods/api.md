# The LDIC API

Other mods can add their own entries to the title screen, the pause menu and the options
screen, and describe a settings page that LDIC draws for them. The entry and the page look like
the rest of the menu in whatever theme a pack uses, and still work when there is no theme at all.
A mod that draws on the in-game HUD can also [reserve its area](#reserved-hud-areas), so LDIC's
own HUD elements stay out of it, and a mod with HUDs the player places can
[move them clear of those areas too](#moving-your-own-hud-clear-of-reserved-areas), together with
LDIC's.

A mod that only adds a plain button to those screens (in `InitGuiEvent`, or by mixin) needs
none of this: LDIC keeps such buttons working as they are. The API is for a cleaner fit.

## Setting up

LDIC is a client-only mod. Compile against its jar from the
[releases](https://github.com/Mica-Technologies/LDIC/releases) without bundling it:

```groovy
dependencies {
    compileOnly files('libs/ldic-<version>.jar')
}
```

The release jar works as it is in a development workspace: nothing in the API's own method
signatures is a Minecraft member, so there is nothing to deobfuscate.

Use only the classes in `com.micatechnologies.minecraft.ldic.api`. Everything else is LDIC's
internals and changes without notice.

Call the API from **client-side code only** (a client proxy, or behind
`event.getSide().isClient()`). If LDIC is optional for your mod, keep every use of the API in a
class of its own and only touch that class when LDIC is there:

```java
@Mod.EventHandler
public void init(FMLInitializationEvent event) {
    if (event.getSide().isClient() && Loader.isModLoaded("ldic")) {
        LdicCompat.register();   // the only class that imports the LDIC API
    }
}
```

Registration works at any time and in any load order: before LDIC's own pre-init, during init,
or later while the game runs.

### Which LDIC is installed

`LdicApi.API_VERSION` goes up when something is added to the API:

| Version | Adds |
| --- | --- |
| 1 | Menu entries and pages (`LdicApi.menus()`) |
| 2 | [Reserved HUD areas](#reserved-hud-areas) (`LdicApi.hud()`) |
| 3 | [Moving your own HUD clear of reserved areas](#moving-your-own-hud-clear-of-reserved-areas) (`LdicApi.hud().place`), [the HUD theme colours](#the-hud-theme-colours) (`themeColours()`, `addThemeListener`) |
| 4 | [The player's sound devices](#the-players-sound-devices) (`LdicApi.audio()`) |

A player may have an older LDIC than the one you compiled against, so check the version before
using a newer part:

```java
if (LdicApi.API_VERSION >= 2) {
    LdicHudCompat.register();   // the only class that calls LdicApi.hud()
}
```

This works when you compile against LDIC with API version 2 or later: from version 2 on the
field is read from the installed LDIC at run time, and an LDIC with version 1 answers 1. Compiled
against version 1, the compiler copies the value 1 into your mod, so the check tells you nothing;
there, catch `NoSuchMethodError` around the newer call instead.

## Entries

An entry is a labelled item on one of three screens: `MenuLocation.MAIN` (the title screen),
`MenuLocation.PAUSE` and `MenuLocation.OPTIONS`.

```java
LdicApi.menus().add(MenuLocation.PAUSE,
    MenuEntry.builder("mymod:map")
        .label(() -> I18n.format("mymod.menu.map"))
        .tooltip("Open the city map")
        .opens(parent -> new MyMapScreen(parent))
        .build());
```

| Builder call | Meaning |
| --- | --- |
| `builder(id)` | The entry's id. Use `modid:name`. Adding the same id to the same screen again replaces it in place. |
| `label(text)` / `label(supplier)` | Required. A supplier is read every frame, so it can follow the language or a setting. |
| `tooltip(text)` / `tooltip(supplier)` | Hover text. |
| `order(n)` | Position among other mods' entries; lower first, 1000 by default. Entries with the same order keep the order they were added in. |
| `visibleWhen(check)` | Shows the entry only while the check is true (only in multiplayer, only for operators, ...). |
| `enabledWhen(check)` | Greys the entry out while the check is false. |
| `opens(parent -> screen)` | Opens your own screen. `parent` is the screen the entry is on, to go back to. |
| `page(page)` | Opens a [page](#pages) that LDIC draws. |
| `runs(code)` | Runs code on the client thread. |

An entry needs exactly one of `opens`, `page` and `runs`. `LdicApi.menus().remove(location, id)`
takes one away again.

Where an entry appears:

- **In a theme that places entries** (the pause menus of the built-in Horizon, Launcher and
  Premiere themes), as one more item in the theme's own menu.
- **In any other theme**, as a flat button in the theme's accent colour, in the area the theme
  gives to other mods' buttons.
- **On a vanilla screen** (the menu theme is off, or the player opened the classic screen), as an
  ordinary button at the top right.

So an entry is always reachable. On the title screen a pack can hide other mods' buttons with
`"foreign_buttons": "hide"` in its theme; that hides entries there too, unless the theme places
them itself. Entries are never hidden on the pause and options screens.

Your suppliers and actions always run on the client thread. If one throws, LDIC logs it once and
carries on; it does not take the menu down.

## Pages

A page is a list of rows. LDIC draws it, scrolls it and handles the mouse and keyboard, so your
mod has no GUI code and the page matches the pack's theme.

```java
MenuPage page = MenuPage.builder("My Mod")
    .section("Display")
    .toggle("Fancy mode", cfg::isFancy, cfg::setFancy)
        .tooltip("Draws the extra detail")
    .slider("Range", 2, 32, 1, cfg::getRange, v -> cfg.setRange((int) v), v -> (int) v + " chunks")
    .slider("Opacity", 0, 1, 0, cfg::getOpacity, cfg::setOpacity)
        .enabledWhen(cfg::isFancy)
    .choice("Quality", Arrays.asList("Low", "Medium", "High"), cfg::getQuality, cfg::setQuality)
    .section("Data")
    .text(() -> cfg.count() + " places saved")
    .button("Reset to defaults", cfg::reset)
    .onClose(cfg::save)
    .build();

LdicApi.menus().add(MenuLocation.OPTIONS,
    MenuEntry.builder("mymod:settings").label("My Mod").page(page).build());
```

| Row | Call | Notes |
| --- | --- | --- |
| Heading | `section(label)` | |
| Text | `text(text)` / `text(supplier)` | A supplier is read every frame. |
| Switch | `toggle(label, get, set)` | Shown as `Label: ON` / `Label: OFF`, translated. |
| Slider | `slider(label, min, max, step, get, set)` | A step above 0 snaps to multiples of it from `min`; 0 is continuous. An optional last argument formats the value. |
| Choice | `choice(label, options, get, set)` | By position in `options`; a click moves to the next and wraps. |
| Button | `button(label, code)` | |

`tooltip(text)` and `enabledWhen(check)` apply to the row added just before them.

Getters are read every frame. A setter runs as soon as the player changes the row; a slider's
only runs when the snapped value actually changes, so a drag does not flood it. Save in
`onClose`, which runs each time the page closes.

One page can be used by several entries, such as the same settings from the pause menu and the
options screen.

With a menu theme in play the page is the theme's `mod_page` screen (theme authors: see
[Entries and pages from mods](../themes/mod-menus.md)). Without one it is a plain vanilla-style
screen with the same rows.

## Reserved HUD areas

LDIC's [HUD elements](../inventory/hud.md) are placed by the player, so one can end up where your
mod draws on the HUD (a minimap in a corner, say). Reserve that area, and LDIC draws any of its
elements that would overlap it somewhere nearby instead:

```java
LdicApi.hud().reserve("mymod:minimap", () -> {
    if (!MyMinimap.isShowing()) {
        return null;                       // nothing reserved this frame
    }
    MyMinimap.Box b = MyMinimap.box();     // where it draws, already worked out
    return HudRect.of(b.x, b.y, b.size, b.size).grow(2);
});
```

- The supplier is called once per frame, on the client thread, before the HUD is drawn. Keep it
  cheap: return a rectangle you already have, or `null` when you draw nothing this frame (your
  HUD is off, a screen is open, the debug screen is up, the screen is too small).
- Rectangles are in **scaled GUI pixels**, the coordinates `RenderGameOverlayEvent` draws in
  (`ScaledResolution`), with the origin at the top left. Include any border or margin you want
  kept clear; `grow(n)` adds `n` on every side.
- Reserving the same id again replaces the supplier. `LdicApi.hud().release(id)` ends the
  reservation; you can also just return `null` while you are not drawing.
- If the supplier throws, LDIC logs it once and treats the area as free.

How LDIC makes room:

- Only elements that overlap a reserved area move. Each goes to the nearest free spot: just
  above, below, left or right of the area, on the screen, and clear of LDIC's other elements. A
  stack of rows moves as a stack, in its order.
- The player's saved positions never change. An element is drawn at the new spot only while the
  area is reserved, and goes back as soon as it is free. The **Edit HUD** screen always shows the
  saved positions.
- LDIC's own HUD elements move, and the HUDs of mods that
  [ask where to draw](#moving-your-own-hud-clear-of-reserved-areas). Other HUDs are not
  affected.

## Moving your own HUD clear of reserved areas

Since API version 3. If your mod has HUDs the player places (OneConfig HUDs, say), they can end
up under a reserved area just like LDIC's. Ask LDIC where to draw each one, every frame, and it
moves clear of reserved areas the same way LDIC's elements do: placed together with them, so a
stack of your HUD and LDIC's moves as one stack and none is pushed on top of another.

```java
HudOffset o = LdicApi.hud().place("mymod:speed", x, y, width, height);
// draw the HUD, background included, at (x + o.x(), y + o.y())
```

- Call `place` once in every frame in which the HUD draws, **before** drawing it, on the client
  thread. Pass the box the player put it at: its saved position and its size as drawn, in scaled
  GUI pixels. Use the same id every frame (`modid:name`), and a different one for every HUD,
  including several instances of one HUD class: HUDs sharing an id overwrite each other's box.
- The box you pass is used from the next frame on: LDIC places every HUD once per frame, before
  any draws, from the boxes reported the frames before. A HUD that stops calling is forgotten
  after half a second of drawn frames.
- **Never call it on OneConfig's Edit HUD screen** (where `example` is true), and draw at the
  saved position there, so the player always sees and edits where they put the HUD.
- Nothing is saved: the HUD goes back to its own place as soon as the area is free again. Keep
  the offset in `transient` fields: OneConfig saves HUD objects with Gson.

A base class for a mod's OneConfig text HUDs, with LDIC as an **optional** dependency: the HUDs
work the same without LDIC (or with an LDIC older than API version 3), and only a separate class
ever names an LDIC type, so nothing tries to load LDIC's classes when it is not there.

```java
// The only class that names LDIC. Touched only after LdicCompat.HUD says LDIC 3+ is there.
final class LdicHudBridge {
    private LdicHudBridge() {
    }

    static int apiVersion() {
        return LdicApi.API_VERSION;   // read from the installed LDIC, not your copy
    }

    /** This frame's {dx, dy}. */
    static float[] place(String id, float x, float y, float width, float height) {
        HudOffset o = LdicApi.hud().place(id, x, y, width, height);
        return new float[] {o.x(), o.y()};
    }
}

// Names no LDIC type, so it loads without LDIC.
final class LdicCompat {
    static final boolean HUD = Loader.isModLoaded("ldic") && LdicHudBridge.apiVersion() >= 3;

    private LdicCompat() {
    }
}

// Your HUDs extend this instead of SingleTextHud. Its fields, signatures and locals use no LDIC
// type either, only floats and float[].
public abstract class MyModTextHud extends SingleTextHud {

    /** This frame's offset; never saved. */
    private transient float nudgeX;
    private transient float nudgeY;

    protected MyModTextHud(String title, boolean enabled, int x, int y) {
        super(title, enabled, x, y);
    }

    /**
     * The id LDIC knows this HUD by, such as "mymod:speed": a constant, the same every frame,
     * and different for every HUD instance (two instances of one class need two ids).
     */
    protected abstract String hudId();

    @Override
    public void drawAll(UMatrixStack matrices, boolean example) {
        nudgeX = 0;
        nudgeY = 0;
        if (!example && LdicCompat.HUD && shouldShow()) {
            float[] o = LdicHudBridge.place(hudId(), position.getX(), position.getY(),
                    position.getWidth(), position.getHeight());
            nudgeX = o[0];
            nudgeY = o[1];
        }
        super.drawAll(matrices, example);
    }

    @Override
    protected void drawBackground(float x, float y, float width, float height, float scale) {
        super.drawBackground(x + nudgeX, y + nudgeY, width, height, scale);
    }

    @Override
    public void draw(UMatrixStack matrices, float x, float y, float scale, boolean example) {
        super.draw(matrices, x + nudgeX, y + nudgeY, scale, example);
    }
}
```

For a `BasicHud` that draws itself, do the same: work out the offset in `drawAll`, and add it in
`drawBackground` and to the `x` and `y` your own `draw` is given.
`position.getWidth()` and `getHeight()` before `super.drawAll` are the size of the frame before,
which is what LDIC places from anyway.

## The HUD theme colours

Since API version 3. LDIC's "Theme" HUD style takes its colours from the menu theme. Your HUDs can
use the same colours, and hear when they change:

```java
HudColours c = LdicApi.hud().themeColours();
int background = c.background();   // ARGB, usually translucent
int text = c.text();               // ARGB, opaque
int accent = c.accent();           // ARGB, opaque

LdicApi.hud().addThemeListener(() -> {
    if (myStyleIsTheme()) {
        applyColours(LdicApi.hud().themeColours());
    }
});
```

- `themeColours()` reads the current theme each time; call it on the client thread. Without a
  menu theme it answers LDIC's defaults (a dark panel, light text, the inventory accent).
- A theme listener runs on the client thread each time a menu theme is loaded (the player picks
  another, or resources reload), after LDIC's own HUDs under the Theme style have taken the new
  colours. It does not run for the theme already loaded when you add it, so read the colours
  once when you start too. Adding the same listener twice does nothing;
  `removeThemeListener(listener)` removes it. If it throws, LDIC logs it once and keeps calling
  it on later changes.
- With LDIC optional, call both from your bridge class (the one that names LDIC types), behind
  the same `API_VERSION >= 3` check as above, and hand your HUDs plain ints.

## The player's sound devices

Since API version 4. Players pick a microphone and a voice output on LDIC's
[Sound Devices](../help/sound-devices.md) page. A mod that captures or plays audio itself through
Java Sound (voice chat, radios) reads them here instead of always using the system defaults:

```java
AudioDevices audio = LdicApi.audio();
Mixer.Info mic = audio.voiceCaptureMixer();      // null: use the default
TargetDataLine line = mic == null
    ? AudioSystem.getTargetDataLine(format)
    : AudioSystem.getTargetDataLine(format, mic);

Mixer.Info out = audio.voicePlaybackMixer();     // null: use the default
String game = audio.gameOutputDevice();          // for your diagnostics; null while sound is down

audio.addListener(() -> reopenMyOutputLine());   // a choice or a device changed
```

- Every method is safe to call from any thread and never throws. A `Mixer.Info` you get is one
  `AudioSystem.getMixerInfo()` lists at that moment; when the player's device is unplugged you
  get null instead of a stale one. Opening a line can still fail if the device goes away in
  between, so keep a fall-back to the default.
- A device is only offered for the microphone if it can open a mono 16-bit line at 8, 16, 48 or
  44.1 kHz, and for voice output if it can open a 16-bit stereo line at 16 or 44.1 kHz.
- `voicePlaybackMixer()` follows the game's own sound device by default (LDIC matches the
  OpenAL device to its Java Sound mixer), so voices play where the game does.
- `voiceCaptureMixer()` is cheap enough to call each time you open the microphone. A listener
  runs on the client thread after either mixer may have changed: close a line you keep open and
  open it again. `removeListener` removes it; one that throws is logged once and kept.
- The names `LdicApi.API_VERSION`, `LdicApi.audio()` and the five `AudioDevices` methods never
  change, so a mod that keeps LDIC optional may reach them by reflection: read `API_VERSION`,
  call the static `audio()`, and look the methods up on the public `AudioDevices` interface.

## Trying it without a second mod

With `"debug": true` in `config/ldic/settings.json`, LDIC registers a sample entry and a sample
page on all three screens the way another mod would.
