# Changelog

This change log includes the summarized changes. For the full changelog, please go to
the [GitHub History][history] instead.

### 1.1.0 (beta)

- Fixed a frozen day time or weather being saved into the world when leaving it.
- Changed the test runner to record every test as evidence run, opt out with `withoutRunEvidence()`.
- Changed the test runner to close all screens and release held input after every test.
- Added `capture.item` and `state.itemModel.get`, rendering an item and naming its sprite packs.
  Both need a loaded world.
- Added `resources.packs.get`, `resources.packs.select` and `resources.reload` for resource packs.
- Added `render.settings`, hiding the HUD, the crosshair, the hand and the chat one by one.
- Added the screen class hierarchy, the `screenInstanceOf` condition and slots for `gui.hover`.
- Added `addon.camera.play` and `addon.camera.keyframe.capture`, moving the camera along keyframes.
- Added world, command, render profile and resource pack helpers to the test runner.
- Added key, aim, teleport, `giveItem` and `equip` helpers to the test runner.
- Added `clickAndAwait`, `awaitWidget`, `assertNever`, tooltip locators and `withIndex` helpers.
- Added frame comparison, item renders and screenshot options to the test runner.
- Improved failure reports with the offered widgets, the actual condition values and the evidence.
- Improved the test runner to stop waiting for a crashed client and to log each test's duration.

### 1.0.0 (beta)

- Added the initial release for Minecraft 26.1.2.

[history]: https://github.com/MarkusBordihn/BOs-Client-Runtime-Interface-Toolkit
