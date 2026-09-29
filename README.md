# BOs-Client-Runtime-Interface-Toolkit

Client Runtime Interface Toolkit is a modular Minecraft client toolkit that exposes runtime
information, events and controlled interaction capabilities to external tools.

The client binds a loopback WebSocket and answers commands about its own state - player, world,
inventory, target, the open screen - pushes events, injects synthetic input and takes screenshots.
It never acts on other players and never binds anything but `127.0.0.1`.

## Connecting

The client writes `config/client_runtime_interface_toolkit/session.json` with the port, the session
secret and the directories of the run. A tool reads that file and connects:

```text
ws://127.0.0.1:<port>/api/v1/ws              WebSocket, all commands and events
GET http://127.0.0.1:<port>/api/v1/status    plain HTTP, the same JSON as status.get
GET http://127.0.0.1:<port>/api/v1/contract  plain HTTP, every command, field and error code
```

`contract.get` describes the whole API, so a code generator needs no hand-written list. The same
document ships in the jar as `contract/api-v1.json` and next to a release as `-api.json`.

## Testing your own mod with it

The mod jar carries a test runner, so a mod that wants to test its own client behaviour adds the
toolkit and writes ordinary JUnit 5 tests - no external runner, no scenario format:

```groovy
testImplementation group: 'de.markusbordihn.clientruntimeinterfacetoolkit',
    name: 'client_runtime_interface_toolkit-fabric-1.21.1', version: '1.0.0'
```

```java
class OptionsScreenTest {

  @RegisterExtension
  static final GameClientExtension CLIENT =
    GameClientExtension.of(GameClient.launch().withWindowSize(854, 480));

  @Test
  void doneButtonClosesOptions() {
    CLIENT.gui().click(Parameters.of().with("target", By.text("Options...").asTarget()));
    CLIENT.gui().click(Parameters.of().with("target", By.text("Done").asTarget()));
    CLIENT.await(Duration.ofSeconds(5), Until.screen("minecraft:pause"));
  }
}
```

`GameClient` speaks the API without JUnit, `GameClientExtension` is such a client that hangs its
lifecycle on JUnit and serves one test class, and `ModpackSmokeTest` is a class a pack author
extends. The runner in a shipped jar is inert: it binds no socket and starts no thread unless a
test constructs a `GameClient`.
See [docs/COMPATIBILITY.md](docs/COMPATIBILITY.md) for the full description.

### Starting your development client from the tests

`GameClientExtension.shared()` starts one client for the whole test run and hands it to every test
class. It reads the run task from system properties, so the test task names it once:

```groovy
// Fabric Loom
dependencies {
  modImplementation group: 'de.markusbordihn.clientruntimeinterfacetoolkit',
      name: 'client_runtime_interface_toolkit-fabric-1.21.1', version: '1.0.0'
}

// ForgeGradle
dependencies {
  implementation fg.deobf('de.markusbordihn.clientruntimeinterfacetoolkit:'
      + 'client_runtime_interface_toolkit-forge-1.21.1:1.0.0')
}

// NeoGradle
dependencies {
  implementation 'de.markusbordihn.clientruntimeinterfacetoolkit:'
      + 'client_runtime_interface_toolkit-neoforge-1.21.1:1.0.0'
}

test {
  useJUnitPlatform()
  systemProperty 'clientruntime.projectDirectory', rootProject.projectDir.absolutePath
  systemProperty 'clientruntime.runTask', 'runClient'
  systemProperty 'clientruntime.gameDirectory', file('run').absolutePath
  systemProperty 'clientruntime.loader', 'fabric' // or 'forge', 'neoforge'
}
```

```java
class MyModScreenTest {

  @RegisterExtension
  static final GameClientExtension CLIENT = GameClientExtension.shared();

  @Test
  void configScreenOpensInAFreshWorld() {
    CLIENT.api().world().create(Parameters.of("type", "void"));
    CLIENT.await(Duration.ofMinutes(2), Until.worldLoaded(true));
    CLIENT.click(By.fromPackage("com.example.mymod").and(By.text("Settings")));
  }

  @AfterEach
  void leaveTheWorld() {
    CLIENT.api().world().leave();
    CLIENT.await(Duration.ofMinutes(1), Until.worldLoaded(false));
  }
}
```

The runner starts `gradlew --console=plain <runTask>` itself. A client still running in the same
game directory is stopped first, and closing stops the whole process tree, Gradle included. Without
`clientruntime.runTask` the extension attaches to a client you started by hand, and skips the tests
when there is none. `world.create` makes a creative, peaceful flat world by default (`type`
`flat`, `void` or `normal`, plus `gameMode`, `difficulty`, `seed`, `cheats` and `gameRules`) and
never replaces an existing save. It refuses while a world is loaded, so every test leaves its world
with `world.leave`, which answers `left: false` when there was none. `By.fromPackage` matches
widgets by their class, so it only works with `click`, `hover` and `widget`, not inside a raw
`target`.

A launch with `withLoader(Loader.FORGE)` or `Loader.NEOFORGE` and `withWindowSize(...)` also
writes the size into `config/fml.toml`, because the early loading window ignores `options.txt`.

### Naming a run and keeping its screenshots

```java
@RegisterExtension
static final GameClientExtension CLIENT =
    GameClientExtension.shared(builder -> builder.withSuiteName("Easy NPC config-ui"));

@Test
void skinTabShowsThePreview() {
  CLIENT.clickAndAwaitScreen(By.text("Skin"));
  CLIENT.assertLayoutClean();
  CLIENT.saveScreenshot("skin tab");
}
```

- `withSuiteName` (or `-Dclientruntime.suiteName`) and the running test name the session: the
  banner of the client shows `Test · <suite> · <TestClass> · <test>` and follows every test
  (`session.label`, at most 128 characters). It is only a label and never grants anything.
- The runner checks the client's API contract on connect and fails with
  `IncompatibleClientException` when the client lacks a command the runner was built for.
- The extension tracks the running test of each thread, so parallel test methods keep their own
  name; `renameTest(String)` renames it for the next screenshots, `beginTest` names one by hand.
- `saveScreenshot(label)` writes `<TestClass>/<test>-<label>-NN.png` below
  `.client_test/screenshots` in the working directory of the test task, changed through
  `withScreenshotDirectory` or `-Dclientruntime.screenshotDirectory`. Suite, test, label, screen,
  versions, window size and capture time go into PNG text chunks (`clientruntime.*`, `Title`,
  `Software`, `Creation Time`), so the pixels stay comparable. The control overlay never reaches a
  capture.
  Class, test and label are cut to 40, 40 and 24 characters in the path, so it stays below the
  260 characters Windows Explorer opens. A cut name ends in a short hash of the full name, so it
  stays the same in every run and apart from other cut names; the PNG text keeps the full names.
  The first screenshot of a name in a run deletes the numbered files an earlier run left behind.
- `saveScreenshot(label, screenshot)` writes a PNG already taken with `screenshot(...)` the same
  way, without capturing it again, and refuses any other format.
- `Until.layoutClean()` and `assertLayoutClean()` report widgets outside the screen, overlapping
  visible interactive widgets (lists, containers, images and a parent with its own child excluded),
  text wider than its widget and untranslated keys. A widget without text is
  named by its class (`w:20 at 10,40 20x20 [Checkbox]`). Text drawn directly onto a screen is no
  widget and is not checked. `checks` names a subset, an empty list is refused; the report also
  says when the widget list was cut short or an `ignore` id matched no widget.
- `clickAndAwaitScreen` waits for another open screen. To close a screen with a click, use `click`
  and `await(Until.noScreen())`.
- `assertState` throws with expected and actual per condition, `checkState` answers the same
  outcomes without throwing.
- `Until.screenNot`, `Until.widgetEnabled` and `By.className` (exact class name) complete the
  selectors. `Until.widgetPresent` and `Until.widgetEnabled` take `By.id`, `By.text`,
  `By.translationKey` (each with an optional index), `By.position` and, for `widgetPresent` only,
  `By.slot`. Class, package and combined locators are resolved by the runner, use `widget(By)`
  for them.
- `render.profile` with `hud: "hidden"` also hides HUD and chat behind an open screen. Command
  feedback in the chat is a game rule: run `gamerule sendCommandFeedback false` in the setup.

## Test output

Everything a test run leaves behind goes into a `.client_test/` folder. It is ignored by git and
can be deleted at any time.

- `.client_test/screenshots/` holds the screenshots of your own tests (see above). Gradle runs
  each loader's test task in its own project folder, so Fabric, Forge and NeoForge never share it.
  Pointing them at one directory needs a folder per loader, because file names do not carry the
  loader.
- `core/.client_test/` and `addon/.client_test/` hold one `<loader>-<task>` folder per test task
  of the toolkit's own builds, with `summary.md`, `failures.md`, the logs, the JUnit results and
  the screenshots of its last run. `index.md` lists them all.

## Configuration

Every toolkit file lives in `config/client_runtime_interface_toolkit/`. `runtime_profile` decides
how far the toolkit reaches into the client: `attended` (default, a click hands the mouse straight
back), `test` and `movie` for unattended runs, `observer` for reading only. `control_access=none`
builds the controlling half of the runtime not at all.

`control.player.teleport`, `control.inventory.give`, `control.world.time` and
`state.server.player.get` need a server that runs them. The host of a singleplayer or opened world
is served right away; every other player needs a server that names it in its own
`cooperation.properties`. `server_cooperation=reject` refuses every such grant on the client side,
whatever the server offers. Every command names in `contract.get` where it runs, as `availability`
`any`, `singleplayer` or `server-granted`.

## Documentation

- [core/README.md](core/README.md) - the toolkit mod itself.
- [addon/README.md](addon/README.md) - the optional add-on, attached through the extension API.
- [docs/COMPATIBILITY.md](docs/COMPATIBILITY.md) - what is stable, what is not, and the test runner.
- `contract.get` - the authoritative description of every command, field and error code.
