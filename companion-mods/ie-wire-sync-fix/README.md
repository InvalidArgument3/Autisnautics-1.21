# IE Wire Sync Fix (#247)

Immersive Engineering wires that were saved to disk are invisible on the client
after a world or server restart. Wires placed in the current session render fine.
The server has the connections; the client `GlobalWireNetwork` has none.

## Cause

IE syncs saved wires to a player from `ChunkWatchEvent.Watch`
(`WireSyncManager.onChunkWatch`). NeoForge fires `Watch` from
`PlayerChunkSender.markChunkPendingToSend`. Immersive Portals (`ip_aeronautics`)
overwrites that method with a no-op and sends chunks itself
(`PlayerChunkLoading.sendChunkPacket`), firing only `ChunkWatchEvent.Sent`. So
`Watch` never fires, IE never sends the wires, and removing IP (bisect in the
test round) fixes it. Wires placed in-session reach clients through IE's
connection-added path, which does not depend on `Watch`.

## Mixins

1. `PlayerChunkLoadingMixin` - after IP sends a chunk, calls IE's own
   `WireSyncManager.onChunkWatch` with a `ChunkWatchEvent.Watch`. IE's wire
   packet has no dimension and is applied to the client player's current level,
   so only chunks in the player's own dimension are synced (chunks seen through
   a portal in another dimension are skipped).
2. `ImmPtlChunkTrackingMixin` - IP's `forceRemovePlayer` (disconnect, respawn)
   forgets a player's chunks without firing `UnWatch`. IE's static per-UUID
   "already sent" set would keep stale entries and skip wires for the same UUID
   (relog in one JVM, respawn). Clears that set for the player.
3. `ServerTeleportationManagerMixin` - chunks already seen through a portal are
   not sent again when the player walks into that dimension, so mixin 1 never
   runs for them. After IP's `changePlayerDimension`, replays IE's handler for
   every chunk of the new dimension that the player already has loaded.
4. `WireSyncManagerAccessor`, `ImmPtlChunkTrackingAccessor` - static accessors
   for IE's private set and IP's private chunk records.

Mixins 1 and 3 send through `WireReplay`, which first removes the chunk position
from IE's "already sent" set. IE only sends a chunk's wires when its position is
new to that set, and the set ignores dimension; IP keeps other dimensions' chunks
watched, so a nether chunk sharing coordinates with a watched overworld chunk
would be skipped. A connection the client already holds is rejected and logged by
IE as "Tried to add a duplicate connection" (harmless).

## Known limits

- Wires in a dimension the player is only looking into through a portal are not
  drawn until the player is there (IE's wire packet has no dimension).
- IE's "already sent" set is not keyed by dimension. Unloading a chunk in one
  dimension also forgets the same coordinates in the other, which can skip a
  wire that crosses into that chunk until it is sent again.

## Build

ModDev (NeoForge 21.1.265), Java 21. Compiles against the repo's IP jar (git
lfs) and the pinned IE 12.4.2-194 jar (fetched into `build/deps`, sha1 checked).

```
./gradlew build installToPack
```

Writes `.pakku/overrides/mods/iewiresyncfix-1.0.0.jar` (both sides; the fix runs
on the server). Pinned by `neoforge.mods.toml` to IP 2.8.17 and IE 12.4.2-194.
