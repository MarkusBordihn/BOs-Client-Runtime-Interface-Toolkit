# Compatibility

Client Runtime Interface Toolkit speaks one wire protocol, `api/v1`, on every loader and every
Minecraft version it ships for. A tool written against one build keeps working against another as
long as the API version in `GET /api/v1/status` and `GET /api/v1/contract` stays `1`.

## Supported runtimes

| Minecraft | Loader   | Loader version | Java | Bundled Netty | `netty-codec-http`  |
|-----------|----------|----------------|------|---------------|---------------------|
| 1.20.1    | Fabric   | 0.16.9+        | 17   | 4.1.82.Final  | embedded in the jar |
| 1.20.1    | Forge    | 47.3.11+       | 17   | 4.1.82.Final  | embedded in the jar |
| 1.20.1    | NeoForge | —              | 17   | 4.1.82.Final  | use the Forge jar   |

The Forge jar is published as NeoForge compatible, because 1.20.1 has no separate NeoForge build.

## Why `netty-codec-http` is embedded

Minecraft ships a Netty core but no HTTP or WebSocket codec. The toolkit therefore embeds
`netty-codec-http` in exactly the version of the Netty core the game bundles, as a jar-in-jar
(`META-INF/jars/` on Fabric, `META-INF/jarjar/` on Forge). No Netty core is embedded, so the game
keeps using its own.

A Minecraft version that already bundles the codec gets a build without the embedded jar. Pinning a
different minor version would load a second Netty core on Forge and break the game's own networking.

| Minecraft | Netty        | Codec bundled by the game | Toolkit embeds it |
|-----------|--------------|---------------------------|-------------------|
| 1.20.1    | 4.1.82.Final | no                        | yes               |
| 1.21.11   | 4.2.7.Final  | yes                       | no                |

## What a tool may rely on

- `GET /api/v1/status` and `GET /api/v1/contract` answer over plain HTTP on `127.0.0.1`, everything
  else runs over the WebSocket at `ws://127.0.0.1:<port>/api/v1/ws`.
- `config/client_runtime_interface_toolkit/session.json` announces the port and the session secret.
  Its `schemaVersion` is `1`; read it before anything else and refuse a version you do not know.
- `contract.get` lists every command, parameter, result field, error code, event and capability the
  running client offers. It answers the same document on every loader, so a tool can be written
  against the contract instead of against a loader.
- The same document ships inside the mod jar as `contract/api-v1.json`. A build that generates
  client code reads it from the jar and needs no running client.
- A described field carries `required` and `nullable` only where they are true; a flag that is
  absent is `false`.
- A capability the client does not offer is missing from `status.get` and from the contract alike.
  Asking for it anyway answers `CAPABILITY_UNAVAILABLE`, never a wrong result.
- `contract.get` also answers `stateSections`, which maps every `include` value of `state.get` to
  the
  result keys it writes. `screen` writes `screen`, `window` and `cursor`, so a tool reads the
  mapping
  instead of hard coding it.
- `state.get` always answers `unavailable`, an array of the requested sections that carry no capture
  yet. It is empty when every section answered, never missing.
- `input.key` with a `binding` answers `key`, the key the client has bound to it, and
  `keySharedWith`, every other binding sitting on that same key. The press reaches all of them, so a
  tool checks the array instead of assuming the binding it named acted alone.
- Responses differ between loaders only in `loader`, `toolkitVersion` and `minecraftVersion`, plus
  the fields that are volatile by nature: `sequence`, `capturedAt`, `gameTick`, `pid`, `startedAt`
  and every latency. The client tests compare both loaders against the same recorded fixture.

## What a tool may not rely on

- Port numbers. The client binds a free loopback port and writes it into the session file.
- The session secret. It is new on every client start and can be replaced at any time through
  `session.rotate`; a tool re-reads the session file when a request is refused with `UNAUTHORIZED`.
- Field order in a JSON answer, and numbers staying inside the range an earlier build produced.
- `sent` in the answer of `command.run`. It says the command left the client, never that the server
  accepted or executed it. A tool that needs the outcome watches the state or the chat afterwards.

## What `session.rotate` changes

Three things are easy to confuse:

- The rotating session that called `session.rotate` receives the new secret inside that one answer
  and keeps its connection.
- Every other open session keeps working with the secret it authenticated with, until it
  disconnects.
- A new connection needs the new secret; the old one is refused with `UNAUTHORIZED`. The session
  file
  is rewritten, so a tool re-reads it instead of caching the secret.
