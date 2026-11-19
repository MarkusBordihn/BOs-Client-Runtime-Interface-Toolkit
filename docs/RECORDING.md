# Recording

A recorder that films the game window, such as OBS through the add-on, can only record what the
window shows. The toolkit therefore sizes the game window to a **recording preset** before the
recording starts and puts everything back once it ends.

## Presets

| `recording_preset` | Window size | Recorded FPS | Game frame limit | Meant for                     |
|--------------------|-------------|--------------|------------------|-------------------------------|
| `test`             | 1280x720    | 30           | 30               | test runs, small and cheap    |
| `1080p` (default)  | 1920x1080   | 60           | 120              | everyday recordings           |
| `1440p`            | 2560x1440   | 60           | 120              | shorter, sharper videos       |
| `2160p`            | 3840x2160   | 60           | 120              | YouTube uploads in 4K         |
| `unchanged`        | as it is    | as in OBS    | as it is         | keep window and OBS untouched |

`runtime_profile` picks the preset: `attended` and `movie` record at `1080p`, `test` and
`benchmark` record at `test`, `observer` leaves everything `unchanged`, and `custom` reads
`recording_preset`. A single recording can ask for another one with the `preset` parameter of
`recording.start`.

A preset never exceeds the monitor. If the monitor the game window is on is smaller than the preset
in either direction, `recording.start` is refused with the size it needed and the size it found.

A minimized game window stops updating, so a recording of it would only show a frozen image. While
the window is minimized, `recording.start` refuses every provider that records the game window,
even with `recording_preset=unchanged`. `window.set` with `windowed` or `maximized` shows the
window again; it is refused while a recording preset holds the window.

## How the window is shown

- **Smaller than the monitor:** an ordinary window of exactly the preset size, kept inside the
  monitor.
- **Fills the monitor:** `recording_display_mode` decides. `borderless` (default) is a window
  without frame at the monitor's origin, `fullscreen` is real exclusive fullscreen and is only used
  when the monitor resolution matches the preset exactly. `windowed` refuses a preset that fills the
  monitor, since a window frame would no longer fit.

While recording, the game frame limit is lowered to the value in the table if it was higher. The
GUI scale stays as it is; `render.settings.set` with `guiScale` changes it, for example to give
the HUD at `1440p` the share of the picture it has at 1080p, and the session end puts it back. Once
the recording ends, stops on its
own or the session closes, the toolkit restores the window position, size, frame, maximized and
fullscreen state and the frame limit. A frame limit you changed yourself during the recording is
kept.

## OBS profiles

For every preset the add-on keeps its own OBS profile, so you configure nothing:

| Preset  | OBS profile                                |
|---------|--------------------------------------------|
| `test`  | `Minecraft Toolkit Test Runner (1280x720)` |
| `1080p` | `Minecraft Toolkit 1080p (1920x1080)`      |
| `1440p` | `Minecraft Toolkit 1440p (2560x1440)`      |
| `2160p` | `Minecraft Toolkit 2160p (3840x2160)`      |

- A missing profile is created on its first use from the profile that is active at that moment.
  It takes over the recording path and the recording encoder.
- On its first use the profile is set to simple output mode with "Indistinguishable Quality, Large
  File Size" and the NVENC preset P6, stereo audio at 48 kHz, and records as hybrid MP4 from OBS
  30.2
  on and as MKV before. The `test` profile uses "High Quality, Medium File Size" and P5 instead,
  for small files at medium quality. A slower preset than P6 brought no visible gain in a 2160p
  comparison, only a higher GPU load and dropped frames.
  An H.264 hardware encoder (NVENC, AMD, Apple) is replaced by its HEVC counterpart, which needs
  about half the space at the same quality. x264, AV1 and HEVC encoders stay as they are.
- The profile is then marked with `ProfileVersion` in the section `[MinecraftToolkit]` of its
  `basic.ini`. A marked profile keeps whatever you change in it, such as advanced output with a
  bitrate based VBR. Only an add-on version with new defaults sets it up once more.
- OBS asks to restart in a dialog when a profile switch changes the audio sample rate or channels,
  and that dialog holds every request until it is answered. Coming from a mono profile, such as a
  VTuber setup, it appears on the switch. OBS applies audio settings only at its start, so it keeps
  recording in mono until you restart it; start OBS with a stereo profile for recordings.
- Only values that differ are written, and OBS reloads the profile only then, so an up-to-date
  profile is switched to without delay.
- Every recording sets the canvas and output resolution of the profile to the preset and its frame
  rate to the recorded FPS. Everything else in the profile stays as you tuned it.
- A bitrate based VBR needs advanced output mode, whose encoder settings the OBS WebSocket API
  cannot
  write. Set it up in the toolkit profile in OBS yourself; the marker keeps it.
- After the recording OBS switches back to the profile that was active before. OBS refuses a profile
  switch while it is still recording, so the switch waits until OBS reports the recording stopped.

## OBS scene collection

Preset recordings take place in the add-on's own scene collection `Minecraft Toolkit`, so your own
scenes are never touched:

- On its first use the add-on creates the collection with the scene `Minecraft Toolkit`, a Game
  Capture `Minecraft Toolkit Game Capture` of the game window and a text source
  `Minecraft Toolkit Marker` that shows the markers. A missing part is added again, nothing is ever
  deleted, and whatever else you add to this collection is kept.
- Before every recording the Game Capture is pointed at the window of the running game again, since
  its executable differs between launchers. OBS needs a few seconds to hook a newly opened
  collection into the game, so the first seconds of a recording can stay black.
- The Game Capture also records the sound of the game and is unmuted before every recording, so it
  follows the game to whichever launcher started it. A second game audio source in this collection,
  such as an Application Audio Capture, records the sound twice; remove it.
- OBS keeps the position and size of a source in canvas pixels, so a source set up at 1080p covers
  only the top-left quarter of a 2160p canvas. Before every preset recording the add-on therefore
  fits every Game Capture and Window Capture of the toolkit scene into the canvas. Other sources
  keep
  their position and size.
- OBS saves the open scene collection before it loads another one, so unsaved changes in your own
  collection are kept. After the recording OBS switches back to the profile and the collection that
  were open before.
- While OBS streams, records or runs the virtual camera, a preset recording is refused, because
  switching profile or collection would interrupt that output. Stop it first or record with
  `recording_preset=unchanged`.
- If the game is killed during a recording, OBS stays on the toolkit profile and collection. Nothing
  is lost; switch back with the **Profile** and **Scene Collection** menus of OBS.

To record one of your own scenes instead, set `obs_scene` and, for visible markers,
`obs_marker_text_source`. The add-on then switches the profile and the program scene inside your
open collection, fits nothing, and switches both back after the recording. Without a preset
(`unchanged`) only the program scene is switched and restored.

## Tuning tips

Collected from the OBS, Minecraft and video creator communities. None of them is applied
automatically; they are a starting point for your own profiles.

### OBS

- Use a hardware encoder (NVENC, AMD AMF, Intel QuickSync, Apple VideoToolbox). x264 at 1440p or
  2160p costs game frames that a test run or a smooth recording needs.
- Prefer HEVC or AV1 for 1440p and 2160p if your GPU encodes them; the files are much smaller at
  the same quality. The toolkit profiles already switch to HEVC, AV1 is up to you.
- Record into hybrid MP4 or MKV, never plain MP4: a crash or a full disk leaves a plain MP4
  unreadable. MKV files can be turned into MP4 with "File" -> "Remux Recordings".
- For editing, switch the profile to advanced output and use CQP/CQ around 16 to 20 and a keyframe
  interval of 1 to 2 seconds; editors seek faster in such files.
- Put game audio and microphone on separate audio tracks (advanced output) to mix them later.
- Keep Rec. 709 and partial ("limited") color range, the defaults. Full range looks washed out on
  most players and on YouTube.
- On Windows, "Hardware-accelerated GPU scheduling" and running OBS as administrator help OBS keep
  its frame rate while the game uses the GPU fully.
- Look at "Stats" in OBS: "Frames missed due to rendering lag" means the GPU is overloaded, "Skipped
  frames due to encoding lag" means the encoder is. The add-on writes both into the run evidence.

### Minecraft

- Hide the HUD with F1 or with `render.settings`, which can hide HUD, crosshair, hand, chat and the
  action bar one by one. Hidden chat keeps its lines and shows the last 10 seconds again once it is
  shown; send `chat.clear` first, or use `chat: "shownClean"` in a timeline.
- Screen tutorials: `render.settings` with `pointer: true` (on by default in the `movie` profile)
  shows where the toolkit points and clicks. `durationTicks` on `gui.hover`, `gui.click` and
  `input.mouse.move` glides the pointer instead of jumping, `gui.drag` drags a slider or an item.
- Turn off "View Bobbing" and use "Smooth Lighting" for calmer pictures; a field of view of 70 to 80
  looks natural on video.
- The add-on camera paths (`addon.camera.play`) give smooth moves that a mouse cannot.
- Keep the game frame limit at a whole multiple of the recorded FPS, as the presets do (120 for 60),
  so every recorded frame is a fresh game frame.

### Short videos and YouTube

- Vertical shorts (9:16): record at `2160p` and crop a 1215x2160 strip in the editor, or at `1440p`
  for a 810x1440 strip scaled up to 1080x1920. Plugins such as "Aitum Vertical" for OBS record a
  vertical canvas next to the normal one.
- Upload in 1440p or 2160p even when the content was planned for 1080p; YouTube gives higher
  resolutions a better codec and bitrate, which keeps blocks and foliage sharp.
- Use 60 FPS for gameplay; fast camera turns stutter visibly at 30.
- Platform limits for length and size change over time, check the current upload help of the
  platform before cutting.

### Not supported: NVIDIA ShadowPlay

The NVIDIA app (ShadowPlay) offers no public interface to start or stop a recording. The only way
in would be its hotkeys, which needs injected operating system input, and the toolkit never sends
input outside the game. Use OBS, which is free and has a documented WebSocket interface.
