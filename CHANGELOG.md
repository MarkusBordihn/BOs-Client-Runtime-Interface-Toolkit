# Changelog

This change log includes the summarized changes. For the full changelog, please go to
the [GitHub History][history] instead.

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

- Added the initial release for Minecraft 26.3.

[history]: https://github.com/MarkusBordihn/BOs-Client-Runtime-Interface-Toolkit
