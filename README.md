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
    name: 'client_runtime_interface_toolkit-fabric-1.20.1', version: '1.0.0'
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
