# Client JVM Arguments (Prism Launcher)

Fresh imports of `Autisnautics-1.21-<version>-prism.zip` ship with recommended G1GC JVM arguments enabled in `.pakku/prism-overrides/instance.cfg`:

```ini
OverrideJavaArgs=true
JvmArgs="-XX:+IgnoreUnrecognizedVMOptions -XX:+UnlockExperimentalVMOptions -XX:+UseG1GC -XX:G1NewSizePercent=20 -XX:G1ReservePercent=20 -XX:MaxGCPauseMillis=50 -XX:G1HeapRegionSize=32M -XX:+UseCompactObjectHeaders -Xss512k"
```

(The surrounding quotes are Qt `QSettings::IniFormat` / Prism `INIFile` quoting for values containing `=`; Prism strips them on load so the JVM receives the flags cleanly.)

## Flags and Rationale

| Flag | Purpose |
|---|---|
| `-XX:+IgnoreUnrecognizedVMOptions` | Ensures Java 25-only flags (such as `-XX:+UseCompactObjectHeaders`) are safely ignored on Java 21 without preventing startup. |
| `-XX:+UnlockExperimentalVMOptions` | Required by HotSpot so `-XX:G1NewSizePercent=20` is accepted. |
| `-XX:+UseG1GC` | Selects the G1 garbage collector explicitly across Java builds and launcher defaults. |
| `-XX:G1NewSizePercent=20` | Sets a 20% minimum young-generation floor (default is 5%) to absorb short-lived client allocation rates during chunk meshing, rendering, and entity updates. |
| `-XX:G1ReservePercent=20` | Reserves 20% of the heap as headroom against evacuation ("to-space exhausted") pauses during allocation spikes. |
| `-XX:MaxGCPauseMillis=50` | Targets sub-50 ms GC pause times to reduce frame-time hitches. |
| `-XX:G1HeapRegionSize=32M` | Uses 32 MB G1 regions so large client buffers and textures do not immediately become humongous allocations. |
| `-XX:+UseCompactObjectHeaders` | Java 25 (JEP 519) compact 64-bit object headers; cuts ~420 MiB of live heap across ~120M objects. Ignored safely on Java 21. |
| `-Xss512k` | Uses 512 KiB thread stacks (vs 1 MiB default) across ~296 client threads. |

## Tested and Not Shipped

`-XX:MinHeapFreeRatio=10 -XX:MaxHeapFreeRatio=20 -XX:G1PeriodicGCInterval=30000 -XX:+G1PeriodicGCInvokesConcurrent` returned about 600 MiB of unused heap to the OS, but average FPS fell from 115 to 94 in a 70 s comparison (one run each), so these flags were removed.

## Optional Linux-Only Native Allocator Tuning

On Linux (glibc), setting `MALLOC_ARENA_MAX=2` in Prism's **Environment Variables** reduces glibc per-thread malloc arena bloat by ~400 MiB RSS+Swap (not shipped in `instance.cfg` because it is Linux-specific).

## Scope & Server Notes

- **Client-only tuning:** These flags live exclusively in `.pakku/prism-overrides/instance.cfg`, which is packaged only into the Prism client artifact (`*-prism.zip`) by `.github/workflows/build-release.yml`. `-Xms` and `-Xmx` are intentionally left to the player's launcher memory settings.
- **Dedicated server is tuned separately:** The server pack does not inherit Prism instance settings.
- **Existing Prism instances:** `autis/updater.jar` intentionally skips `instance.cfg` (`ROOT_SKIP`) during pack updates so local player settings are never overwritten. Existing players who want these flags can enable **Java arguments** in Prism (**Edit -> Settings -> Java**) and paste:

```text
-XX:+IgnoreUnrecognizedVMOptions -XX:+UnlockExperimentalVMOptions -XX:+UseG1GC -XX:G1NewSizePercent=20 -XX:G1ReservePercent=20 -XX:MaxGCPauseMillis=50 -XX:G1HeapRegionSize=32M -XX:+UseCompactObjectHeaders -Xss512k
```

## Optional Steam Deck experiment for heap slack

If the client is swapping heavily after a resource reload, try appending these two flags to the existing G1 arguments in Prism. Leave the maximum heap unchanged so the client can still expand during loading.

```text
-XX:MinHeapFreeRatio=10 -XX:MaxHeapFreeRatio=20
```

These thresholds let G1 return more unused heap after a collection. The heap can grow again. If repeated expansion causes pauses during travel or reloads, remove both flags and restart the client.

In two Steam Deck sessions on 0.1.147 with Java 21 and a 9,000 MiB maximum, we changed the ratios at runtime from 40/70 to 10/20 after F3+T at spawn. We requested a full GC with `jcmd GC.run` before each reading. Slack is committed heap minus used heap from `GC.heap_info`. All values below are MiB.

| Client experiment | Live heap before → after | Slack before → after | RSS before → after | Swap before → after |
|---|---:|---:|---:|---:|
| Deferred Cobblemon animations | 5,660 → 5,653 | 3,364 → 1,547 | 8,997 → 7,197 | 3,424 → 3,377 |
| ModernFix dynamic resources | 5,914 → 5,911 | 3,111 → 1,609 | 8,987 → 7,338 | 3,486 → 3,607 |

Each row compares the same running client before and after the ratio change. Neither mod change is required to use the flags. The measurements show immediate reclamation after forced GC. They do not establish sustained savings, startup performance or frame pacing under normal play. The pack keeps its existing defaults.
