# Sound devices

Minecraft always plays its sound on the device that was the system default when the game
started, and gives no way to pick another. LDIC adds that choice, plus a microphone and voice
output for mods with voice chat or radios.

Open **Options → Music & Sounds → Sound Devices...**.

## Game sound

**Output** is where the game's own sound plays.

- **System default** (the default) plays on the system's default output device, and *follows it*:
  when the system's default changes while you play (you switch on a headset, or software such as
  SteelSeries Sonar reroutes your audio), the game moves its sound there within a few seconds.
- A device by name plays on that device. If it is unplugged, the game falls back to the system
  default, and moves back to your device when it is plugged in again.

Each change restarts the game's sound, which goes quiet for about half a second. Clicking through
the list does not restart it on every click: LDIC waits until you stop clicking for a moment, or
until you close the page.

**Playing on** shows the device the game's sound is actually using right now.

## Voice

These two choices are for mods that capture a microphone or play audio themselves, such as voice
chat and radios. A mod has to support LDIC for them to apply (see [the LDIC API](../mods/api.md#the-players-sound-devices)).

- **Microphone**: the recording device such mods use. *System default* is the system's default
  recording device.
- **Voice output**: where such mods play. *Same as game sound* (the default) keeps voices on the
  same device as the game, including when the game follows the system default to another device.

LDIC's own menu music always plays on the game sound's device.

## Notes

- The lists show the devices there were when the page opened: after plugging something in,
  close the page and open it again.
- Your choices are saved in `config/ldic/player.json` (`sound_devices`), so a pack update never
  resets them. A pack can turn the whole feature off with `sound_devices.enabled` in
  [settings.json](settings.md).
- If another mod already chooses the game's sound device, LDIC leaves that to it and the page
  says so; the voice choices still work.
