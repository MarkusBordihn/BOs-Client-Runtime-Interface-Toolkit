# 🎬 Client Runtime Interface Toolkit Add-on (1.20.1)

[![Report an Issue](https://img.shields.io/badge/Report_an_Issue_%2F_Bug_%2F_Crash_%2F_Feature_Request-!?labelColor=black&color=grey&style=flat&logo=github)][issues]
[![Support me on Ko-fi](https://img.shields.io/badge/Support_me_on_Ko--fi-!?labelColor=black&style=flat&logo=ko-fi)][ko-fi]

The **Client Runtime Interface Toolkit Add-on** records client test sessions, so they can be
reviewed and evaluated later. It extends the [Client Runtime Interface Toolkit][core], a
client-side test kit that lets automated tests drive a real Minecraft client.

Most tests never need it. The add-on adds extra tools for the test cases that do, or that get much
easier with them: an NPC walking a route, a menu that breaks only after a few clicks, a scene where
the problem is hard to see in a single screenshot. I use it for exactly these cases in my own mods,
so it lives in this separate add-on and is only installed where it helps.

A failed test is easier to understand when you can watch it: what the client showed, from a view
that is not tied to the player's head, with markers at the moments the test chose. The recordings
are meant for exactly that: watch a failed run, catch a bug that only shows while something moves,
compare two runs before and after a change, or attach a video to an issue report. A fixed camera often shows the wrong thing, for example when an NPC walks out of the
picture or the player stands in front of a wall. So the camera can follow an entity or move along a
path, and a timeline runs camera, input and checks on one clock, so every run shows the same scene.

ℹ️ **Not a video production tool.** The add-on does not replace [ReplayMod][replaymod] or a
recording program, even though you can record any scene with it. There is no render optimization,
no frame-by-frame rendering and no correction of dropped frames: OBS records the game as it runs,
stutters included. For cinematic footage, use ReplayMod or a dedicated recording setup.

🚧 **Work in progress** 🚧

The add-on is in development and its camera commands are experimental, so names and parameters may
still change. Check the [Changelog][changelog] for what a release actually contains. The
[wiki][wiki-addon] explains every command with examples.

## Features ✨

### Recording with OBS 🎥

- **Confirmed recordings**: starts and stops OBS through its WebSocket interface and only reports a
  recording as started or stopped once OBS has confirmed it. If OBS stops a recording on its own,
  for example on a full disk, the run's evidence says so.
- **Recording presets** 🖥️: sizes the game window to 1080p, 1440p or 2160p and switches OBS to a
  matching profile and its own scene collection, restoring all of it afterwards. See
  [Recording][wiki-recording].
- **Recording markers** 🔖: `recording.marker` answers with the OBS timecode and shows the label
  in the video by a text source, so you can jump straight to the moment in question.
- **Recorder health** 📊: `addon.capture.stats` reports dropped frames and encoder lag, and both
  are written into the run's evidence, so a stuttering video is not mistaken for a stuttering game.

### Camera 📷

- **Fixed view**: `addon.camera.detach` shows the world from a position, yaw and pitch of its own
  instead of the player's eyes. With `mode: "follow"` it keeps an `offset` from an entity instead,
  picked by UUID or scoreboard `tag`, trails it by `smoothingTicks` and `lookSmoothingTicks`, can
  turn the offset with the entity (`offsetSpace`) and stays in front of walls (`avoidBlocks`).
- **Camera paths** 🛤️: `addon.camera.play` moves the view smoothly along 2 to 64 keyframes, with
  `linear` or `ease_in_out` easing, optional holds at the start and end, and an optional point or
  entity the view keeps facing. A path runs on game ticks and stops while the game is paused.
- **Camera moves** 🎬: `addon.camera.move` circles, pushes in, pulls out, slides, rises, flies over
  or hovers around a target in one request. Presets combine, `shake` adds a handheld look, and
  `dryRun` answers the start and end pose without moving the view.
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
  `config/client_runtime_interface_toolkit/timelines/<file>.json`. A file holds `name`, `tracks`,
  `renderSettings` and `chat`; `startRecording` and `marker` are passed with the start.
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
  It needs an open run and records with the recorder chosen by `recording.select`.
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
  `waitUntil` entry), `session.label`, `session.rotate`, `events.subscribe`, `events.unsubscribe`,
  `companion.subscribe`, `browser.pair`, `browser.revoke`, `world.create`, `world.leave`,
  `client.quit` and its own `addon.timeline.*` commands; `run.checkpoint` and `recording.marker`
  are allowed.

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

[replaymod]: https://www.replaymod.com/

[wiki-addon]: https://github.com/MarkusBordihn/BOs-Client-Runtime-Interface-Toolkit/wiki/Addon

[wiki-recording]: https://github.com/MarkusBordihn/BOs-Client-Runtime-Interface-Toolkit/wiki/Addon-Recording

[issues]: https://github.com/MarkusBordihn/BOs-Client-Runtime-Interface-Toolkit/issues

[core]: https://github.com/MarkusBordihn/BOs-Client-Runtime-Interface-Toolkit

[rate-limits]: https://github.com/MarkusBordihn/BOs-Client-Runtime-Interface-Toolkit/wiki/Configuration#request-limits

[changelog]: https://github.com/MarkusBordihn/BOs-Client-Runtime-Interface-Toolkit/blob/1.20.1/CHANGELOG.md

[license]: https://github.com/MarkusBordihn/BOs-Client-Runtime-Interface-Toolkit/blob/1.20.1/LICENSE.md
