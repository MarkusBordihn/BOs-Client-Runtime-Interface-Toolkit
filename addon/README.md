# Client Runtime Interface Toolkit Add-on

Optional extensions for the Client Runtime Interface Toolkit. The core mod stays lean and covers
testing and simple automation on its own; this add-on is a separate mod for advanced use cases and
is only installed where they are needed. It requires the core mod and registers its commands,
capabilities and recorders through the toolkit's extension API. The core never depends on it.

## Build

```powershell
.\gradlew -p addon -q --console=plain build
```

## Planned areas

All packages live below `de.markusbordihn.clientruntimeinterfacetoolkit.addon`, never in a package
of the core (Forge does not allow the same package in two mod jars).

| Package            | Content                                                                 |
|--------------------|-------------------------------------------------------------------------|
| `capture.obs`      | OBS recording control over obs-websocket, with start and stop confirmed |
| `capture.replaymod`| ReplayMod markers                                                       |
| `camera`           | Detached camera: fixed, orbit, follow, focus target, field of view      |
| `timeline`         | Camera paths and toolkit commands on one tick clock                     |
| `data.…`           | Records and enums, paired by name with the package working on them      |
| `client`           | The only place allowed to reference `net.minecraft.client`              |
