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

The add-on is in development. The features below describe what it is built for; check the
[Changelog][changelog] for what a release actually contains.

## Features ✨

- **Confirmed recordings** 🎥: controls OBS and ReplayMod, and only reports a recording as started
  or stopped once the recorder has confirmed it. A recording that stops unexpectedly, for example
  on a full disk, marks the run as failed.
- **Recording presets** 🖥️: sizes the game window to 1080p, 1440p or 2160p and switches OBS to a
  matching profile and its own scene collection, restoring all of it afterwards. See
  [docs/RECORDING.md](../docs/RECORDING.md).
- **Recording markers** 🔖: every checkpoint of a test run is marked with the recorder's own
  timecode next to the game tick, so you can jump straight to the moment in question.
- **Recorder health** 📊: dropped frames and encoder lag are written into the run's evidence
  bundle, so a stuttering video is not mistaken for a stuttering game.
- **Detached camera** 📷: a fixed, orbiting, following or focusing view with its own field of view,
  independent of the player. The player's own view is always restored afterwards.
- **Camera paths** 🛤️: smooth keyframed camera moves that never change game ticks and can be
  cancelled at any point.
- **Timeline** ⏱️: one tick clock that lines up camera paths, toolkit commands and test
  checkpoints.

## Safety and Security 🛡️

The add-on follows every rule of the core toolkit and adds none of its own exceptions:

- Every add-on command goes through the same access checks as a core command.
  `control_access=none` switches it off together with the core.
- OBS is only reached on your own computer; a non-loopback address disables the OBS connection
  with a warning.
- On a multiplayer server the detached camera is only available when that server has granted it,
  so the add-on cannot be used to look through walls where the operator did not allow it.

## Installation and Compatibility 📦

- Requires the **Client Runtime Interface Toolkit** core mod.
- Minecraft **1.20.1**, Java 17, **Fabric** and **Forge**; the Forge jar also runs on **NeoForge**.
- Client only. OBS and ReplayMod are optional; without them the add-on reports the recorder as
  unavailable. ReplayMod exists for Fabric only on 1.20.1.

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

[changelog]: https://github.com/MarkusBordihn/BOs-Client-Runtime-Interface-Toolkit/blob/1.20.1/CHANGELOG.md

[license]: https://github.com/MarkusBordihn/BOs-Client-Runtime-Interface-Toolkit/blob/1.20.1/LICENSE.md
