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
    name: 'client_runtime_interface_toolkit-fabric-1.21.1', version: '2.2.0'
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
    CLIENT.await(Duration.ofSeconds(5), Until.screen("minecraft:title"));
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
      name: 'client_runtime_interface_toolkit-fabric-1.21.1', version: '2.2.0'
}

// ForgeGradle
dependencies {
  implementation fg.deobf('de.markusbordihn.clientruntimeinterfacetoolkit:'
      + 'client_runtime_interface_toolkit-forge-1.21.1:2.2.0')
}

// NeoGradle
dependencies {
  implementation 'de.markusbordihn.clientruntimeinterfacetoolkit:'
      + 'client_runtime_interface_toolkit-neoforge-1.21.1:2.2.0'
}

test {
  useJUnitPlatform()
  systemProperty 'clientruntime.projectDirectory', rootProject.projectDir.absolutePath
  systemProperty 'clientruntime.runTask', 'runClient'
  systemProperty 'clientruntime.gameDirectory', file('run').absolutePath
  systemProperty 'clientruntime.loader', 'fabric' // or 'forge', 'neoforge'
  testLogging {
    events 'passed', 'skipped', 'failed'
    exceptionFormat = 'full'
  }
}
```

```java
class MyModScreenTest {

  @RegisterExtension
  static final GameClientExtension CLIENT =
      GameClientExtension.shared(
          builder ->
              builder.withWorld(
                  WorldSetup.creative()
                      .withType(WorldType.VOID)
                      .withGameRule("doMobSpawning", false)));

  @Test
  void settingsScreenOpensWithItsKey() {
    CLIENT.pressBindingAndAwaitScreen("key.mymod.settings");
    CLIENT.assertState(Until.screenInstanceOf("com.example.mymod.client.SettingsScreen"));
    CLIENT.click(By.fromPackage("com.example.mymod").and(By.text("Reset")));
  }
}
```

The runner starts `gradlew --console=plain <runTask>` itself. A client still running in the same
game directory is stopped first, and closing stops the whole process tree, Gradle included. Without
`clientruntime.runTask` the extension attaches to a client you started by hand, and skips the tests
when there is none. `withWorld` makes sure a world is loaded after every session opens, so the
world stays for the whole run. `WorldSetup.creative()`, `survival()`, `adventure()` and
`spectator()` start a peaceful flat world, changed with `withType`, `withDifficulty`, `withSeed`
and `withGameRule`; `world.create` never replaces an existing save. `ensureWorld`, `leaveWorld` and
`recreateWorld` do the same by hand. A world that is already loaded keeps its type, difficulty and
seed, but gets the game mode and the named game rules of the setup. Both wait until the player
stands, swims or flies. Without its own value, the runner turns `sendCommandFeedback` off.
`By.fromPackage` matches widgets by their class, so it only works with `click`, `hover` and
`widget`, not inside a raw `target`.

The client test Gradle plugin prints one `PASSED`, `SKIPPED` or `FAILED` line per test with the full
stack trace of a failure, and ends the build with a `Test results` block: one row per run, the
reason and location of every failed test, and the path of its artifacts. With `-q`, only failures
are printed. These lines decide the result, a word like `Error` elsewhere in the output does not.
Failures do not stop the remaining tests; `-Pclientruntime.failFast` stops at the first one, and
`-Pclientruntime.rerun` runs a passed run again that would otherwise be reused.

The extension logs every finished test with its duration and the running counts through
`System.Logger` (`GameClientExtension.progress`): passed and skipped as info, failed as error, and a
test over `clientruntime.slowTestSeconds` (default 10) as warning. The start of a test is logged as
debug. These lines stay in the test report; `testLogging.showStandardStreams = true` also prints
them, and `clientruntime.testProgress=false` turns them off. A wait gives up after 30 seconds unless
it names its own timeout. The client test Gradle plugin ends every test method after
`testTimeoutSeconds` (default 60); a longer test raises it with `@Timeout`. A request the client
leaves unanswered drops the connection. The test that noticed fails with the reason, and the
remaining tests are skipped with `The client was lost: ...` instead of failing one by one.

### What the extension does around every test

- After every test it closes all screens down to the game or the title screen and releases held
  input. `withoutResetBetweenTests()` turns that off.
- Every test runs inside an evidence run (`run.begin`/`run.end`). A failed test downloads its
  bundle to `<TestClass>/<test>-evidence/` next to the screenshots and names the folder in the
  failure. Tests calling `run.begin` themselves need `withoutRunEvidence()`. Parallel tests share
  one client, so only the first of them gets a run.
- `withRenderProfile(Parameters)` applies `render.profile` again after every session opens,
  because the profile ends with the session.
- Chat and toasts are hidden for the whole session, so they never reach a screenshot.
  `withRenderSettings(Parameters)` replaces that default, `Parameters.of()` shows both again.
  After every test the settings it changed through `renderSettings` return to this default.
- `withAllowedCommands("tp", "give")` sets `command_allowlist` of a launched client.

### Helpers for common steps

- `runCommand(command, Until...)` waits for the given effect, or `withCommandSettleTicks` ticks (5
  by default). A refusal by the allowlist names the root to allow.
- `pressKey`, `pressBinding`, `holdKey` and `holdBinding` (both released by `close()`) and
  `pressBindingAndAwaitScreen` send synthetic keys.
- `mineBlock` aims at a block, holds the attack button until it breaks and returns the ticks that
  took. A block mined right after another one takes up to 5 ticks longer, as in vanilla.
- `holdAttack` and `holdUse` hold a button for the given ticks (at most 600), `attack` hits what the
  crosshair is on. `lookAtEntity` and `attackEntity` aim at the given entity first and fail if
  another entity blocks the view. A mouse button pressed in the world without `holdTicks` is
  released after 100 ticks.
- `Until.destroyStageAtLeast` waits for a crack stage (0 to 9), and the target's `destroyStage`
  reads
  it (empty while the block is not being mined), so an aborted mining can be measured.
  `mouseGrabbed` says nothing about mining: it stays false while the toolkit drives the client.
- `Until.not` negates a state condition, `Until.blockState` and `Until.targetBlockAt` also take a
  `BlockPosition`.
- `inventory()` and GUI slots report an item's `nbt()` as the client knows it: numeric types are
  lost, so a byte flag reads 1, and data the server does not send (Forge capabilities, stripped
  share tags) is missing. The hotbar leaves it out.
- `lookAt`, `useHeldItem`, `useOnBlock` and `openBlockScreen` aim at a block and use it;
  `teleport` moves the player and waits until it arrived. `pressBindingAndAwaitScreen` and
  `openBlockScreen` take extra conditions for the new screen, such as `Until.screenInstanceOf`.
- `clickAndAwait(By, Until...)` clicks and waits for the given effect, also on the same screen.
- `giveItem` and `equip` use `control.inventory.give` and `control.hotbar.select`, without a
  command. Neither takes NBT, use `runCommand("item replace …")` for that.
- `setGameMode`, `setGameRule`, `setGameRules` and `setDayTime` return a `TemporaryChange` that
  restores the previous value on close, without a command; `setDayTime` keeps the day count.
- `playerPosition`, `playerHealth`, `gameMode` and `isScreenInstanceOf` read the client state,
  `lookAtPoint` turns the camera towards any point.
- `retainFrame` keeps a baseline, `changedAreas` names the parts of a 3×3 grid (`ScreenArea`,
  e.g. `TOP_RIGHT`) the change since then touches, and `assertChangedIn` fails on a change
  outside the given areas or no change at all.
- `isEnabled`, `isVisible` and `awaitWidget(By, Predicate)` read a widget,
  `By.tooltip`, `By.tooltipTranslationKey` and `withIndex(n)` on any locator find it.
- `assertNever(Duration, Until...)` fails when one of the conditions holds on any tick within
  that time.
- `Until.screenInstanceOf(className)` holds for the screen class and its superclasses, named as in
  `classHierarchy` of `state.screen.get`.
- A widget that is not found lists the widgets the screen offered instead. A timed-out wait lists,
  per condition, whether it held and the actual value, plus the open screen.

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
  Class, test and label are cut to 40, 40 and 32 characters in the path, so it stays below the
  260 characters Windows Explorer opens. A cut name keeps its start and end around a short hash of
  the full name, so it stays the same in every run and apart from other cut names; the PNG text
  keeps the full names.
  The first screenshot of a name in a run deletes the numbered files an earlier run left behind.
- `saveScreenshot(label, screenshot)` writes a PNG already taken with `screenshot(...)` the same
  way, without capturing it again, and refuses any other format.
- `saveScreenshot(label, ScreenshotOptions)` picks GUI or window space, a maximum width, a crop
  region and whether the cursor is parked first; `withScreenshotOptions` makes them the default.
- `withLayoutChecksOnScreenshot(checks...)` checks the layout with every `saveScreenshot` and
  appends findings to `layout-issues.txt` in the screenshot directory, without failing the test.
- `saveItemRender(label, item, size)` writes one item rendered offscreen on a transparent
  background (`capture.item`, 16 to 256 pixels) with the same naming and PNG text. It needs a
  loaded world.
- `withResourcePack(Path)` copies a zip or folder into `resourcepacks/` of a launched client before
  it starts; select it as `file/<name>` with `resources.packs.select`. A selection lasts until the
  last session closes and never reaches `options.txt`.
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
- `Until.screenNot`, `Until.screenInstanceOf`, `Until.widgetEnabled` and `By.className` (exact
  class name) complete the selectors. `Until.widgetPresent` and `Until.widgetEnabled` take `By.id`,
  `By.text`, `By.translationKey` (each with an optional index), `By.position` and, for
  `widgetPresent` only, `By.slot`. Class, package and combined locators are resolved by the runner,
  use `widget(By)` for them.
- `render.profile` with `hud: "hidden"` also hides HUD and chat behind an open screen.
- `render.settings.set` changes only the settings it names, for example `{"hud": false}` hides the
  vanilla HUD but keeps the crosshair. `hud` leaves the action bar alone, `{"actionBar": false}`
  hides it. `{"pointer": true}` draws a pointer with a click pulse on screens, in screenshots and
  recordings alike; without it the `runtime_profile` decides (`show_pointer`, on for `movie`).
  `{"guiScale": 2}` shrinks the HUD for a scene, a larger value enlarges a screen to show it; it
  never reaches `options.txt`. `hud` leaves the scoreboard sidebar alone, `{"scoreboard": false}`
  hides it. The `test` and `movie` profiles hide the "Saving world" indicator
  (`show_autosave_indicator`); `{"autosaveIndicator": true}` shows it again for a session.
  `render.settings.reset` puts back the named `keys` or all of them, as does the end of the
  session. The vanilla `render.profile` resets every setting except `guiScale`.
- `input.mouse.move`, `gui.hover` and `gui.click` take `durationTicks` (up to 200) and `easing`
  (`linear` or `ease_in_out`) to glide the cursor instead of jumping; a click lands on arrival.
  `path: "natural"` bends the glide slightly to one side like a hand would, `straight` keeps the
  line. Without `durationTicks` the `runtime_profile` decides (`cursor_glide_ticks`, `cursor_path`;
  8 ticks along a natural bend for `movie`, a jump elsewhere). `gui.drag` presses on `from`, glides
  to `to` (a widget or `x`/`y`) and releases there. The
  answer comes once the cursor arrived, so a timeline track waits for it.
- `Until.chatMessage(text)` and `Until.chatMessageMatching(pattern)` wait for a chat line received
  after the wait started; `overlay: true` in the wire form matches the action bar instead.

#### Commands without chat feedback

Command feedback in the chat is a game rule, already off in a world the runner creates. Elsewhere
send `control.world.gameRules` with `{"gameRules": {"sendCommandFeedback": false}}`; its answer
lists the old values under `previousGameRules`, send them back the same way afterwards. In a test,
`setGameRule("sendCommandFeedback", false)` does both, its `TemporaryChange` restores on close.

The game rule only silences success messages; a failure such as "No entity was found" still
reaches the chat. For a clean scene:

- `runCommandSilently(command, Until...)` (`control.command.run`) runs an allowed command on the
  server and answers with `result` and `feedback` instead of writing to the chat. A `kill` that
  finds nothing answers `result` 0.
- `resetScene()` (`control.world.reset`) clears a scene in one request: entities except players
  and dropped items within `radius` (64, at most 128), the inventory, effects and fire, and puts
  health and food back. `resetScene(SceneReset)` picks the parts, entity types, `keepTags` and
  `experience`. The helper returns once the client shows the result.
- `clearEntities(type, radius)` (`control.entity.clear`) removes one entity type nearby.
- A hidden chat still collects lines and shows the last 10 seconds again once it is shown.
  `clearChat()` (`chat.clear`) empties the history, `withChat(show, clearHistory)` shows or hides
  the chat for one scene and restores it on close.

#### Waiting until an entity is gone

`Until.entityAbsent(query)`, on the wire `entityPresent` with `present: false`, holds once no
entity matches the query any more, for example a mob killed by the code under test:

```java
CLIENT.await(Until.entityAbsent(Parameters.of("uuid", mob.toString())));
```

#### Waiting instead of polling

- `Until.movedBeyond(distance)` holds once the player is more than `distance` blocks away from the
  position at the request; it needs a player and only works in `await`.
- `Until.rotationWithin(yaw, pitch)` and `rotationWithin(yaw, pitch, tolerance)` hold while the
  look direction is within the tolerance (1 degree by default), also across the yaw seam.
- `Until.targetKind("block" | "entity" | "miss")` names what the crosshair hits.
- `Until.chunksRendered()` holds once the world renderer has no chunk left to build and shows the
  section of the player fully.
- The `lifecycle.resources.reloaded` event fires when the resource loading overlay closes.
- `awaitExtensionEvent(name, trigger)` subscribes to `extension.event`, runs the trigger and returns
  the first event your mod publishes under `name`, so a mod can report its own readiness. It ends
  any `extension.event` subscription of the test.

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
back), `test` and `movie` for unattended runs, `benchmark` for unattended runs at render distance
12, `observer` for reading only. `control_access=none` builds the controlling half of the runtime
not at all.

`control.player.teleport`, `control.player.gameMode`, `control.inventory.give`,
`control.world.time`, `control.world.gameRules`, `control.world.difficulty`, `control.world.data`,
`control.world.weather`, `control.world.reset`, `control.entity.clear`,
`control.scoreboard.objective`, `control.scoreboard.display`, `control.scoreboard.score`,
`control.scoreboard.team` and `state.server.player.get` need a server that runs them, but no
`command_allowlist` entry. `control.world.data` runs `/data` without the 256-character chat limit.
It, `control.world.reset` and `control.entity.clear` need operator rights or the singleplayer host.
`control.command.run` needs the server and a `command_allowlist` entry like `command.run`. The host
of a singleplayer or opened world is served right away; every
other player needs a server that names it in its own `cooperation.properties`.
`server_cooperation=reject` refuses every such grant on the client side, whatever the server
offers. Every command names in `contract.get` where it runs, as `availability` `any`,
`singleplayer` or `server-granted`.

### Request limits

A request over budget is answered with `RATE_LIMITED`; wait a moment and send it again.

- An authenticated session may send 20 requests per second with bursts of up to 40
  (`rate_limit_per_second`, `rate_limit_burst`). A session not yet authenticated gets 5 per second.
- All sessions together take 2 screenshots per second (`screenshot_rate_limit_per_second`, at most
  10); a screenshot request waits a moment for its turn before it is refused.
- Commands a session runs indirectly, such as the entries of an add-on timeline, count against the
  budget of that session.
- A server grants each player 10 cooperation requests per second, whatever the client allows;
  the commands marked `server-granted` count against it.

## Documentation

- [core/README.md](core/README.md) - the toolkit mod itself.
- [addon/README.md](addon/README.md) - the optional add-on, attached through the extension API.
- [docs/COMPATIBILITY.md](docs/COMPATIBILITY.md) - what is stable, what is not, and the test runner.
- [docs/RECORDING.md](docs/RECORDING.md) - recording presets, OBS profiles and tuning tips.
- `contract.get` - the authoritative description of every command, field and error code.

## License ⚖️

The [MIT LICENSE](LICENSE.md) applies only to the code in this repository. Images, models and other
assets are explicitly excluded.

### Third-party software

Builds for Minecraft versions that do not ship Netty's HTTP and WebSocket codec embed an unmodified
[`netty-codec-http`](https://netty.io/) in the version of the game's own Netty core; see
[docs/COMPATIBILITY.md](docs/COMPATIBILITY.md) for which versions do. It is licensed under the
Apache License 2.0 and contains parts under the BSD License (Webbit) and the MIT License (Bjoern
Hoehrmann's UTF-8 decoder). These builds carry the license texts and Netty's notice in
`META-INF/licenses/netty-codec-http/` inside the mod jar; their sources are in
[core/licenses/netty-codec-http/](core/licenses/netty-codec-http/).
