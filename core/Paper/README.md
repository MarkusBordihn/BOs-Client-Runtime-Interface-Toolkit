# Client Runtime Interface Toolkit for Paper

A Paper plugin that lets listed players drive their own Minecraft client on your server through the
[Client Runtime Interface Toolkit][toolkit] mod. Use it to test your server, plugins and menus with
a real client: join, open chests and menus, click, move and read the results from an automated
test.

## Why a server plugin?

The toolkit mod refuses to act on a multiplayer server unless the server agrees, so it cannot be
turned into a bot for any server. A local offline test server is allowed on its own. Every other
server has to consent, and this plugin is how a Paper server does that: it grants only the
players you list, and only after their client asks for it.

Without the plugin the toolkit still reads what the player sees, but refuses input, camera moves,
menu clicks, commands and block or entity lookups.

## What it grants

A listed player gets:

- Input, camera and menu control of their own player.
- Block and entity lookups around their player.
- The server-side state of their player, such as position, health and inventory.

Commands that change the world, such as time, weather or game rules, stay refused. They need the
toolkit mod on a Fabric, Forge or NeoForge server.

## Setup

1. Put the plugin jar into the server's `plugins/` folder and start the server once.
2. Edit `plugins/ClientRuntimeInterfaceToolkit/config.yml`:

   ```yaml
   cooperation_enabled: true
   cooperation_allowed_players:
     - Steve
     - 069a79f4-44e9-4726-a5be-fca90e38aaf5
   cooperation_allow_offline_mode: false
   ```

3. Restart the server. A listed player is granted control right after joining.

The plugin is off by default and the list is empty. 
An entry is a player name, ignoring case, or a UUID.

`/client_runtime_interface_toolkit revoke <player>` takes a grant back until the player joins
again. It needs the permission `clientruntimeinterfacetoolkit.revoke`, which operators have.

Listed players are refused on a server in offline mode unless `cooperation_allow_offline_mode` is
`true`, because a player name proves nothing there. Set it only on a test server nobody else can
reach, or behind a proxy such as Velocity that checks the accounts itself.

## Requirements

- A Paper server of the same Minecraft version as the plugin.
- Players run the toolkit mod of the same version as the plugin, on any of its mod loaders.
- Spigot is not tested.

The plugin version always matches the toolkit mod version it was released with.

## More

See the [Multiplayer][wiki-multiplayer] wiki page for every way a server can consent and for the
cooperation protocol.

The plugin is new and so far tested on Paper test servers only. If something does not work on your
server, please open an [issue][issues] with the Paper version and the server log.

[toolkit]: https://github.com/MarkusBordihn/BOs-Client-Runtime-Interface-Toolkit
[issues]: https://github.com/MarkusBordihn/BOs-Client-Runtime-Interface-Toolkit/issues
[wiki-multiplayer]: https://github.com/MarkusBordihn/BOs-Client-Runtime-Interface-Toolkit/wiki/Multiplayer
