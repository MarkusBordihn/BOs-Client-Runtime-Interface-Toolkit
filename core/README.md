# 🧪 Client Runtime Interface Toolkit (1.20.1)

[![Client Runtime Interface Toolkit Versions](http://cf.way2muchnoise.eu/versions/Minecraft_1715018_all.svg)](https://www.curseforge.com/minecraft/mc-mods/client-runtime-interface-toolkit)

[![Download on CurseForge](http://cf.way2muchnoise.eu/title/1715018.svg)](https://www.curseforge.com/minecraft/mc-mods/client-runtime-interface-toolkit)
[![CurseForge Downloads](http://cf.way2muchnoise.eu/full_1715018_downloads.svg)](https://www.curseforge.com/minecraft/mc-mods/client-runtime-interface-toolkit)

[![Download on Modrinth](https://img.shields.io/badge/dynamic/json?labelColor=black&color=grey&label=&query=title&url=https://api.modrinth.com/v2/project/iTsy2zuT&style=flat&logo=modrinth)](https://modrinth.com/mod/client-runtime-interface-toolkit)
[![Modrinth Downloads](https://img.shields.io/badge/dynamic/json?labelColor=black&color=grey&label=&suffix=%20downloads&query=downloads&url=https://api.modrinth.com/v2/project/iTsy2zuT&style=flat&logo=modrinth)](https://modrinth.com/mod/client-runtime-interface-toolkit)

[![Report an Issue](https://img.shields.io/badge/Report_an_Issue_%2F_Bug_%2F_Crash_%2F_Feature_Request-!?labelColor=black&color=grey&style=flat&logo=github)][issues]
[![Support me on Ko-fi](https://img.shields.io/badge/Support_me_on_Ko--fi-!?labelColor=black&style=flat&logo=ko-fi)][ko-fi]

**Client Runtime Interface Toolkit** is a **client-side test kit** for Minecraft. Automated tests
drive a real Minecraft client and check what happens: open screens, click buttons, press keys,
place blocks, take screenshots and compare the client's state with what was expected.

Some things can only be tested in a real client: clicking through a menu, using an item and
checking that it is displayed correctly, a key binding, a client-server round trip, or a UI
workflow that combines several of these. Unit tests and game tests run without a client and cannot
see any of that. This toolkit closes that gap for mod developers.

⚠️ **This is not a cheat or bot mod** ⚠️

The toolkit is built for **automated client tests** of mods, modpacks, UIs and tools.
It is **not** meant for automated farming, AFK bots or gaining an advantage on other people's
servers, and its defaults are chosen to make that hard:

- 🔒 It only listens on your own computer (`127.0.0.1`) and only answers a tool that knows the
  secret of the current session.
- 🖥️ It **always shows on screen** when the client can be controlled from outside.
- 🌐 On a multiplayer server, **synthetic input is refused** unless that server runs the toolkit
  too and has granted you control.
- 🛡️ Server-side actions (teleport, give items, set time) only work in singleplayer, as the host of
  a LAN world, or on a server whose operator has explicitly allowed you.

## Features ✨

- **Read the client state** 📋: player, world, inventory, hotbar, the targeted block or entity, and
  the open screen with all its widgets, their text, position and whether they are clipped.
- **Operate GUIs** 🖱️: click, hover, type into and close screens by widget text instead of pixel
  coordinates.
- **Synthetic input** ⌨️: key presses, mouse moves, clicks and scrolls, injected as game events.
  The real mouse cursor is never moved or grabbed.
- **Screenshots** 📸: rate-limited, optionally cropped, returned as bytes or written to a file.
- **Wait and assert** ✅: wait until a condition holds and assert on the state, without sleeping
  and guessing.
- **Test runs with evidence** 🗂️: begin a run, set checkpoints, end it, and get a bundle with
  snapshots, screenshots, log excerpts and a summary to review later. A run whose session closes
  ends as `ABORTED` and still writes its evidence.
- **Events** 📡: subscribe to screen, player, inventory, hotbar, target, world and lifecycle changes.
- **Reproducible screenshots** 🎞️: pin time, weather, particles and clouds with `render.profile`.
- **Self-describing API** 📜: `contract.get` describes every command, field, error code and event,
  so tools and code generators need no hand-written list.
- **JUnit test runner** 🧩: the mod jar ships a small test runner, so a mod can test its own client
  behaviour with ordinary JUnit 5 tests.

## Safety and Security 🛡️

The toolkit reaches into a running client, so it is locked down by default. None of the following
can be switched off by the tool that connects.

### Local only 🔒

- Listens on the loopback interface only. Any other bind address falls back to `127.0.0.1` with a
  warning; remote connections cannot be enabled.
- Every connection needs the session secret. It is created fresh on every client start, written to
  `config/client_runtime_interface_toolkit/session.json` and can be rotated at any time.
  Authentication cannot be turned off.
- Requests must name the local host; requests from web pages are blocked unless the player
  approves them with a pairing code shown in the game.
- At most 8 sessions at once, requests and screenshots are rate-limited.
- The session secret is removed from every evidence file and log excerpt the toolkit writes.

### Always visible 🖥️

While a tool is connected or a test is running, an overlay tells the player about it:

- _"This client can be controlled from outside"_, with the hint how to turn that off.
- _"The toolkit is driving this client"_ or _"… only watches this client"_, depending on the
  profile.
- _"Click into the window to take control"_: in the default profile a single click hands the mouse
  straight back to the player.
- Browser pairing requests and granted browser access are always shown, whatever the overlay
  setting says.

The overlay is drawn after the screenshot is taken, so it never ends up in test screenshots.

### Disconnect at any time 🔌

The player can cut the toolkit off at any moment, with the **Pause** key (rebindable in the
controls) or the _"Disconnect toolkit"_ button in the pause menu. The key is read from the real
keyboard, so a connected tool can neither press it nor block it. Disconnecting:

- releases every key and mouse button the toolkit holds and gives the mouse back to the player,
- closes every connection and ends running test runs as `ABORTED`, with their evidence written,
- accepts no new connection until Minecraft is restarted.

The overlay names the key, so it is always clear how to get out.

### Singleplayer, test servers and multiplayer 🌐

| Where you play                       | Synthetic input                         | Server-side actions                                  |
|--------------------------------------|-----------------------------------------|------------------------------------------------------|
| Singleplayer or host of a LAN world  | ✅ allowed                               | ✅ allowed                                            |
| Server with the toolkit, you granted | ✅ allowed                               | ✅ only with `cooperation_world_setup`                |
| Any other multiplayer server         | ❌ refused                               | ❌ not available                                      |

Typing into chat, signs, books and command blocks by synthetic input is refused on every
multiplayer server, granted or not. The only way around the input rule is `allow_multiplayer_control=true` on your own client,
which is off by default and logged as a warning on every start.

A multiplayer server only cooperates when **the toolkit is installed on the server** and the
operator enables it in `config/client_runtime_interface_toolkit/cooperation.properties`:

- `cooperation_enabled`: turns cooperation on. Off by default.
- `cooperation_allowed_players`: the player names or UUIDs that may be granted control.
- `cooperation_world_setup`: a second opt-in for teleport, give and time changes. Teleports stay
  inside the world border, and operator-only or unbreakable items go only to operators and the
  host.
- `cooperation_allow_offline_mode`: a server without authentication (`online-mode=false`) is
  refused, because neither a player name nor an offline UUID proves anything there. A local test
  server or a backend behind an authenticating proxy has to opt in explicitly.

Every grant is checked by the server, bound to a random grant id, rate-limited and can be revoked.
A player who does not want any of this sets `server_cooperation=reject` on the client, and every
grant is refused whatever the server offers.

### Game commands 🚫

`command.run` sends game commands through the normal chat path, so the server's own permissions
still apply. Commands such as `op`, `ban`, `kick`, `stop`, `execute`, `function` or `whitelist` are
blocked by default. Changing that list logs a warning on startup.

## Configuration ⚙️

Every file lives in `config/client_runtime_interface_toolkit/`. The most important settings in
`toolkit.properties`:

| Setting                     | Default    | Meaning                                                               |
|-----------------------------|------------|-----------------------------------------------------------------------|
| `runtime_profile`           | `attended` | How far the toolkit reaches into input, focus and presentation        |
| `control_access`            | `full`     | `none` builds only the reading half; no input, no camera, no control  |
| `allow_multiplayer_control` | `false`    | Allows synthetic input on any multiplayer server, logged as a warning |
| `server_cooperation`        | `accept`   | `reject` refuses every grant a server offers                          |

| Profile    | Use case                                                                 |
|------------|--------------------------------------------------------------------------|
| `attended` | Someone sits in front of the client; a click takes control back          |
| `test`     | Unattended test runs; never grabs the mouse, volume at 10 %, no music    |
| `movie`    | Like `test`, for runs that are meant to be watched, at full volume       |
| `observer` | Reading only; the client behaves like vanilla                            |
| `custom`   | Every option is taken from the file                                      |

## Testing your own mod 🧩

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

The runner in a shipped jar is inert: it binds no socket and starts no thread unless a test
constructs a `GameClient`. See [COMPATIBILITY.md][compatibility] for what a tool may rely on.

## Add-on 🧰

Extended modules live in the optional **Client Runtime Interface Toolkit Add-on**, a separate mod.
The core covers testing on its own and never depends on it. The add-on registers its commands,
capabilities and recorders through the toolkit's extension API; `contract.get` names them with
`contributedBy: "extension:client_runtime_interface_toolkit_addon"`.

## Installation and Compatibility 📦

- Minecraft **1.20.1**, Java 17.
- **Fabric** and **Forge**; the Forge jar also runs on **NeoForge**.
- Required on the client. On a server only needed if that server should cooperate with test
  clients.

## License ⚖️

The [MIT LICENSE][license] applies only to the code in this repository. Images, models and other
assets are explicitly excluded.

[ko-fi]: https://ko-fi.com/Kaworru

[issues]: https://github.com/MarkusBordihn/BOs-Client-Runtime-Interface-Toolkit/issues

[compatibility]: https://github.com/MarkusBordihn/BOs-Client-Runtime-Interface-Toolkit/blob/1.20.1/docs/COMPATIBILITY.md

[license]: https://github.com/MarkusBordihn/BOs-Client-Runtime-Interface-Toolkit/blob/1.20.1/LICENSE.md
