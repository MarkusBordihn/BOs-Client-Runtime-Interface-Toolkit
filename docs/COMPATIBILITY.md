# Compatibility

Client Runtime Interface Toolkit speaks one wire protocol, `api/v1`, on every loader and every
Minecraft version it ships for. A tool written against one build keeps working against another as
long as the API version in `GET /api/v1/status` and `GET /api/v1/contract` stays `1`.

## Supported runtimes

| Minecraft | Loader   | Loader version | Java | Bundled Netty | `netty-codec-http`  |
|-----------|----------|----------------|------|---------------|---------------------|
| 1.21.1    | Fabric   | 0.16.9+        | 21   | 4.1.97.Final  | embedded in the jar |
| 1.21.1    | Forge    | 52.1.8+        | 21   | 4.1.97.Final  | embedded in the jar |
| 1.21.1    | NeoForge | 21.1.92+       | 21   | 4.1.97.Final  | embedded in the jar |
| 1.21.11   | Fabric   | 0.18.4+        | 21   | 4.2.7.Final   | bundled by the game |
| 1.21.11   | Forge    | 61.1.1+        | 21   | 4.2.7.Final   | bundled by the game |
| 1.21.11   | NeoForge | 21.11.42+      | 21   | 4.2.7.Final   | bundled by the game |
| 26.1.2    | Fabric   | 0.19.3+        | 25   | 4.2.7.Final   | bundled by the game |
| 26.1.2    | Forge    | 64.1.0+        | 25   | 4.2.7.Final   | bundled by the game |
| 26.1.2    | NeoForge | 26.1.2.78+     | 25   | 4.2.7.Final   | bundled by the game |
| 26.2      | Fabric   | 0.19.5+        | 25   | 4.2.15.Final  | bundled by the game |
| 26.2      | Forge    | 65.1.3+        | 25   | 4.2.15.Final  | bundled by the game |
| 26.2      | NeoForge | 26.2.0.88+     | 25   | 4.2.15.Final  | bundled by the game |
| 26.3      | Fabric   | 0.19.5+        | 25   | 4.2.16.Final  | bundled by the game |
| 26.3      | Forge    | 66.0.9+        | 25   | 4.2.16.Final  | bundled by the game |
| 26.3      | NeoForge | 26.3.0.51+     | 25   | 4.2.16.Final  | bundled by the game |

Every loader has its own jar; the Forge jar is not a NeoForge jar.

## Why `netty-codec-http` is embedded

Minecraft ships a Netty core but no HTTP or WebSocket codec. The toolkit therefore embeds
`netty-codec-http` in exactly the version of the Netty core the game bundles, as a jar-in-jar
(`META-INF/jars/` on Fabric, `META-INF/jarjar/` on Forge and NeoForge). No Netty core is embedded,
so the game keeps using its own.

A Minecraft version that already bundles the codec gets a build without the embedded jar. Pinning a
different minor version would load a second Netty core on Forge and break the game's own networking.

| Minecraft | Netty        | Codec bundled by the game | Toolkit embeds it |
|-----------|--------------|---------------------------|-------------------|
| 1.21.1    | 4.1.97.Final | no                        | yes               |
| 1.21.11   | 4.2.7.Final  | yes                       | no                |
| 26.1.2    | 4.2.7.Final  | yes                       | no                |
| 26.2      | 4.2.15.Final | yes                       | no                |
| 26.3      | 4.2.16.Final | yes                       | no                |

## What a tool may rely on

- `GET /api/v1/status`, `GET /api/v1/contract` and `GET /api/v1/evidence/<file>` answer over plain
  HTTP on `127.0.0.1`, everything else runs over the WebSocket at `ws://127.0.0.1:<port>/api/v1/ws`.
- `config/client_runtime_interface_toolkit/session.json` announces the port and the session secret.
  Its `schemaVersion` is `1`; read it before anything else and refuse a version you do not know. Its
  `paths` section names the run, config and evidence directory, so a tool reads them instead of
  rebuilding them from the game directory.
- `shutdown.json` next to the session file is written when the client stops and says why. A missing
  file after the process ended means the client crashed, never that it quit normally. The reason
  `playerDisconnect` means the player disconnected the toolkit while the client keeps running; it
  accepts no connection until Minecraft restarts, so do not reconnect or wait for a new session.
- `contract.get` lists every command, parameter, result field, error code, event and capability the
  running client offers. It answers the same document on every loader, so a tool can be written
  against the contract instead of against a loader.
- `contract.get` answers `stability`, which is `stable` from 1.0.0 on: within `api/v1` a command,
  field or error code is added but never renamed, retyped or removed. A single capability can still
  answer `experimental` for itself, `command.run` does.
- A command or capability that another mod adds through the extension API carries
  `contributedBy: "extension:<modId>"`; the toolkit's own entries leave the field out and fall back
  to `conventions.contributedBy`, which is `core`. `source` on a capability still says whether it
  runs on the client or the server. Without an add-on, `recording.providers` lists only
  `screenshot`.
- The same document ships inside the mod jar as `contract/api-v1.json`. A build that generates
  client code reads it from the jar and needs no running client.
- `GET /api/v1/evidence/<file>` reads a file a run wrote, so a tool on another machine needs no
  shared file system. The path is relative to the evidence directory and starts with the run
  directory, the last segment of the `evidencePath` that `run.end` answers, for example
  `/api/v1/evidence/2026-09-18-run-1/run.json`. It takes the same bearer token as the other two
  endpoints, answers `PAYLOAD_TOO_LARGE` above `max_binary_frame_bytes` and never leaves the
  evidence directory.
- A described field carries `required` and `nullable` only where they are true; a flag that is
  absent is `false`.
- A capability the client does not offer is missing from `status.get` and from the contract alike.
  Asking for it anyway answers `CAPABILITY_UNAVAILABLE`, never a wrong result.
- `contract.get` also answers `stateSections`, which maps every `include` value of `state.get` to
  the result keys it writes. `screen` writes `screen`, `window` and `cursor`, so a tool reads the
  mapping instead of hard coding it.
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

## The test runner in the mod jar

The mod jar carries a test runner in `de.markusbordihn.clientruntimeinterfacetoolkit.testrunner`, so
a mod that wants to test its own client behaviour adds the toolkit and writes ordinary JUnit 5
tests.

```groovy
testImplementation group: 'de.markusbordihn.clientruntimeinterfacetoolkit',
    name: 'client_runtime_interface_toolkit-fabric-26.3', version: '1.1.0'
```

- `GameClient` launches a prepared client or attaches to a running one, speaks the API and needs no
  JUnit. Gson comes with the publication, JUnit does not; a test brings its own.
- `GameClientExtension` is a `GameClient` that hangs its lifecycle on JUnit, held per test class as
  a static `@RegisterExtension` field; it connects before the first test and closes after the last.
  `GameClientExtension.of(GameClient.launch()...)` wraps a configured client, `attachIfAvailable()`
  skips the class when no client is running. `GameClientExtension.RESOURCE_KEY` is the
  `@ResourceLock` key for exclusive access: one client cannot serve two tests that both press keys.
- `-Dclientruntime.sessionFile=<path to session.json>` points a run at an already started client;
  without it the runner looks in the game directory it was given.
- `ModpackSmokeTest` is a class a pack author extends and hands a client; its checks only read, so
  it is safe against a client someone is watching.
- `withSuiteName` and the running test label the session (`session.label`), `saveScreenshot` writes
  PNG files with the test in their text chunks, and `assertLayoutClean`, `checkState`,
  `clickAndAwaitScreen`, `Until.screenNot`, `Until.screenInstanceOf`, `Until.widgetEnabled` and
  `By.className` complete the runner. The runner refuses a client lacking one of its commands with
  `IncompatibleClientException`.
- The extension closes screens and releases input after every test, records each test as an
  evidence run and downloads the bundle of a failed one; `withWorld` and `withRenderProfile` are
  applied again whenever a session opens.
- The runner in a shipped jar is inert: it binds no socket and starts no thread unless a test
  constructs a `GameClient`.

## What `session.rotate` changes

Three things are easy to confuse:

- The rotating session that called `session.rotate` receives the new secret inside that one answer
  and keeps its connection.
- Every other open session keeps working with the secret it authenticated with, until it
  disconnects.
- A new connection needs the new secret; the old one is refused with `UNAUTHORIZED`. The session
  file is rewritten, so a tool re-reads it instead of caching the secret.
