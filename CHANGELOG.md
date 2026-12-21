# Changelog

This change log includes the summarized changes. For the full changelog, please go to
the [GitHub History][history] instead.

### 2.5.0

- Fixed client tests crashing at start with Jade when its onboarding screen was closed.
- Fixed client tests waiting 30 s for a world when a mod's config file was busy.
- Fixed `checkState` results being named as the failure in a failed test's evidence.
- Changed each client test run to unpack the game's native libraries into its own folder.
- Changed `lookAt` and `useOnBlock` to fail at once when a block is hidden, naming the obstacle.
- Changed client tests to respawn a dead player before the next test and in `ensureWorld`.
- Changed key presses in a world to use the game's key handler, so Forge mod keys react too.
- Changed `camera.look` to turn in every frame and ease in and out; `easing: linear` turns evenly.
- Changed the cooperation protocol to version 7, so client and server must run the same version.
- Added `path: natural` and turns of up to 600 ticks to `camera.look`.
- Added `camera.track`, keeping the view on a point or an entity while the player walks.
- Added `addon.camera.move` with combinable presets, and `shake` for `play` and `move`.
- Added `control.player.walk`, `walkTo` and `walkAlong` to walk straight lines along given points.
- Added a block face to `lookAt` and `useOnBlock` to aim at one side of a block.
- Added `takeItem`, `quickMoveSlot` and `respawn` helpers.
- Added `state.server.player.canBreak` and `assertUnbreakable` to ask if a block can be broken.
- Added `awaitFirst`, which tells which of several conditions was met first.
- Added the waits `playerStill`, `onGround` and `airAtLeast`.
- Added `air`, `maxAir`, `inWater` and `onClimbable` to the player state.

### 2.4.0

- Fixed the add-on camera view sinking to the feet after detaching and rising after release.
- Fixed timelines accepting `world.join`, which always fails inside a world.
- Fixed a slow `chatMessage` pattern freezing the client; matching now stops after 50 ms.
- Fixed a crop far outside the frame wrapping around into it instead of being refused.
- Fixed an unreadable cooperation message on Forge raising an error instead of being skipped.
- Fixed opening a world with experimental settings sometimes crashing Forge with a lock error.
- Fixed `revocationReason` on Forge and NeoForge naming a left server when none was joined.
- Changed `control.command.run` to allow 8192 characters and entity NBT to allow 16 KiB.
- Changed the cooperation protocol to version 6, so client and server must run the same version.
- Changed client test sessions to hide the EMI, JEI and REI item list; `recipeViewer` shows it.
- Added `world.list`, `world.open`/`openWorld` and `reopenWorld` to list, open and reopen saves.
- Added GUI regions, so mods can make self-drawn cells, doors and tabs clickable by id or label.
- Added `cropTo` and `regionTo` set to `screen`, limiting captures to the open screen's panel.
- Added `minimumClusterSize` to compares, ignoring small changed areas such as drifting clouds.
- Added `tag` targets, `offsetSpace`, `lookSmoothingTicks` and `avoidBlocks` to the add-on camera.
- Added `mergeEntityNbt` and `SnbtFile.read` for large entity NBT kept in SNBT or JSON files.
- Added `recipeViewer` to show or hide the EMI, JEI and REI item list; `recipeViewers` reports it.
- Improved screenshots at high resolutions, stalling the frame about 15 % shorter at 4K.

### 2.3.0

- Fixed the NeoForge client disconnecting from servers that run neither the toolkit nor its plugin.
- Fixed the Forge client crashing on Paper and vanilla servers in a development environment.
- Fixed a session render profile's day time and weather missing a world the session creates.
- Fixed a state read right after a command sometimes still showing the state before it.
- Fixed `control_access=none` leaving add-on commands such as the camera and timeline usable.
- Fixed clicks and moves right after joining a world being ignored by the server.
- Changed client test worlds to stay at a clear noon, with day and weather cycles stopped.
  For a running clock or rain, set `daylightCycle` or `weatherCycle` in `withRenderSettings`.
- Changed client test worlds to stop natural mob spawning; spawn eggs and commands still spawn.
- Changed `withRenderSettings` to add to the session defaults instead of replacing them.
- Changed control on multiplayer servers to need the server's consent, see the "Multiplayer" wiki.
- Changed `allow_multiplayer_control` to cover only offline-mode servers on this machine.
  It now defaults to `true`.
- Changed `ensureWorld` to refuse on a multiplayer server instead of touching its world.
- Changed the cooperation protocol to version 5, so client and server must run the same version.
- Added a Paper plugin and a MOTD marker for servers to grant control, see the "Multiplayer" wiki.
- Added `world.join` and `joinServer` to connect the client to a server from the title screen.

### 2.2.0 (beta)

- Fixed a held attack not mining blocks while the toolkit drives the client.
- Fixed `target.changed` not firing between two mobs of the same type.
- Fixed a client test with a failed setup blocking the evidence run of the next test.
- Fixed animals wandering through client test scenario worlds.
- Fixed the first inventory read after a client start sometimes answering without an inventory.
- Fixed client tests on Windows leaving the game window on your desktop instead of desktop 2.
- Fixed each client test class waiting for the player to fall from a removed test scene.
- Fixed `Until.chunksRendered` passing after a teleport before the player's chunk is shown.
- Changed `holdTicks` to allow 600 ticks; without it, a held mouse button releases after 100.
- Changed `ensureWorld` to put a falling player back on the first spot it stood on.
- Changed client tests to skip the remaining tests once the client is lost, naming the reason.
- Changed client test runs to print one line per test and a `Test results` block with failures.
  Slow test warnings and start progress only stay in the run's `results`.
- Added `mineBlock`, `holdAttack`, `holdUse`, `attack`, `lookAtEntity` and `attackEntity` helpers.
- Added `destroyStage` to block targets and the waits `destroyStageAtLeast` and `Until.not`.
- Added `nbt` to inventory and GUI item stacks, with the data components the client knows.
- Added `targeted`, `health` and `maxHealth` to `state.entities.get`.
- Added `-Pclientruntime.failFast` and `-Pclientruntime.rerun` to stop early or rerun reused runs.

### 2.1.0 (beta)

- Fixed minimized game windows not being reported and temporary options saved to `options.txt`.
- Fixed `input.key` ignoring mouse button bindings and hover effects not following the pointer.
- Fixed `runCommand` and `clickAndAwait` missing fast replies and `recording.stop` answering early.
- Fixed client tests timing out while NeoForge loads and `ensureWorld` leaving chat feedback.
- Changed `recording.start` to refuse a minimized game window; client tests restore it on attach.
- Changed `ensureWorld` to recreate a loaded world whose difficulty, type or seed differs.
- Changed the cooperation protocol to version 4, so client and server must run the same version.
- Changed the `movie` profile to show a gliding pointer; it and `test` hide the autosave indicator.
- Changed client test runs to allow 100 requests per second; errors give `retryAfterMillis`.
- Added a screen pointer, `gui.drag`, gliding cursor moves and `role` targets for widgets.
- Added `window.set`, `window.reset` and `render.settings` for GUI scale, scoreboard and autosave.
- Added control of difficulty, weather, `/data`, scoreboards, entity clearing and scene resets.
- Added `control.command.run` and `chat.clear`, running commands and clearing chat silently.
- Added waits such as `chatMessage` and `chunksRendered`, new events and more entity state.
- Added test runner helpers for the new controls and extension events, and per-run reuse times.
- Improved screenshots, waits, widget lookups and pack selection to skip needless work.

### 2.0.0 (beta)

- Fixed `gui_scale` ending a step lower on Fabric when the window grows at startup.
- Fixed a blurry, wrongly clipped GUI on Fabric when the window grows at startup.
- Fixed skipped client tests recording their evidence run as failed instead of aborted.
- Fixed a hidden HUD from `render.settings` still showing the hotbar, health and food on Forge.
- Fixed the add-on camera on Forge and NeoForge still showing the player's own view.
- Fixed the add-on camera still drawing the player on NeoForge; only its shadow stays visible there.
- Changed the cooperation protocol to version 3, so client and server must run the same version.
- Changed `withWorld`, `ensureWorld` and `recreateWorld` to take a `WorldSetup`, not `Parameters`.
- Changed `ensureWorld` to apply game mode and game rules to an already loaded world as well.
- Changed client tests to time out after 60 s and waits after 30 s; `@Timeout` raises the limit.
- Changed a timed out wait inside a test to fail as an assertion instead of an error.
- Changed an unanswered request to drop a frozen client, so the remaining tests fail at once.
- Changed the test runner to close screens and release input before `@AfterEach` runs.
- Changed client test sessions to hide chat and toasts; `withRenderSettings` shows them again.
- Changed passed client test runs to be reused for 60 minutes while the mod is unchanged.
  Pass `--rerun` or set `reusePassedRunMinutes = 0` to run them anyway.
- Changed `control.world.time` to accept 24000 and more, which also sets day count and moon phase.
- Changed client tests on Windows to move the game window to another virtual desktop if one exists.
  `move_window_to_other_desktop=false` with `runtime_profile=custom` keeps it on your desktop.
- Added `showPlayer` to `addon.camera.detach` and `addon.camera.play`, drawing the player in view.
- Added `control.world.gameRules`, `control.player.gameMode` and `WorldSetup` for test worlds.
- Added test runner helpers for waits, inventory, game files, logs, player state and screen areas.
- Added the toolkit runtime and a `clientTest` run (not on Forge) to client test plugin defaults.
- Improved screenshot file names to keep parts up to 32 characters, shortening longer ones mid-name.

### 1.1.0 (beta)

- Fixed a frozen day time or weather being saved into the world when leaving it.
- Fixed the test runner failing to create a world on Forge and NeoForge while mods still load.
- Fixed the test runner failing to create a world without game rules ("Unknown game rule").
- Fixed the test runner losing the first key press after a new world, sent to "Loading terrain".
- Fixed failure reports of waits with `settled` hiding the actual condition values.
- Fixed the screenshot overview showing "Screenshot unreadable" for a deleted screenshot.
- Fixed the toolkit's own game tests running along with the game tests of every Fabric mod using it.
- Fixed the toolkit's own game tests running along with those of every NeoForge mod using it.
- Fixed client test Gradle plugins of different Minecraft versions overwriting each other locally.
- Fixed the OBS `capture.stats` note reporting no output frames for a recording with a preset.
- Fixed OBS recordings at 1440p and 2160p showing only the top-left part of the game window.
- Fixed dropped items and mobs staying behind in an area replaced by a fill or a placed structure.
- Changed the client test Gradle plugin to load through its per Minecraft version artifact.
- Changed the cooperation protocol to version 2, so client and server must run the same version.
- Changed the test runner to close all screens, release input and record evidence after each test.
- Changed `assertState` and `assertLayoutClean` to throw an `AssertionError` on a failed condition.
- Changed client test runs to fail when Forge or NeoForge report a mod loading warning.
- Changed OBS recordings to 1080p at 120 FPS; `recording_preset=unchanged` keeps the old setup.
- Changed preset recordings to use their own OBS scene collection "Minecraft Toolkit".
- Changed preset recordings to be refused while OBS streams, records or runs the virtual camera.
- Changed `obs_scene` recordings to switch back to the previous OBS scene afterwards.
- Changed preset recordings to scale the GUI, so the HUD keeps its 1080p share of the picture.
- Added the `benchmark` runtime profile, keeping the graphics and setting render distance 12.
- Added item renders, resource pack control and `render.settings` hiding HUD, hand and chat.
- Added server-side fill, entity spawn and remove, structure place and save, and inventory clear.
- Added `yaw`, `pitch` and operator-only `nbt` to entity spawns, e.g. a shorn red sheep.
- Added `TestArea.blockAt` and `positionAt`, counting scene coordinates from the area's corner.
- Added `itemCount`, `entityPresent` and `screenInstanceOf` wait conditions.
- Added test runner helpers for worlds, fixtures, structures, inventory, input and screenshots.
- Added `addon.camera.play`, moving the camera along captured keyframes.
- Added a client test Gradle plugin, replacing the client test script copied into each mod.
- Added OBS recording presets up to 2160p, borderless or fullscreen, each with its own OBS profile.

### 1.0.0 (beta)

- Added the initial release for Minecraft 26.1.2.

[history]: https://github.com/MarkusBordihn/BOs-Client-Runtime-Interface-Toolkit
