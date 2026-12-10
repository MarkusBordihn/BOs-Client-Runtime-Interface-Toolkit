# BOs-Client-Runtime-Interface-Toolkit

**Client Runtime Interface Toolkit** is a test framework for Minecraft mods with JUnit 5
integration. Your tests drive a real Minecraft client: open screens, click buttons, spawn entities,
check what is shown and take screenshots.

It is used for regression tests after every change, for reproducing bug reports step by step, and
with the add-on for recording test runs to watch them later. It is not a cheat or a bot: see
[Why this toolkit exists][wiki-why].

The client binds a loopback WebSocket and answers commands about its own state, pushes events,
injects synthetic input and takes screenshots. It never binds anything but `127.0.0.1`, and on a
multiplayer server it only acts with that server's consent, given by the toolkit mod on a Fabric,
Forge or NeoForge server or by the [Paper plugin](core/Paper/README.md) on a Paper server.

## Modules

- [core](core/README.md): the toolkit mod with the JUnit test runner.
- [addon](addon/README.md): optional OBS recording, camera paths and timelines for test sessions.

## Quick start

The toolkit and its Gradle plugin come from Maven Local. Build the core once on the branch of your
Minecraft version:

```shell
./gradlew -p core build
```

Then apply the plugin in the root project of your mod:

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
        + "client_runtime_interface_toolkit-gradle-plugin-${minecraft_version}:2.4.0"
  }
}

apply plugin: 'de.markusbordihn.clientruntimeinterfacetoolkit.client-test'
```

Write a test in `Common/src/clientTest/java`:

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

`gradlew allClientTests` starts your development client for every loader, runs the test and saves
the screenshot below `.client_test/<loader>-clientTest/screenshots/`. Forge needs one more run in
its build file; [Getting Started][wiki-getting-started] shows it.

## Documentation

Everything else is in the [wiki][wiki]:

- [Getting Started][wiki-getting-started] and [Examples][wiki-examples] from Easy NPC and Easy Mob
  Farm.
- [Test Runner][wiki-test-runner], [Helpers and Waits][wiki-helpers] and
  [Screenshots and Layout Checks][wiki-screenshots].
- [Configuration][wiki-configuration], [Multiplayer][wiki-multiplayer] and
  [Compatibility][wiki-compatibility].
- [Add-on][wiki-addon]: OBS recording, camera and timelines.
- [WebSocket API][wiki-websocket] for your own tools.

What changed in each version is in the [CHANGELOG](CHANGELOG.md).

## Building from source

```powershell
.\gradlew -p core -q --console=plain build
.\gradlew -p addon -q --console=plain build
```

`core/` and `addon/` are separate Gradle builds. Every core `build` publishes to the local Maven
repository, and the add-on compiles against it, so build the core first after changing it.
`core/.client_test/` and `addon/.client_test/` hold one `<loader>-<task>` folder per test task with
`summary.md`, `failures.md`, the logs, the JUnit results and the screenshots of its last run;
`index.md` lists them all.

## AI Assistance 🧠

Parts of this project are created with the help of AI tools. Architecture and technical decisions
remain my own, and all final assets are created by hand. See [AI ASSISTANCE](AI_ASSISTANCE.md) for
details.

## License ⚖️

The [MIT LICENSE](LICENSE.md) applies only to the code in this repository. Images, models and other
assets are explicitly excluded.

### Third-party software

Builds for Minecraft versions that do not ship Netty's HTTP and WebSocket codec embed an unmodified
[`netty-codec-http`](https://netty.io/) in the version of the game's own Netty core; see
[Compatibility][wiki-compatibility] for which versions do. It is licensed under the
Apache License 2.0 and contains parts under the BSD License (Webbit) and the MIT License
(Bjoern Hoehrmann's UTF-8 decoder). These builds carry the license texts and Netty's notice in
`META-INF/licenses/netty-codec-http/` inside the mod jar; their sources are in
[core/licenses/netty-codec-http/](core/licenses/netty-codec-http/).

[wiki]: https://github.com/MarkusBordihn/BOs-Client-Runtime-Interface-Toolkit/wiki

[wiki-why]: https://github.com/MarkusBordihn/BOs-Client-Runtime-Interface-Toolkit/wiki/Why-This-Toolkit

[wiki-getting-started]: https://github.com/MarkusBordihn/BOs-Client-Runtime-Interface-Toolkit/wiki/Getting-Started

[wiki-examples]: https://github.com/MarkusBordihn/BOs-Client-Runtime-Interface-Toolkit/wiki/Examples

[wiki-test-runner]: https://github.com/MarkusBordihn/BOs-Client-Runtime-Interface-Toolkit/wiki/Test-Runner

[wiki-helpers]: https://github.com/MarkusBordihn/BOs-Client-Runtime-Interface-Toolkit/wiki/Helpers-and-Waits

[wiki-screenshots]: https://github.com/MarkusBordihn/BOs-Client-Runtime-Interface-Toolkit/wiki/Screenshots-and-Layout-Checks

[wiki-configuration]: https://github.com/MarkusBordihn/BOs-Client-Runtime-Interface-Toolkit/wiki/Configuration

[wiki-multiplayer]: https://github.com/MarkusBordihn/BOs-Client-Runtime-Interface-Toolkit/wiki/Multiplayer

[wiki-compatibility]: https://github.com/MarkusBordihn/BOs-Client-Runtime-Interface-Toolkit/wiki/Compatibility

[wiki-addon]: https://github.com/MarkusBordihn/BOs-Client-Runtime-Interface-Toolkit/wiki/Addon

[wiki-websocket]: https://github.com/MarkusBordihn/BOs-Client-Runtime-Interface-Toolkit/wiki/WebSocket-API
