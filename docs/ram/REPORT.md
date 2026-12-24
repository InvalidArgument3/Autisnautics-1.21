# THE RAMMENING: Autisnautics 1.21 Client RAM Investigation (0.1.157)

## Executive Answer

- **Shipped setup (Java 25, `ft_combo_no_freeratios_60s`, one run, `-Xmx8096M`):** live heap **6,184.6 MiB** in world (baseline median 7,138.5), headroom **1,911.4 MiB**, F3+T **passes in 74.8 s** (baseline times out), **115.4 FPS** average over 70 s (baseline 116.0). Committed heap stays at 8,096 MiB and whole-process RSS+Swap was **12,283.8 MiB** in world (peak 13,021.3), so whole-process memory is **not** reduced compared with baseline (12,221.7).
- **Results measured with four extra flags:** every other "combined" or "shipped exact" result, including Java 21, was measured with `-XX:MinHeapFreeRatio=10 -XX:MaxHeapFreeRatio=20 -XX:G1PeriodicGCInterval=30000 -XX:+G1PeriodicGCInvokesConcurrent`. Those flags were later removed because they cost about 19% average FPS. Java 21 was not re-measured without them. The existing-player run used the old `JvmArgs`, so it is unaffected.
- **Does 0.1.157 run comfortably at `-Xmx8096M` today (baseline)?** **NO.** In singleplayer, baseline live heap after GC is **7,138.5 MiB** (3-run median; range 7,131.0–7,210.9 MiB), leaving only **957.5 MiB** of headroom. Immersive Portals warns `Memory: 96% 7805/8096MB`, and **F3+T fails** (421 Full GCs, 261.3 s total GC pause time, >300 s timeout). Baseline needs **`-Xmx10240M`** to survive F3+T (`75.7 s`, post-F3+T live `7,511.3 MiB`, peak RSS+Swap `15,043.3 MiB`).
- **Does it run comfortably at `-Xmx8096M` with the combination?** **YES — on both Java 25 and Java 21, and for existing players on old `JvmArgs`.**
  - **Java 25 with the four removed flags (3 alternating pairs, `-Xmx8096M`):** Live heap drops to **6,068.5 MiB** (range 6,058.6–6,152.3; **-1,070.0 MiB**), giving **2,027.5 MiB** of headroom. Committed heap drops to **7,360.0 MiB** (-736.0 MiB), whole-process RSS+Swap is **11,185.5 MiB** (-1,036.2 MiB with optional Linux `MALLOC_ARENA_MAX=2`; **11,681.9 MiB** without it), **F3+T passes 4/4 times in 77.2–81.0 s** (post-F3+T FPS ramps smoothly to **59 FPS** over 35 s), p95 GC pause drops from **1,220.4 ms to 44.5 ms**, EMI recipe counts match (**161,482**), and **0 new ERROR/FATAL log lines** appear.
  - **Java 25 existing players (old `JvmArgs`, new configs + `client-perf 1.0.11`, `fu_existing_player_j25_8096`, `-Xmx8096M`):** Live heap **6,209.6 MiB** (-928.9 MiB vs baseline median `7,138.5 MiB`; **1,886.4 MiB** headroom), **F3+T PASS in 79.1 s** (post-F3+T live **6,953.5 MiB**, p95 GC pause **72.1 ms**), EMI **161,483** recipes, RSS+Swap **12,144.7 MiB**.
  - **Java 21 with the four removed flags (`fu_base_j21_8096` vs `combo_j21_8096`, `-Xmx8096M`):** Apples-to-apples Java 21 live heap drops from **7,150.0 MiB -> 6,669.1 MiB (-480.9 MiB)**, headroom **1,426.9 MiB**, RSS+Swap **12,408.8 -> 12,208.4 MiB**, **F3+T PASS in 93.3 s** (post-F3+T live **6,769.6 MiB**, FPS **95** in-world / **107** at t+35 s post-F3+T, p95 GC **44.7 ms**), EMI **161,481**.
  - **Note on `instance.cfg`:** `.pakku/prism-overrides/instance.cfg` still sets `MaxMemAlloc=12288` (left unchanged on purpose); `-Xms`/`-Xmx` are not set in `JvmArgs`.
- **Whole-process memory is still ~11.2–12.3 GiB** in singleplayer (`~7.4–8.1 GiB` committed heap + `~1.85–1.96 GiB` NMT non-heap + `~1.95–2.32 GiB` non-JVM native). Getting the **whole process under 8 GiB** in singleplayer on 488 mods is not achievable with JVM/config tweaks alone; it would additionally require playing on a dedicated server (~600–700 MiB saved), fixing NeoForge/SecureJarHandler orphaned `UnionFileSystem` duplication (~450–600 MiB), disabling Voxy (~446 MiB), disabling Continuity emissive models (~224 MiB), and lowering `-Xmx` to `5120–6144M` alongside trimming heavy mods to reduce loaded class count (260k classes = ~1.1 GiB Metaspace+Class+Symbol).

---

## Test Environment & Protocol

- **Machine:** Linux workstation (31 GiB RAM, 16 threads, RTX 3060 Mobile, KDE Wayland + Xwayland `:0`).
- **Launcher & Java:** Isolated scratch install of release `0.1.157` (488 mods) launched via `portablemc 5.0.6` on Zulu OpenJDK `25.0.3+9-LTS` and OpenJDK `21.0.13.1`.
- **World & Settings:** Identical clean singleplayer world snapshot restored before every run (Voxy cache cleared); `renderDistance:8`, `simulationDistance:8`, `1280x720`, `maxFps:150`, `enableVsync:false`, audio muted, `pauseOnLostFocus:false`.
- **Prior work already in 0.1.157:** PR #308 (Cobblemon `DeferredAnimations`), PR #314 (ModernFix `clear_mixin_classinfo` + `ModFileScanDataCleanup` + EMI concurrency guard), PR #114 (C2ME `nativeAcceleration=false`).
- **Fairness note:** All runs after the initial title-screen run executed with warm Linux page cache and no competing Minecraft processes. Final baseline-vs-combination verification used **3 alternating pairs** (`base -> combo -> base -> combo -> base -> combo`) back-to-back.

---

## Part 1: Where Client Memory Goes (Baseline 0.1.157, `-Xmx8096M`, Java 25)

### Baseline Stages
| Stage / Run | Pre-GC Heap (MiB) | Live Post-GC (MiB) | Committed (MiB) | Slack (MiB) | NMT Non-Heap (MiB) | RSS (MiB) | Swap (MiB) | RSS + Swap (MiB) | Peak RSS+Swap (MiB) | FPS / Status |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---|
| Title screen (`base_title_8096`) | 5,506.0 | 4,512.8 | 7,264.0 | 2,751.2 | 1,443.6 | 9,030.8 | 1,328.0 | 10,358.8 | missing | Title ready |
| In-world after EMI (`base_full_8096`) | 7,330.9 | 7,177.5 | 8,096.0 | 918.5 | 1,852.9 | 9,556.2 | 2,711.2 | 12,267.4 | 12,964.1 | 86 FPS, EMI 161,481 |
| After travel (`base_full_8096`) | 7,453.2 | 7,170.1 | 8,096.0 | 925.9 | 1,829.8 | 10,030.2 | 2,191.2 | 12,221.4 | 12,964.1 | OK |
| After F3+T (`base_full_8096`) | **TIMEOUT** | — | — | — | — | — | — | — | 12,964.1 | **FAIL (>300s, 421 Full GCs, 261.3s paused)** |
| In-world (`base_full_10240`) | 7,212.0 | 7,307.3 | 10,240.0 | 2,932.7 | 1,929.4 | 11,695.1 | 2,747.2 | 14,442.3 | 15,043.3 | 112 FPS, F3+T **PASS** (75.7s, live 7,511.3) |

### Whole-Process Memory Attribution at In-World Settled (`12,267.4 MiB` RSS + Swap)

#### A. Java Heap (`8,096.0 MiB` committed = `7,177.5 MiB` G1 live + `918.5 MiB` slack)
Analyzed with Eclipse MAT 1.16.1 headless dominator tree + `HprofReader.java` (120,259,353 live objects, 257,131 classes, `6,338.2 MiB` reachable object graph + `839.3 MiB` G1 region alignment/filler/TLAB overhead = `7,177.5 MiB` G1 live):

| Owner / System | Retained (MiB) | % of Reachable Heap | Root Cause / Key Objects |
|---|---:|---:|---|
| **Mod JARs & Nested JarJar (`jdk.nio.zipfs`)** | **897.3** | 14.16% | `ByteArrayChannel` 448.9 MiB (540 objs — duplicate nested jars pinned in `UnionFileSystemProvider.fileSystems`, e.g. 2x 55.5 MB, 2x 32.4 MB), `ZipFileSystem` 448.4 MiB (1,444 objs for 488 mods) |
| **Block & Item Models + Continuity** | **883.5** | 13.94% | `ModelBakery` 390.2 MiB (retained by `ModelManager.modelBakery` & `NeoForgeBalmModels.modelBakery`), `SimpleBakedModel` 231.7 MiB (100,738 objs), Continuity `EmissiveBakedModel` 223.7 MiB (1,380,781 objs) |
| **Voxy (`me.cortex.voxy`)** | **561.4** | 8.86% | `ModelFactory` 263.9 MiB (incl. **256.0 MiB single `int[]`** `SoftwareRasterizer.samplerTexture`), `WorldEngine` 257.9 MiB (`WorldSection.data` 256.3 MB) |
| **Cobblemon (`com.cobblemon.mod`)** | **400.5** | 6.32% | Integrated server Truffle/Showdown JS 147.9 MiB, `SpawnPool` 106.8 MiB, `BedrockAnimationRepository` 51.3 MiB (uncompressed deferred JSON strings), `VaryingModelRepository` 49.6 MiB |
| **EMI (`dev.emi.emi`)** | **253.8** | 4.00% | `EmiRecipes` 198.2 MiB, `EmiSearch` 44.1 MiB, `EmiTags` 11.3 MiB |
| **Integrated Server Chunks & Lighting** | **231.6** | 3.65% | C2ME `TheChunkSystem` 122.4 MiB, `ThreadedLevelLightEngine` 91.4 MiB, `net.minecraft.server` 17.8 MiB |
| **JEI (`mezz.jei`)** | **229.8** | 3.63% | `RecipeManagerInternal` 209.2 MiB (required by EMI for 69,628 JEI-plugin recipes) |
| **Crafting Recipes & Items (`net.minecraft.world.item`)** | **227.5** | 3.59% | `ShapedRecipe` 66.7 MiB + other crafting recipes (157.5 MiB) + items/tabs |
| **BlockStates (`net.minecraft.world.level.block.state`)** | **224.9** | 3.55% | 1,491,169 `BlockState` instances |
| **Entity Models (`net.minecraft.client.model.geom`)** | **220.4** | 3.48% | `ModelPart$Cube` 178.6 MiB (101,346 objs), `CubeDefinition` 31.6 MiB |
| **NeoForge ScanData + Mixin + ModLauncher Audit** | **212.1** | 3.35% | `ModFileScanData` 98.2 MiB (597 objs), `org.spongepowered.asm` 83.6 MiB (incl. `Locals` 15.3 MiB), `TransformerAuditTrail` 30.3 MiB |
| **Client Renderer, Fonts & Vanilla Search Trees** | **180.1** | 2.84% | `FontManager` 42.4 MiB (`FontSet.glyphsByWidth` 28.2 MiB), vanilla `SuffixArray` search trees 39.6+ MiB, `BlockModelShaper` 32.0 MiB |
| **GeckoLib + FancyMenu + Chisel CTM** | **102.3** | 1.61% | `GeckoLibCache` 42.8 MiB, FancyMenu `ClientResourceIndex` 33.3 MiB, Chisel `TextureMetadataHandler` 26.3 MiB |
| **Xaero WorldMap (`xaero.map`)** | **83.0** | 1.31% | `MapDimension` 34.8 MiB, `MapBlock` (618k objs) |
| **KubeJS / Rhino (`dev.latvian.mods`)** | **76.4** | 1.21% | `RegistryAccessContainer` 34.7 MiB + scripts |
| **Other Mods, `java.lang.Class` static roots & Long Tail** | **1,553.8** | 24.51% | 400+ smaller mods, `HashMap`s, `String`s, registries |
| **G1 Region Alignment / Filler / TLAB Overhead** | **839.3** | — | Difference between MAT reachable object sum (`6,338.2`) and G1 post-GC used (`7,177.5`) |
| **Heap Slack (Committed - Live)** | **918.5** | — | Unused committed G1 regions |
| **Total Committed Java Heap** | **8,096.0** | — | |

#### B. JVM Off-Heap (`1,852.9 MiB` NMT Non-Heap Committed)
| NMT Category | Committed (MiB) | Detail |
|---|---:|---|
| Metaspace | 841.3 | 259,746 loaded classes (0.87% waste) |
| Class (Compressed Class Space) | 243.1 | 224.7 MB used |
| GC (G1 card tables, remsets, bitmaps) | 228.2 | Scales with `-Xmx` |
| Code Cache (JIT) | 186.3 | 137 MB mmap + 54 MB malloc |
| Symbol Table | 154.8 | 2,492,499 symbols |
| Native Memory Tracking overhead | 60.9 | Measurement-only (`-XX:NativeMemoryTracking=summary`) |
| Other (Direct buffers / JNI) | 57.1 | |
| Arena Chunk / Sync / Threads / Module / CDS | 81.2 | 296 threads (13.3 MiB committed stacks), 12.9 MiB CDS, 28.7 MiB arenas |
| **Total NMT Non-Heap** | **1,852.9** | (`1,792.0 MiB` without NMT overhead) |

#### C. Non-JVM Native Memory (`2,318.5 MiB` = `smaps 12,267.4` - `NMT 9,948.9`)
| Category (`smaps` + allocator tests) | RSS + Swap (MiB) | Attribution |
|---|---:|---|
| glibc per-thread malloc arena bloat (measured) | ~400–453 | Proven by `MALLOC_ARENA_MAX=2` (-398.2 MiB) and `libjemalloc.so.2` (-452.7 MiB) |
| NVIDIA GPU Driver / GL (`/dev/nvidiactl` + `libnvidia-*`) | 211.9 | 201.1 MiB `/dev/nvidiactl` + 10.8 MiB `.so` |
| glibc main `[heap]` | 84.7 | |
| Native `.so` & mapped libs (`rocksdb`, `libjvm`, `classes.jsa`, `sqlite`, `zstd`, `rapier`, `openal`) | 56.6 | |
| **Unexplained Native `[anon]` Remainder** | **~1,512–1,565** | Anonymous native mmaps outside NMT: LWJGL `MemoryUtil` off-heap buffers (Sodium/Voxy/Iris staging & mesh buffers), NVIDIA OpenGL driver anonymous allocations, Voxy RocksDB native block cache |
| **Total Non-JVM Native** | **2,318.5** | |

---

## Part 2: Baseline vs Combination With the Four Removed Flags (`-Xmx8096M`, Java 25 & Java 21)

### Java 25: 3x Alternating Pairs (`MALLOC_ARENA_MAX=2` optional Linux env) + Run Without the Env Var (`vis_combo_j25_8096`)
| Metric | Java 25 Baseline 3x Median (Range) | Java 25 Combo 3x Median (Range) | Java 25 Combo, no env var (`vis_combo_j25`) | Java 21 Combo (`combo_j21`) |
|---|---:|---:|---:|---:|
| **In-World Live Heap (MiB)** | **7,138.5** (7,131.0–7,210.9) | **6,068.5** (6,058.6–6,152.3) | **5,842.7** | **6,669.1** |
| **Committed Heap (MiB)** | **8,096.0** (8,096.0–8,096.0) | **7,360.0** (7,360.0–7,360.0) | **7,424.0** | **7,904.0** |
| **Headroom to 8096M (MiB)** | **957.5** (885.1–965.0) | **2,027.5** (1,943.7–2,037.4) | **2,253.3** | **1,426.9** |
| **NMT Non-Heap (MiB)** | **1,850.2** (1,839.6–1,877.2) | **1,851.2** (1,838.1–1,868.9) | **1,852.5** | **1,960.4** |
| **In-World RSS + Swap (MiB)** | **12,221.7** (12,218.5–12,272.6) | **11,185.5** (11,163.9–11,276.4) | **11,681.9** | **12,208.4** |
| **Post-F3+T Live Heap (MiB)** | **FAIL (timeout)** | **6,291.4** (5,473.0–6,351.3) | **6,353.6** | **6,769.6** |
| **Peak RSS + Swap (MiB)** | 12,964.1 *(base_full)* | **12,468.8** (12,425.1–12,544.3) | **12,939.7** | **12,959.4** |
| **In-World FPS** | **103** (99–111) | **60** (60–85; 100 w/ jemalloc) | **60** | **95** |
| **Post-F3+T FPS (t+35 s)** | **FAIL** | — | **59** (1→18→28→42→51→56→59) | **107** (1→17→1→66→89→93→107) |
| **EMI Recipes** | **161,482** (161,418–161,482) | **161,482** (161,482–161,483) | **161,479** | **161,481** |
| **Launch -> Title** | **133.4s** (129.9–137.0s) | **134.5s** (133.6–138.3s) | **131.1s** | **145.1s** |
| **Join -> First Playable Tick** | **44.1s** (42.4–44.3s) | **47.2s** (46.2–48.8s) | **47.2s** | **48.5s** |
| **Join -> EMI Baked** | **68.1s** (65.4–70.1s) | **71.4s** (69.1–72.5s) | **69.6s** | **72.2s** |
| **F3+T Duration** | **TIMEOUT (>300s)** | **77.2s** (76.5–77.7s) | **81.0s** | **93.3s** |
| **GC Pauses (p95 / Full / Sum)** | 1,220.4 ms / 421 / 261.3 s | 44.5 ms / 22 / 31.6 s | — | 44.7 ms / 32 / 43.0 s |
| **New ERROR/FATAL Lines** | 0 (baseline 636 / 445 unique) | **0** (632 / 427 unique) | **0** | **0** |

### Follow-Up Checks (FPS / Frame-Time, Search Trees, Hotbar, Existing Players, Java 21 Baseline)

1. **60 FPS cap & 70 s FPS comparison (`dynamic_fps` disabled, `windowActive: true`, `vsync: false`, `maxFps: 150`, 40 polls over 70 s):**
   - The earlier exact-`60` FPS readings (`combo_run1`, `pair1`, `pair2`, `vis_combo`, `jvm_g1reclaim`, and unmodified Java 21 baseline `fu_base_j21_8096`) were caused by **DynamicFPS** throttling unfocused hovered windows.
   - With `dynamic_fps` disabled, testing showed the G1 free-ratio flags (`-XX:MinHeapFreeRatio=10 -XX:MaxHeapFreeRatio=20 -XX:G1PeriodicGCInterval=30000 -XX:+G1PeriodicGCInvokesConcurrent`) trade ~19% average FPS (116.0 -> 93.6 FPS, min 86 -> 49, Mixed/Remark GC 26–51 ms) for ~544–736 MiB lower committed heap / RSS+Swap; removing those 4 flags restored **115.4 FPS avg** (min 89, max 132, Young/Remark GC 7.1–9.3 ms, Live 6,184.6 MiB, F3+T 74.8 s). These four flags were removed from the shipped `instance.cfg` for that reason.
     - `ft_base_j25_60s` (baseline): **116.0 FPS avg** (min 86, max 133), Young/Remark GC 8–24 ms, Live 7,222.8 MiB.
     - `ft_combo_j25_60s` (combo with G1 free ratios): **93.6 FPS avg** (min 49, max 129), Mixed/Remark GC 26–51 ms, Live 6,154.6 MiB.
     - `ft_combo_no_freeratios_60s` (**shipped combo**, without G1 free ratios): **115.4 FPS avg** (min **89**, max 132), Young/Remark GC **7.1–9.3 ms**, Live **6,184.6 MiB** (-1,038.2 MiB), Join->EMI **64.8 s**, F3+T **74.8 s (PASS)**.
   - *(Measurement limit: Minecraft's `DebugScreenOverlay.frameTimeLogger` was not accessible via Rhino reflection in KubeJS, so per-frame 1% low ns could not be read from `LocalSampleLogger`; 40-poll 70 s FPS avg/min/max from `mc.getFps()` + exact `gc.log` pause distributions were recorded instead.)*
2. **AllTheLeaks `disableSearchTree=true` dropped:** Bytecode inspection of `ClientPacketListenerMixin2` showed `disableSearchTree=true` turns `SessionSearchTrees.updateRecipes` into a no-op (breaking vanilla Recipe Book search) while saving only ~13 MiB (`7,156.0 -> 7,143.2 MiB`). Dropped `disableSearchTree` back to `false` in `.pakku/client-overrides/config/alltheleaks.json` (keeping `resourceLocationDedupe: true`).
3. **Post-F3+T hotbar verified:** Earlier `vis_after_f3t.png` and `vis_j21_f3t.png` hid the hotbar only because the benchmark travel loop switched to `gamemode spectator` and did not switch back. Switching back to `gamemode creative` before F3+T confirmed the hotbar renders identically after F3+T in both baseline (`fu_base_10240_f3t_hotbar.png`) and combined (`fu_combo_f3t_hotbar.png`).
4. **Existing players (`fu_existing_player_j25_8096`, old `JvmArgs` + new configs + `client-perf 1.0.11`, `-Xmx8096M`):** Live heap **6,209.6 MiB** (-928.9 MiB vs baseline median), **F3+T PASS in 79.1 s** (post-F3+T live 6,953.5 MiB, p95 GC 72.1 ms), EMI 161,483, RSS+Swap 12,144.7 MiB.
5. **Java 21 baseline (`fu_base_j21_8096`, `-Xmx8096M`):** Live heap **7,150.0 MiB**, Committed 8,096.0 MiB, NMT Non-Heap 1,954.3 MiB, RSS+Swap 12,408.8 MiB -> apples-to-apples Java 21 combined saving is **-480.9 MiB live heap** (`7,150.0 -> 6,669.1 MiB`).

### Visual Verification (`dynamic_resources=true` + Post-F3+T Screenshots)
- **Side-by-side before/after showcase screenshots** inspected directly showed matching models and textures with zero missing or pink-black textures on:
  - Connected glass (`3x2` wall) and Continuity/GEO glowing `deepslate_diamond_ore`.
  - Create (`brass_casing`, `cogwheel`, `basin`, `mechanical_press`, `blaze_burner`). *(Moving Create contraptions were not tested.)*
  - Immersive Engineering (`heavy_engineering`, `coil_copper`, `treated_wood_horizontal`).
  - Balm-based mod (`waystones:waystone`).
  - Cobblemon (`Pikachu` entity, HUD icon, and animation).
  - EMI item icons (Creative inventory + 490-page EMI sidebar).
- **Post-F3+T screenshots** on both Java 25 and Java 21 confirmed full world, entity, minimap, and hotbar rendering.
- **EMI recipe variation note:** Unmodified baseline `vis_base_j25_8096` baked `161,418` recipes (-63 vs `161,481`) with identical 574 EMI log lines, matching the `161,450` / `161,473` variation seen in single-variable runs and PR #314's documented EMI/JEMI async plugin nondeterminism.

### Delays Moved Into Play
- **ModernFix `dynamic_resources=true`**: bakes block/item models lazily on first view (micro-cost on first encounter of an unseen block; 3-quadrant travel loop completed cleanly).
- **`DeferredAnimations` gzip**: <1 ms `GZIPInputStream` decompress once per Cobblemon animation group on first encounter.
- **Voxy `SoftwareRasterizer.samplerTexture` lazy release**: ~15–25 ms one-time Render-thread `glGetTexImage` re-fetch only if a brand-new unseen block type enters Voxy LOD baking after >5 s idle.

---

## Part 3: Single-Variable Screening Runs (`-Xmx8096M`, Java 25 unless noted)

| Run | Change vs Baseline | Live (MiB) | Delta Live | Committed (MiB) | NMT Non-Heap (MiB) | RSS+Swap (MiB) | Delta RSS+Swap | Launch->Title | Join->Play | Join->EMI | F3+T | EMI | FPS |
|---|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| `base_full_8096` | Baseline (Java 25, G1 32M) | 7,177.5 | 0 | 8,096.0 | 1,852.9 | 12,267.4 | 0 | 127.5s | 41.5s | 63.0s | timeout | 161,481 | 86 |
| `base_full_10240` | Baseline `-Xmx10240M` | 7,307.3 | +129.8 | 10,240.0 | 1,929.4 | 14,442.3 | +2,174.9 | 123.9s | 41.3s | 64.2s | 75.7s | 161,481 | 112 |
| `jvm_coh_8096` | `-XX:+UseCompactObjectHeaders` | 6,756.9 | **-420.6** | 8,096.0 | 1,862.6 | 12,228.3 | -39.1 | 125.6s | 41.9s | 64.3s | 163.8s | 161,482 | 83 |
| `jvm_g1reclaim_8096` | COH + G1 free ratios (10/20) + 30s periodic GC | 6,675.8 | **-501.7** | **7,552.0** | 1,836.3 | **11,649.8** | **-617.6** | 139.3s | 46.7s | 73.9s | 165.3s | 161,479 | 60 |
| `jvm_jemalloc_8096` | `LD_PRELOAD=libjemalloc.so.2` (`decay:5000`) | 7,196.5 | +19.0 | 8,096.0 | 1,836.7 | **11,814.7** | **-452.7** | 146.2s | 50.3s | 79.2s | n/a | 161,483 | 86 |
| `jvm_arena2_xss512k_8096` | `MALLOC_ARENA_MAX=2` + `-Xss512k` | 7,159.4 | -18.1 | 8,096.0 | 1,830.8 | **11,869.2** | **-398.2** | missing | 47.0s | 71.2s | n/a | 161,480 | 103 |
| `jvm_g1_16m_8096` | G1 16M regions, default NewSize/Reserve | 7,157.4 | -20.1 | 8,096.0 | 1,852.8 | 12,273.1 | +5.7 | 132.2s | 49.4s | 76.0s | n/a | 161,481 | 58 |
| `jvm_strdedup_8096` | `-XX:+UseStringDeduplication` | 7,097.6 | -79.9 | 8,096.0 | **2,002.2** | 12,365.0 | **+97.6** | 125.8s | 41.7s | 63.7s | n/a | 161,482 | 91 |
| `jvm_java21_check` | OpenJDK 21.0.13.1 (title screen) | *(title)* | — | *(title)* | 1,562.5 (+119) | 10,557.9 (+199) | +199.1 | 149.1s | missing | missing | n/a | — | — |
| `jvm_zgc_8096` | `-XX:+UseZGC -XX:ZUncommitDelay=30` | FAIL | — | 8,096.0 | — | ~12,629 | +362 | missing | FAIL | FAIL | n/a | — | — |
| `jvm_parallel_8096` | `-XX:+UseParallelGC` | FAIL | — | ~7,196 | — | ~12,068 | — | missing | FAIL | FAIL | n/a | — | — |
| `jvm_serial_8096` | `-XX:+UseSerialGC` | FAIL | — | 8,096.0 | — | ~11,873 | — | missing | FAIL | FAIL | n/a | — | — |
| `jvm_shenandoah_8096` | `-XX:+UseShenandoahGC` | FAIL | — | 8,096.0 | — | — | — | missing | FAIL | FAIL | n/a | — | — |
| `cfg_modernfix_dynres_8096` | ModernFix `mixin.perf.dynamic_resources=true` | 6,783.9 | **-393.6** | 8,096.0 | 1,848.1 | 12,201.5 | -65.9 | 130.7s | 44.1s | 69.1s | n/a | 161,482 | 0* |
| `cfg_alltheleaks_8096` | AllTheLeaks all 4 flags (**FAIL recipe check**) | 6,922.4 | -255.1 | 8,096.0 | 1,867.9 | 12,314.1 | +46.7 | 135.5s | 43.4s | 66.5s | n/a | **157,090** | 95 |
| `cfg_alltheleaks_safe_8096` | AllTheLeaks `disableSearchTree` + `resourceLocationDedupe` | 7,115.5 | **-62.0** | 8,096.0 | 1,845.6 | 12,263.9 | -3.5 | 131.6s | 44.4s | 70.0s | n/a | 161,481 | 96 |
| `cfg_ferrite_compact_8096` | FerriteCore `compactFastMap = true` | 7,128.5 | **-49.0** | 8,096.0 | 1,843.8 | 12,211.2 | -56.2 | 132.4s | 45.2s | 68.6s | n/a | 161,481 | 89 |
| `proto_voxy_fixed_8096` | `client-perf 1.0.11`: Voxy lazy `samplerTexture` (+ gzip anim) | 6,971.8 | **-205.7** | 8,096.0 | 1,866.2 | 12,436.8 | +169.4 | 137.8s | 44.5s | 67.4s | n/a | 161,473 | 101 |
| `proto_unionfs_only_8096` | `client-perf 1.0.11`: `DeferredAnimations` gzip only | 7,042.9 | **-134.6** | 8,096.0 | 1,842.9 | 12,232.7 | -34.7 | 133.1s | 43.7s | 67.9s | n/a | 161,481 | 96 |
| `proto_audit_only_8096` | `client-perf 1.0.11`: gzip + `AuditTrail` + Mixin `Locals` | 7,010.5 | **-167.0** | 8,096.0 | 1,845.7 | 12,137.0 | -130.4 | 131.9s | 50.2s | 78.3s | n/a | 161,450 | 75 |
| `opt_no_jei_8096` | Remove JEI (**REJECT**: loses 69,628 EMI recipes) | 7,032.9 | -144.6 | 8,096.0 | 1,853.7 | 12,275.4 | +8.0 | 134.1s | 32.8s | 42.6s | n/a | **91,853** | 95 |
| `opt_no_voxy_8096` | Voxy `enabled = false` (**OWNER OPTION**) | 6,731.9 | **-445.6** | 8,096.0 | 1,831.3 | 12,148.0 | -119.4 | 133.0s | 42.4s | 63.7s | n/a | 161,482 | 104 |
| `combo_best_6144` | Best combo at `-Xmx6144M` (stretch test) | 5,488.6 | -1,688.9 | 6,144.0 | 1,824.0 | 9,914.7 | -2,352.7 | 136.8s | 66.7s | 123.8s | timeout | 161,483 | 38 |

---

## Part 4: Ranked Reduction Plan

| Rank | Reduction | Measured Saving | Risk | Status |
|---:|---|---|---|---|
| 1 | **Java 25 `-XX:+UseCompactObjectHeaders`** (with `-XX:+IgnoreUnrecognizedVMOptions` for Java 21) | **-420.6 MiB live heap** | Very low | **Shipped in PR** (`instance.cfg`, `docs/jvm-args.md`) |
| 2 | **G1 Heap Reclamation (`MinHeapFreeRatio=10 MaxHeapFreeRatio=20 G1PeriodicGCInterval=30000 +G1PeriodicGCInvokesConcurrent`)** | **-544 to -736 MiB committed heap** -> **-580 to -618 MiB RSS+Swap** | Low-medium (trades ~19% avg FPS: 115.4 -> 93.6 FPS, 26–51ms Mixed GC for ~600 MiB lower RSS+Swap) | **Not shipped** (removed for the FPS cost) |
| 3 | **ModernFix `mixin.perf.dynamic_resources=true`** | **-393.6 MiB live heap**, cuts F3+T to 74.8–81.0 s | Low-medium | **Shipped in PR** (`.pakku/client-overrides/config/modernfix-mixins.properties`) |
| 4 | **`autisnautics-client-perf` 1.0.11: Voxy `SoftwareRasterizer.samplerTexture` idle release** | **-205.7 MiB live heap** (frees 256 MiB single `int[]` after 5 s idle) | Low | **Shipped in PR** (`-Dautis.voxyLazy=false` to disable) |
| 5 | **`autisnautics-client-perf` 1.0.11: `DeferredAnimations` gzip + `TransformerAuditTrail` & Mixin `Locals` cleanup** | **-167.0 MiB live heap**, -130.4 MiB RSS+Swap | Very low | **Shipped in PR** (`-Dautis.cleanAudit=false` to disable audit cleanup) |
| 6 | **AllTheLeaks `resourceLocationDedupe=true`** (`disableSearchTree` dropped!) | **~49 MiB live heap** | Very low | **Shipped in PR** (`.pakku/client-overrides/config/alltheleaks.json`) |
| 7 | **FerriteCore `compactFastMap = true`** | **-49.0 MiB live heap** | Very low | **Shipped in PR** (`.pakku/client-overrides/config/ferritecore-mixin.toml`) |
| 8 | **Linux-only `MALLOC_ARENA_MAX=2`** (optional env var, not shipped cross-OS) | **-398.2 MiB RSS+Swap** (or -452.7 MiB with `jemalloc`) | Very low (Linux only) | **Documented as optional** in `docs/jvm-args.md` |
| 9 | **NeoForge/SecureJarHandler orphaned `UnionFileSystem` cleanup** | **~450–600 MiB potential** (897.3 MiB in `jdk.nio.zipfs`, 2–3x duplicated) | Medium (blocked by JPMS) | **Prototyped behind `-Dautis.cleanUnionFs=true`** (off by default) |
| 10 | **Voxy `enabled = false`** | **-445.6 MiB live heap**, +18 FPS | Removes distant LODs | **Needs owner decision** (excluded from PR) |
| 11 | **Continuity `emissive_textures = false`** | **~224 MiB potential** (1.38M `EmissiveBakedModel`s) | Removes emissive overlays | **Needs owner decision** (excluded from PR) |

## Asset Audit Summary
- **Block/item atlas PNGs >= 0.5 MiB RGBA:** 13 files (**9.6 MiB** total; includes one accidental screenshot in `cobblemon_legendary_orbs`). The 8192x8192 atlas is driven by 488 mods' standard sprites, not rogue oversized block textures.
- **Entity/GUI/effect PNGs >= 0.5 MiB RGBA:** 236 files (**601.3 MiB** raw RGBA) — loaded lazily on GPU/VRAM, not retained on Java heap at spawn.
- **Mod icons/logos >= 0.5 MiB RGBA:** 176 files (**630.9 MiB** raw RGBA) — only loaded when opening the Mods menu.
- **Large OGGs >= 500 KB:** 209 files (**418.0 MiB**) — streamed by OpenAL when played.

## Failed / Rejected Ideas
- **`-XX:+UseStringDeduplication`**: -79.9 MiB live heap, +149.3 MiB NMT non-heap -> **+97.6 MiB worse RSS+Swap**.
- **Removing JEI**: -144.6 MiB live heap, **-69,628 EMI recipes** (`161,481 -> 91,853`).
- **ZGC / Parallel / Serial / Shenandoah on baseline `-Xmx8096M`**: all 4 failed to reach interactive state on baseline 8096M (2–4 normal `System.gc()` calls each; genuine headroom exhaustion).
- **AllTheLeaks `ingredientDedupe` + `preventSearchIgnoredItems`**: dropped 4,391 EMI recipes (`157,090` vs `161,481`).
- **G1 16M regions**: no real gain (-20 MiB noise), lower FPS (58 vs 86).

## What Was Not Tested
- Moving Create contraptions under `dynamic_resources=true` (static Create blocks verified).
- Re-testing Generational ZGC or Shenandoah on top of the reduced 6.07 GiB combination.
- Windows/macOS native memory behavior (`MALLOC_ARENA_MAX` is Linux/glibc only).
- Multi-hour play sessions or dedicated-server multiplayer client runs on 0.1.157.
- Live runtime tests of `Continuity` `emissive_textures=false` or removing optional client-only mods.
- Bootstrap JPMS module-open for `UnionFileSystem` cleanup.
