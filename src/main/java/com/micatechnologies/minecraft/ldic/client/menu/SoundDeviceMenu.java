package com.micatechnologies.minecraft.ldic.client.menu;

import com.micatechnologies.minecraft.ldic.api.MenuPage;
import com.micatechnologies.minecraft.ldic.audio.DeviceNames;
import com.micatechnologies.minecraft.ldic.client.audio.SoundDevices;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiScreenOptionsSounds;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * The Sound Devices page: a button on the Music &amp; Sounds screen opens a {@link MenuPage} (in the
 * theme's look, like other mods' pages) with the game's output device and the voice devices
 * other mods read through the API.
 *
 * <p>The button is a plain vanilla button, so a skinned sounds screen lays it out in its grid
 * with the screen's own. A choice moves to the next device on each click, so the game's output
 * changes only once the player has stopped clicking for {@link #APPLY_DELAY_MS} (or closes the
 * page): every change restarts the game's sound.</p>
 */
public final class SoundDeviceMenu {

    /** Far from vanilla's ids and from {@link ModMenus}'. */
    private static final int BUTTON_ID = 0x4C4510;
    private static final long APPLY_DELAY_MS = 1_500;
    /** Longest device name a choice row shows. */
    private static final int NAME_MAX = 44;
    /** MoreSoundConfig's replacement for the sounds screen. */
    private static final String MORE_SOUND_CONFIG = "ichttt.mods.moresoundconfig.gui.GuiSound";

    private final MenuManager manager;
    private GuiButton button;

    /** The game output the player picked on the open page, not applied yet; null when none is waiting. */
    private Choice pendingOutput;
    private long pendingAt;

    public SoundDeviceMenu(MenuManager manager) {
        this.manager = manager;
    }

    private static boolean isSoundsScreen(GuiScreen gui) {
        return gui != null && (gui.getClass() == GuiScreenOptionsSounds.class || MORE_SOUND_CONFIG.equals(gui.getClass().getName()));
    }

    @SubscribeEvent
    public void onInitGui(GuiScreenEvent.InitGuiEvent.Post event) {
        GuiScreen gui = event.getGui();
        if (!SoundDevices.SHARED.enabled() || !isSoundsScreen(gui)) {
            return;
        }
        List<GuiButton> buttons = event.getButtonList();
        GuiButton subtitles = null;
        for (GuiButton b : buttons) {
            if (b.id == 201 && gui instanceof GuiScreenOptionsSounds) {
                subtitles = b;
            }
        }
        String label = I18n.format("ldic.sound_devices.button");
        if (subtitles != null) {
            // Vanilla centres Show Subtitles on its own row: the two share it.
            subtitles.x = gui.width / 2 - 155;
            button = new GuiButton(BUTTON_ID, gui.width / 2 + 5, subtitles.y, 150, 20, label);
        } else {
            button = new GuiButton(BUTTON_ID, gui.width - 154, 4, 150, 20, label);
        }
        buttons.add(button);
    }

    @SubscribeEvent
    public void onAction(GuiScreenEvent.ActionPerformedEvent.Pre event) {
        if (button != null && event.getButton() == button) {
            event.setCanceled(true);
            Actions.playSound("minecraft:ui.button.click", 1, 1);
            manager.openPage(page(), event.getGui());
        }
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END && pendingOutput != null
                && System.currentTimeMillis() - pendingAt >= APPLY_DELAY_MS) {
            applyOutput();
        }
    }

    private void applyOutput() {
        Choice c = pendingOutput;
        pendingOutput = null;
        if (c != null) {
            SoundDevices.SHARED.chooseGameOutput(c.value);
        }
    }

    // -------------------------------------------------------------------------------------
    // The page

    /** One option of a choice row: what it saves, and what it shows. */
    private static final class Choice {
        final String value;
        final String label;

        Choice(String value, String label) {
            this.value = value;
            this.label = label;
        }
    }

    /** Built each time it opens, so it lists the devices there are now. */
    private MenuPage page() {
        SoundDevices d = SoundDevices.SHARED;
        String def = I18n.format("ldic.sound_devices.system_default");

        List<Choice> outputs = new ArrayList<>();
        outputs.add(new Choice(null, def));
        addDevices(outputs, d.outputDevices(), d.gameOutputChoice());

        List<Choice> inputs = new ArrayList<>();
        inputs.add(new Choice(null, def));
        addDevices(inputs, d.captureDevices(), d.voiceInputChoice());

        List<Choice> voiceOut = new ArrayList<>();
        voiceOut.add(new Choice(SoundDevices.FOLLOW_GAME, I18n.format("ldic.sound_devices.same_as_game")));
        voiceOut.add(new Choice(null, def));
        addDevices(voiceOut, d.playbackDevices(), d.voiceOutputChoice());

        MenuPage.Builder b = MenuPage.builder(I18n.format("ldic.sound_devices.title"))
                .section(I18n.format("ldic.sound_devices.game"))
                .choice(I18n.format("ldic.sound_devices.game_output"), labels(outputs),
                        () -> indexOf(outputs, pendingOutput != null ? pendingOutput.value : d.gameOutputChoice()),
                        i -> {
                            pendingOutput = outputs.get(i);
                            pendingAt = System.currentTimeMillis();
                        })
                .tooltip(I18n.format("ldic.sound_devices.game_output.tooltip"))
                .enabledWhen(d::controlsGameOutput)
                .text(() -> {
                    if (!d.controlsGameOutput() && d.gameOutputDevice() == null) {
                        return I18n.format("ldic.sound_devices.other_mod");
                    }
                    String now = d.gameOutputDevice();
                    return now == null ? I18n.format("ldic.sound_devices.restarting")
                            : I18n.format("ldic.sound_devices.playing_on", now);
                })
                .section(I18n.format("ldic.sound_devices.voice"))
                .text(I18n.format("ldic.sound_devices.voice.about"))
                .choice(I18n.format("ldic.sound_devices.voice_input"), labels(inputs),
                        () -> indexOf(inputs, d.voiceInputChoice()), i -> d.chooseVoiceInput(inputs.get(i).value))
                .choice(I18n.format("ldic.sound_devices.voice_output"), labels(voiceOut),
                        () -> indexOf(voiceOut, d.voiceOutputChoice()), i -> d.chooseVoiceOutput(voiceOut.get(i).value))
                .text(I18n.format("ldic.sound_devices.reopen"))
                .onClose(this::applyOutput);
        return b.build();
    }

    /** The devices, plus the saved one when it is not connected (so the choice is not lost). */
    private static void addDevices(List<Choice> to, List<String> devices, String saved) {
        for (String name : devices) {
            to.add(new Choice(name, DeviceNames.shorten(name, NAME_MAX)));
        }
        if (saved != null && !SoundDevices.FOLLOW_GAME.equals(saved) && !devices.contains(saved)) {
            to.add(new Choice(saved, I18n.format("ldic.sound_devices.missing", DeviceNames.shorten(saved, NAME_MAX - 16))));
        }
    }

    private static List<String> labels(List<Choice> choices) {
        List<String> out = new ArrayList<>();
        for (Choice c : choices) {
            out.add(c.label);
        }
        return out;
    }

    private static int indexOf(List<Choice> choices, String value) {
        for (int i = 0; i < choices.size(); i++) {
            if (Objects.equals(choices.get(i).value, value)) {
                return i;
            }
        }
        return 0;
    }
}
