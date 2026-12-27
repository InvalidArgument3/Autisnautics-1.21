# SableXaeroMaps Log Guard

Client-only `lowcodefml` Mixin mod that downgrades the SableXaeroMaps log line:

```
world contraption {} left tracking while anchored; holding its map image
```

in `com.sablexaeromaps.WorldContraptionMaps.sweepUntracked` from `INFO` to `DEBUG`.

## Build

```bash
bash companion-mods/sablexaeromaps-log-guard/build.sh
```

Outputs `.pakku/client-overrides/mods/sablexaeromapslogguard-1.0.0.jar`.
