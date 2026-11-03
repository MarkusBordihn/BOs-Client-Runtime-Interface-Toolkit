# 🎬 Client Runtime Interface Toolkit Add-on (1.20.1)

[![Client Runtime Interface Toolkit Add-on Versions](http://cf.way2muchnoise.eu/versions/Minecraft_CURSEFORGE_PROJECT_ID_all.svg)](https://www.curseforge.com/minecraft/mc-mods/client-runtime-interface-toolkit-addon)

[![Download on CurseForge](http://cf.way2muchnoise.eu/title/CURSEFORGE_PROJECT_ID.svg)](https://www.curseforge.com/minecraft/mc-mods/client-runtime-interface-toolkit-addon)
[![CurseForge Downloads](http://cf.way2muchnoise.eu/full_CURSEFORGE_PROJECT_ID_downloads.svg)](https://www.curseforge.com/minecraft/mc-mods/client-runtime-interface-toolkit-addon)

[![Download on Modrinth](https://img.shields.io/badge/dynamic/json?labelColor=black&color=grey&label=&query=title&url=https://api.modrinth.com/v2/project/MODRINTH_PROJECT_ID&style=flat&logo=modrinth)](https://modrinth.com/mod/client-runtime-interface-toolkit-addon)
[![Modrinth Downloads](https://img.shields.io/badge/dynamic/json?labelColor=black&color=grey&label=&suffix=%20downloads&query=downloads&url=https://api.modrinth.com/v2/project/MODRINTH_PROJECT_ID&style=flat&logo=modrinth)](https://modrinth.com/mod/client-runtime-interface-toolkit-addon)

[![Report an Issue](https://img.shields.io/badge/Report_an_Issue_%2F_Bug_%2F_Crash_%2F_Feature_Request-!?labelColor=black&color=grey&style=flat&logo=github)][issues]
[![Support me on Ko-fi](https://img.shields.io/badge/Support_me_on_Ko--fi-!?labelColor=black&style=flat&logo=ko-fi)][ko-fi]

The **Client Runtime Interface Toolkit Add-on** records client test sessions, so they can be
reviewed and evaluated later. It extends the [Client Runtime Interface Toolkit][core], a
client-side test kit that lets automated tests drive a real Minecraft client.

A failed test is easier to understand when you can watch it: what the client showed, from a view
that is not tied to the player's head, with every checkpoint marked in the recording. None of this
is needed to run a test, so it lives in this separate add-on and is only installed where it helps.

🚧 **Work in progress** 🚧

The add-on is in development and its camera commands are experimental, so names and parameters may
still change. Check the [Changelog][changelog] for what a release actually contains.

## Features ✨

### Recording with OBS 🎥

- **Confirmed recordings**: starts and stops OBS through its WebSocket interface and only reports a
  recording as started or stopped once OBS has confirmed it. If OBS stops a recording on its own,
  for example on a full disk, the run's evidence says so.
- **Recording presets** 🖥️: sizes the game window to 1080p, 1440p or 2160p and switches OBS to a
  matching profile and its own scene collection, restoring all of it afterwards. See
  [docs/RECORDING.md](../docs/RECORDING.md).
- **Recording markers** 🔖: every marker of a test run is stored with the OBS timecode and shown
  in the video by a text source, so you can jump straight to the moment in question.
- **Recorder health** 📊: `addon.capture.stats` reports dropped frames and encoder lag, and both
  are written into the run's evidence, so a stuttering video is not mistaken for a stuttering game.

### Camera 📷

- **Fixed view**: `addon.camera.detach` shows the world from a position, yaw and pitch of its own
  instead of the player's eyes. With `mode: "follow"` it keeps an `offset` from an entity instead
  and trails it by `smoothingTicks`.
- **Camera paths** 🛤️: `addon.camera.play` moves the view smoothly along 2 to 64 keyframes, with
  `linear` or `ease_in_out` easing, optional holds at the start and end, and an optional point or
  entity the view keeps facing. A path runs on game ticks and stops while the game is paused.
- **Facing an entity**: `lookAt: {entity, anchor}` keeps the view on the entity's `eyes` (default)
  or `center` in every frame. If the entity disappears, the view holds its last known position and
  `targetLost` turns true.
- **Clear sight check**: `addon.camera.check` takes a path like `addon.camera.play` and lists, at
  evenly spaced `samples`, the blocks between the camera and its `lookAt` target, cobwebs and
  lanterns included. It does not move the view.
- **Keyframes from the game**: `addon.camera.keyframe.capture` reports where the player looks right
  now, in exactly the shape `addon.camera.play` takes, so you fly to a spot and capture it.
- **Player in view**: `showPlayer` draws the player in the shot, for example to film them walking.
- **Clean picture**: the experience bar and other HUD parts stay visible in a detached view;
  `render.settings` with `hud: false` hides them.
- **Always returned**: `addon.camera.release` gives the view back to the player, and so does a
  closed session, a failed run or a stopping toolkit. `addon.camera.get` reports the view and how
  the last path went.

### Timeline 🎞️

- **Parallel tracks**: `addon.timeline.start` runs up to 8 tracks side by side on one tick clock,
  for example a camera path in one track and the actor's clicks in another. Each track runs its
  entries in order; a slow command holds only its own track.
- **Entries**: a toolkit command (`command`, `params`), a pause (`waitTicks`), an absolute point on
  the clock (`atTick`) or a wait for a condition (`waitUntil`, sent as `wait.until`).
- **Results and soft checks**: with `keepResult`, a `command` or `waitUntil` entry reports its
  result in `addon.timeline.get`; with `continueOnFailure`, a failed entry reports its error there
  and the track goes on instead of failing the timeline.
- **Inline or from a file**: pass `tracks` directly, or `file` to load
  `config/client_runtime_interface_toolkit/timelines/<file>.json` with the same shape.
- **Timing report**: `addon.timeline.get` reports the tick and the milliseconds since tick 0 at
  which each entry started, so cut points can be taken from a `recording.marker` sent on tick 0.
- **Progress and control**: `addon.timeline.get` also reports `completedEntries`, `entryCount`
  and `progressPercent`, counted in entries, not ticks. `addon.timeline.pause` holds the clock,
  `addon.timeline.resume` lets it run on. A pause does not hold a camera path started before it,
  a pending `waitUntil` keeps counting toward its timeout, and held input stays held.
- **Waiting for the end**: `addon.timeline.await` answers once the timeline has completed, failed
  or was cancelled, with the same state as `addon.timeline.get`, so no polling is needed. After
  `timeoutMillis` it answers with `TIMEOUT` and the timeline runs on.
- **Starting with the recording** 🎥: with `startRecording: true` the timeline starts the recording
  first and stays in the state `starting` until the recorder confirms it; only then runs tick 0.
  `marker` sends a `recording.marker` with that label on tick 0, and `addon.timeline.get` reports
  its timecode as `marker`. Cancelling during `starting` does not stop the recording.
- **Clean scene**: `renderSettings` takes the same keys as `render.settings.set` and applies them
  before tick 0 and before the recording starts. `chat` is a shortcut: `hidden`, `shown`, or
  `shownClean`, which empties the chat history first. Once the timeline completes, fails or is
  cancelled, these keys go back to their defaults with `render.settings.reset`.
- **Fails alone**: a broken file or entry is refused with the reason, and a failing entry ends only
  its own timeline; the next `addon.timeline.start` works as before.
- **Like a camera path**: the clock stops while the game is paused, for example by the pause menu
  or the vanilla options. A screen that does not pause the game, such as the inventory or the
  screens of Easy NPC, lets it run on. Only one timeline runs at a time. `addon.timeline.cancel`, a
  failed entry or a failed run return the camera and release all held input.

## Safety and Security 🛡️

The add-on follows every rule of the core toolkit and adds none of its own exceptions:

- Every add-on command goes through the same access checks as a core command.
  `control_access=none` switches it off together with the core.
- OBS is only reached on your own computer; a non-loopback address disables the OBS connection
  with a warning.
- The camera commands work in singleplayer only, so the add-on cannot be used to look through
  walls on a multiplayer server.
- Every timeline entry is checked like a command sent by the session itself and counts against its
  [request budget][rate-limits]. A timeline refuses `run.begin`, `run.end`, `wait.until` (use a
  `waitUntil` entry), session, event, pairing, world create and leave, `client.quit` and its own
  `addon.timeline.*` commands; `run.checkpoint` and `recording.marker` are allowed.

## Installation and Compatibility 📦

- Requires the **Client Runtime Interface Toolkit** core mod.
- Minecraft **1.20.1**, Java 17, **Fabric** and **Forge**; the Forge jar also runs on **NeoForge**.
- Client only. OBS 28 or newer is optional; without it the add-on reports the recorder as
  unavailable, and the camera still works.

## For developers 🧑‍💻

```powershell
.\gradlew -p core -q --console=plain build
.\gradlew -p addon -q --console=plain build
```

The add-on compiles against the core from the local Maven repository. Every core `build` publishes
it there, so build the core first after changing it. The add-on registers its commands,
capabilities and recorders through the toolkit's extension API.

All packages live below `de.markusbordihn.clientruntimeinterfacetoolkit.addon`, never in a package
of the core: Forge does not allow the same package in two mod jars.

## License ⚖️

The [MIT LICENSE][license] applies only to the code in this repository. Images, models and other
assets are explicitly excluded.

[ko-fi]: https://ko-fi.com/Kaworru

[issues]: https://github.com/MarkusBordihn/BOs-Client-Runtime-Interface-Toolkit/issues

[core]: https://github.com/MarkusBordihn/BOs-Client-Runtime-Interface-Toolkit

[rate-limits]: https://github.com/MarkusBordihn/BOs-Client-Runtime-Interface-Toolkit/blob/1.20.1/README.md#request-limits

[changelog]: https://github.com/MarkusBordihn/BOs-Client-Runtime-Interface-Toolkit/blob/1.20.1/CHANGELOG.md

[license]: https://github.com/MarkusBordihn/BOs-Client-Runtime-Interface-Toolkit/blob/1.20.1/LICENSE.md
