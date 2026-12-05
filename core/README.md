# 🧪 Client Runtime Interface Toolkit (1.21.1)

[![Client Runtime Interface Toolkit Versions](http://cf.way2muchnoise.eu/versions/Minecraft_1715018_all.svg)](https://www.curseforge.com/minecraft/mc-mods/client-runtime-interface-toolkit)

[![Download on CurseForge](http://cf.way2muchnoise.eu/title/1715018.svg)](https://www.curseforge.com/minecraft/mc-mods/client-runtime-interface-toolkit)
[![CurseForge Downloads](http://cf.way2muchnoise.eu/full_1715018_downloads.svg)](https://www.curseforge.com/minecraft/mc-mods/client-runtime-interface-toolkit)

[![Download on Modrinth](https://img.shields.io/badge/dynamic/json?labelColor=black&color=grey&label=&query=title&url=https://api.modrinth.com/v2/project/iTsy2zuT&style=flat&logo=modrinth)](https://modrinth.com/mod/client-runtime-interface-toolkit)
[![Modrinth Downloads](https://img.shields.io/badge/dynamic/json?labelColor=black&color=grey&label=&suffix=%20downloads&query=downloads&url=https://api.modrinth.com/v2/project/iTsy2zuT&style=flat&logo=modrinth)](https://modrinth.com/mod/client-runtime-interface-toolkit)

**Client Runtime Interface Toolkit** is a **test framework library** for Minecraft mods with **JUnit
5 integration**. Your tests drive a real Minecraft client: open screens, click buttons, spawn
entities, check what is shown and take screenshots. Think of Selenium or Playwright, but for
Minecraft screens, widgets and rendering.

🚧 **Beta:** ready to try, but use it at your own risk.

## Why it exists 💡

I built it for the configuration UI of [Easy NPC][easy-npc]: around 500 UI elements like screens,
tabs, buttons, checkboxes and options. After every change I had to click through most of them by
hand, and a full pass over all my mods on all loaders takes around four hours. Part of that I paid
play testers for. Now the tests do it: the 119 client tests of Easy NPC run on Fabric and Forge
side by side in about 7 minutes, and I see right away when something is broken. I used the toolkit
internally for months before releasing it.

What it is used for:

- 🔁 **Regression tests** after every change, on every loader.
- 🐞 **Troubleshooting:** a bug report becomes a test that walks, clicks and types its way to the
  problem, and keeps screenshots and logs of what happened.
- 🎥 **Recordings** of test runs with the [add-on][addon], to watch a failure later, compare two
  runs or attach a video to an issue report.

The wiki page [Why this toolkit exists][wiki-why] has the full story.

|                                       | Unit tests | Game tests       | Client tests (this toolkit) |
|---------------------------------------|------------|------------------|-----------------------------|
| Runs in                               | plain JVM  | dedicated server | real client with a window   |
| Sees screens, widgets and buttons     | ❌          | ❌                | ✅                           |
| Sees rendered entities and effects    | ❌          | ❌                | ✅                           |
| Checks keys, clicks and client events | ❌          | ❌                | ✅                           |

Unit tests and game tests stay the right tool for logic and server behavior. This toolkit closes
the gap they leave on the client side.

## ⚠️ Not a cheat or a bot

- ❌ **Not** for auto farming, AFK bots or any advantage on other people's servers.
- ❌ Nothing decides on its own: every click, key press and wait is a step you wrote into a test,
  and it runs the same steps on every run.
- 🔒 Works **only on your own computer** (`127.0.0.1`), with a secret that changes on every start.
- 🖥️ **Always shows on screen** when the client can be controlled.
- 🔌 The player can **disconnect it at any time** with the **Pause** key or _"Disconnect toolkit"_
  in the pause menu. It stays off until Minecraft is restarted.
- 🌐 On multiplayer servers, input from the toolkit is **refused** unless the server agrees: a
  Fabric, Forge or NeoForge server runs the toolkit mod, a Paper server the toolkit plugin, and its
  operator allowed you. A local offline test server is allowed on its own.
- 💤 The test runner inside the jar does nothing unless a test starts it.

Feature requests that weaken these protections will not be accepted.

## How a test run works 🔁

1. `gradlew allClientTests` starts your JUnit client tests for every loader.
2. The test runner starts your development client (`runClient`), or attaches to one you started
   by hand, and creates a test world when the test asks for one.
3. Each test runs its steps: open a screen, click a button, spawn an entity, wait for a condition,
   assert, take a screenshot.
4. After every test the runner closes all screens and releases held input, so the next test starts
   clean. A failed test leaves its screenshots and an evidence bundle in `.client_test/`.

## Features ✨

- Read the open screen with its widgets, the player, the inventory, the world and nearby entities.
- Click, hover and type by widget text or translation key instead of pixel coordinates.
- Press keys and key bindings, use items, open block screens, run commands, teleport the player.
- Set up test worlds: void or flat, game mode, game rules, day time, filled areas, spawned entities.
- Wait for and assert on the client state, including a layout check for widgets that overlap, stick
  out of the screen or show untranslated text.
- Screenshots that carry suite, test and versions in the PNG metadata, never the overlay.

## Testing your own mod 🧩

The toolkit and its Gradle plugin come from Maven Local: clone the repository, check out the branch
of your Minecraft version and run `./gradlew -p core build`. Then apply the plugin in the root
project of your mod:

```groovy
buildscript {
  repositories {
    mavenLocal {
      content {
        includeGroup 'de.markusbordihn.clientruntimeinterfacetoolkit'
      }
    }
  }
  dependencies {
    classpath 'de.markusbordihn.clientruntimeinterfacetoolkit:'
        + "client_runtime_interface_toolkit-gradle-plugin-${minecraft_version}:2.3.0"
  }
}

apply plugin: 'de.markusbordihn.clientruntimeinterfacetoolkit.client-test'
```

The plugin adds a `clientTest` source set to `:Common`, puts the toolkit into the development client
of a test run only and registers `clientTest` per loader and `allClientTests`. Forge needs a
`clientTest` run next to `client`; the [Getting Started][wiki-getting-started] wiki page shows it.

### A vanilla screen

```java
class OptionsScreenTest {

  @RegisterExtension
  static final GameClientExtension CLIENT =
      GameClientExtension.shared(builder -> builder.withWindowSize(854, 480));

  @Test
  void optionsScreenShowsVideoSettings() {
    CLIENT.clickAndAwaitScreen(By.translationKey("menu.options"));
    CLIENT.assertState(
        Until.screen("minecraft:options"),
        Until.widgetPresent(By.translationKey("options.video")));
    CLIENT.assertLayoutClean();
    CLIENT.saveScreenshot("options");
  }
}
```

The test starts a client at the title screen, opens the options, checks that the _"Video
Settings..."_ button is there and nothing overlaps or sticks out, and saves a screenshot. On the
Fabric run it lands in `.client_test/fabric-clientTest/screenshots/OptionsScreenTest/`.
Translation keys find a widget in every language; `By.text("Options...")` works too, but only in
English.

### Your own screen and entities in a test world

```java
class MyModClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT =
      GameClientExtension.shared(
          builder -> builder.withWorld(WorldSetup.creative().withType(WorldType.VOID)));

  @Test
  void settingsScreenOpensWithItsKey() {
    CLIENT.pressBindingAndAwaitScreen("key.mymod.settings");
    CLIENT.assertState(Until.screenInstanceOf("com.example.mymod.client.SettingsScreen"));
    CLIENT.assertLayoutClean();
  }

  @ParameterizedTest
  @ValueSource(strings = {"mymod:knight", "mymod:wizard"})
  void entityRendersInView(String entityType) {
    CLIENT.fill(TestArea.between(-3, 100, -1, 3, 100, 6), "minecraft:stone");
    CLIENT.teleport(0.5, 101, 0.5, 0, 0);
    CLIENT.spawnEntity(entityType, 0.5, 101, 4.5, true);
    CLIENT.await(Until.entityPresent(Parameters.of("type", entityType)));
    CLIENT.await(Until.ticksElapsed(20));
    CLIENT.saveScreenshot(entityType);
  }
}
```

`shared()` starts one client for the whole test run, creates a void creative world and hands it to
every test class. The second test builds a stone platform, places the player on it, spawns each
entity in front of the camera and saves a screenshot of it.

## Real examples: Easy NPC 📚

[Easy NPC][easy-npc-github] tests its client side with this toolkit, and the tests are open source:

- [NPC tests][easy-npc-core-tests]: every NPC model renders in view, right-click opens a dialog,
  dialog buttons work, NPCs sit on the player's shoulder on the right side, killed NPCs come back
  with revive, Easy Model Entities profiles render and switch.
- [Configuration UI tests][easy-npc-config-ui-tests]: every button and tab of the configuration
  screens opens and renders, all dialog, condition, action and faction editors render, and a saved
  name, dialog text or display attribute reaches the server and is shown again after reopening.

The [Examples][wiki-examples] wiki page shows how Easy NPC and Easy Mob Farm set up their tests.

## Configuration ⚙️

Settings live in `config/client_runtime_interface_toolkit/toolkit.properties`. The most important
one is `runtime_profile`:

- `attended` (default): someone sits in front of the client, a click takes control back.
- `test`: unattended test runs with low volume, no music and reduced graphics.
- `benchmark`: like `test`, with the player's graphics and a render distance of 12.
- `movie`: like `test`, meant to be watched, at full volume.
- `observer`: mouse, focus and pause stay with the player, and no overlay is drawn.
- `custom`: every option is taken from the file.

`control_access=none` turns every kind of control off. The [wiki][wiki] describes all settings and
the test runner in full.

[easy-npc]: https://www.curseforge.com/minecraft/mc-mods/easy-npc

[easy-npc-github]: https://github.com/MarkusBordihn/BOs-Easy-NPC

[easy-npc-core-tests]: https://github.com/MarkusBordihn/BOs-Easy-NPC/tree/1.21.1/core/Common/src/clientTest/java/de/markusbordihn/easynpc/clienttest

[easy-npc-config-ui-tests]: https://github.com/MarkusBordihn/BOs-Easy-NPC/tree/1.21.1/config-ui/Common/src/clientTest/java/de/markusbordihn/easynpc/configui/clienttest

[wiki]: https://github.com/MarkusBordihn/BOs-Client-Runtime-Interface-Toolkit/wiki

[wiki-why]: https://github.com/MarkusBordihn/BOs-Client-Runtime-Interface-Toolkit/wiki/Why-This-Toolkit

[addon]: https://github.com/MarkusBordihn/BOs-Client-Runtime-Interface-Toolkit/tree/1.21.1/addon

[wiki-examples]: https://github.com/MarkusBordihn/BOs-Client-Runtime-Interface-Toolkit/wiki/Examples

[wiki-getting-started]: https://github.com/MarkusBordihn/BOs-Client-Runtime-Interface-Toolkit/wiki/Getting-Started
