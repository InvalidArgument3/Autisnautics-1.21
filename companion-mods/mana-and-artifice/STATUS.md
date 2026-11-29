# Port status

Snapshot of the Mana and Artifice 1.20.1 (Forge 47.4) -> NeoForge 21.1.265 / MC 1.21.1 port.
No upstream source exists; this tree is decompiled from `mna-forge-1.20.1-3.1.11-all.jar`.

## Where it stands

| step | state |
| --- | --- |
| jar fetched + hash verified against Modrinth | done |
| 1.20.1 mappings (Mojang txt + mcp_config joined.tsrg) -> `srg2official.tsrg` | done, 32k fields + 62k methods |
| decompile (Vineflower 1.12, mc/forge/curios/geckolib/patchouli libs) | done, 1871 java files |
| SRG -> official rename in source | done, 11 names unmapped (Forge-patched members) |
| NeoForge 1.21.1 MDG project + resources + mods.toml + mixins + AT | done, `createMinecraftArtifacts` passes |
| compile | **0 errors** (was ~14.3k). `gradle build` produces `mna-3.1.11-1.21.1.jar` (32 MB) |
| dev client | `gradle runClient` (MDG) launches MC 1.21.1 + NeoForge 21.1.265 with `mna`, `curios`, `geckolib`, `patchouli`, `jei`, `lootr` loaded from `neoforge/libs` |
| **dedicated server** | **boots cleanly**: `Done (3.742s)! For help, type "help"`, 1290 recipes, 95 block items + 95 ritual effects + network messages + capabilities registered, no tag errors (`scripts/test-dev-server.ps1`) |
| in-pack boot | `scripts/test-in-pack.ps1` builds the jar, installs it into `mods/`, launches **headless** via `testing/launch-sp.ps1 -Headless`, waits on the KubeJS bridge, dumps `logs/latest.log` and the newest crash report |

**Never launch a visible client.** Only the documented headless path (`testing/launch-sp.ps1
-Headless` + `testing/bridge.ps1`) or the dev-server run is acceptable; `gradle runClient` opens a
window and is not to be used on this machine.

Runtime fixes found while booting (all "mod construction" aborts):
1. `@SubscribeEvent` handlers in `@EventBusSubscriber` classes must be **static**
   (`scripts/fix_static_handlers.py`).
2. Registering a class with no `@SubscribeEvent` methods throws - dropped `GuideBookEntries` and
   `CommandSerializerInit` from the bus, and `scripts/drop_empty_subscribers.py` removes the
   annotation from six classes that had none.
3. `VillagerRegistry` carried two `@EventBusSubscriber` annotations (outer class had no handlers).
4. 1.21.1 tick events are abstract: handlers must take `ClientTickEvent.Post` etc.
   (`scripts/port_tick_events.py`).
5. `ExplosionEvent` / `PlayerTickEvent` are abstract too - `ExplosionEvent.Start`, `PlayerTickEvent.Post`
   (`scripts/find_abstract_events.py` finds every handler whose event type is abstract, in one pass).
6. `MAttachments.register(modBus)` was never called, so no attachment types existed at runtime.
7. Mixin targets must exist: `Entity#canEnterPose` was removed in 1.21.1, so the shrink effect now
   scales `getDimensions(Pose)` (`scripts/check_mixin_targets.py` verifies every `method = "..."`).
8. `Registries` called `DeferredRegister#register(NeoForge.EVENT_BUS)` from its `NewRegistryEvent`
   handler; NeoForge rejects a `RegisterEvent` listener on the game bus. Custom registries are now
   registered on the mod bus from the constructor (`Registries.register(modBus)`).
9. `@EventBusSubscriber` classes whose handlers are all `@OnlyIn(Dist.CLIENT)` lose them to the
   runtime dist cleaner on a dedicated server, which then aborts with "no @SubscribeEvent methods".
   Twelve classes now carry `value = Dist.CLIENT` (`scripts/mark_client_subscribers.py`).
10. Custom registries are looked up *during* `RegisterEvent` (construct tasks, factions), so
    `MnaRegistry` resolves its backing `Registry` lazily and tolerates it being absent.
11. `shim/` had drifted from the tree: `Copy-Item shim/* -> tree` silently reverted newer shim code
    (e.g. `ItemHelper.save`, `Enchants.getHolder`, `MnaRegistry.key`). `scripts/sync_shims.py` now
    copies two-way (tree wins), and `run_passes.ps1` uses it instead of a blind copy.
12. Registering into a vanilla registry from `FMLCommonSetupEvent` throws "Registry is already frozen":
    criterion triggers (`CustomAdvancementTriggers`, also had over-snake-cased ids like
    `a_f_f_i_n_i_t_y__t_i_n_k_e_r`) and loot function types (`GlobalLootModifiers`) are now
    `DeferredRegister`s on the mod bus; `MALootConditions` uses `RegisterEvent#register`.
13. `NeoForge.EVENT_BUS.register(this)` in a constructor throws unless the object has handlers:
    removed from `RitualEffect` (every ritual effect) and `Ritual`.

`scripts/preflight.py` runs the two auto-fixes and the five structural checkers in one go (it caught
`GlobalLootModifiers` keeping a now-handler-less `@EventBusSubscriber`); run it before every boot test.

14. Datapack namespaces moved: `data/<mod>/forge/biome_modifier` -> `data/<mod>/neoforge/biome_modifier`
    with `neoforge:add_features`/`neoforge:add_spawns`, `data/forge/tags` -> `data/c/tags`, and every
    `forge:<tag>` value -> `c:<tag>` (`scripts/port_data_namespaces.py`, `port_biome_tags.py`). Without
    it the worldgen biome tags fail to load (`Couldn't load tag mna:wellspring_earth ... #forge:is_swamp`).
15. NeoForge renamed the common tags themselves: `is_peak` -> `is_mountain/peak`, `is_slope` ->
    `is_mountain/slope`, `is_coniferous` -> `is_tree/coniferous`, `stone` -> `stones`, `glass` ->
    `glass_blocks`, `sand`/`sands`, `string`/`strings`, `cobblestone/normal` -> `cobblestones/normal`
    (`scripts/port_common_tags.py`, verified by `check_common_tags.py`: 0 unknown references).
16. Biome-modifier JSON codecs changed shape: `neoforge:add_spawns` needs `spawners` as a **list** and
    `neoforge:add_features` needs `features` as a **list** - single objects fail to parse
    (`Failed to parse mna:neoforge/biome_modifier/barkling_spawning.json`). Converted by
    `scripts/port_biome_modifiers.py` (24 files, part of preflight).
17. `ModConfigEvent.Unloading` fires with an already-unloaded spec, so re-baking threw
    "Cannot get config value before config is loaded" on every server stop; the three config classes
    return early (`scripts/fix_config_unload.py`).
18. Decompiler artefact: `ManaResevoirTile` read `ManaweaveProjectorBlock.FILL_LEVEL` (another block's
    property), so ticking a mana resevoir threw
    `Cannot get property IntegerProperty{name=fill_level} as it does not exist in Block{mna:mana_resevoir}`.
    Cross-class block-property references are worth grepping for.

## Gameplay verification (headless)

`scripts/test-gameplay-rcon.ps1` boots the ModDevGradle dedicated server with RCON (fresh world each
run) and runs a command sweep: `/list`, `forceload`, `setblock`/`fill` of M&A blocks, `summon` of M&A
mobs, `data get`/`tp`/`kill` on them, and the mod's own command tree. Each response is printed and any
M&A exception raised during the sweep is dumped.

Verified working (final clean-slate sweep: 16 of 17 commands ok, **zero M&A exceptions**):

| check | result |
| --- | --- |
| `setblock mna:vinteum_ore`, `mna:mana_resevoir`, `mna:eldrin_altar`, `mna:chimerite_crystal_blue` | Changed the block |
| `fill ... mna:chimerite_block` | Successfully filled 7 block(s) |
| mana resevoir block entity ticking | no exception (was crashing on the wrong `FILL_LEVEL` owner) |
| `summon mna:pixie`, `mna:faerie_light`, `mna:demon_stone` | Summoned |
| `data get entity @e[type=mna:pixie]`, `tp`, `kill` | data returned, teleported, killed |
| `help mna`, `mna progression ...` | command tree intact ("A player is required" without a player) |

53 entity types are deliberately `.noSummon()` (spell projectiles, brooms, constructs, ritual entities),
so `summon` refusing those is correct vanilla behaviour, not a port defect.

Boot-loop tooling: `scripts/check_bus_registrations.py`, `check_bus_mismatch.py`,
`find_abstract_events.py`, `check_mixin_targets.py`, `last-crash.py`, and the runners
`test-in-pack.ps1` (build -> install -> headless launch -> bridge poll -> log dump -> stop),
`baseline-pack.ps1` (same, with the M&A jar parked) and `test-dev-server.ps1` (dedicated server, no
window at all).

## Test environments

* **The pack cannot currently boot on its own.** `baseline-pack.ps1` parks the M&A jar and launches
  the unmodified pack headless; it dies on three unrelated mods: `adventurers_harness_portals`
  (`HarnessMiningMixin` descriptor mismatch), `yeetusnarratus` (`TOGGLE_NARRATOR` keybind null on the
  client tick) and `ip_aeronautics`/`voxy` (`MixinVoxyRenderSystem_OwnHeightRange`). So the pack is not
  a valid test bed until those are fixed upstream - a failure there is not the port's.
* **With M&A installed the port loads.** Round 8 of the pack test reached `Minecraft.tick` with the
  port's jar in `mods/` and had zero `com.mna` frames in the log; the fatal was `yeetusnarratus`.
* **`test-in-world.ps1`** is the in-world bed: parks the pack mods that are broken independently of the
  port, builds and installs the jar, launches headless into `AutisTest`, drives the KJS bridge, and
  restores every parked jar. **It is currently unusable**: the pack's own faults stack up
  (`adventurers_harness_portals`, `YeetusNarratus`), and parking the `iris`/`sodium`/`voxy` stack is
  refused by FML because `flerovium`, `create_submarine`, `colorwheel` and `portalrenderguard` declare
  it mandatory - so a client can't be brought up until the pack's mod set is fixed.
* **`test-gameplay-rcon.ps1`** is the replacement for gameplay checks: ModDevGradle dedicated server
  with RCON enabled, then a scripted command sweep (`summon` M&A entities, `setblock`/`fill` M&A blocks,
  `mna wellspring create one`, `mna faction set`, `data get`/`tp`/`kill` on the summoned entities).
  It reports each command's response and any M&A exception the commands raised - all headless.
* **In-world round 2 had zero M&A errors**: the only M&A line was the pre-existing
  `Failed to query auras from the server`; the client died later on the pack-side `iris`/`sodium` config
  race ("Mod with id iris not found in ModList"). Round 1's `HUDOverlayRenderer.instance` NPEs were fixed
  by initialising the field at declaration - GUI layers render before `FMLClientSetupEvent`.

```
cd neoforge
$env:JAVA_HOME="C:\Program Files\Zulu\zulu-21"
gradle runClient            # dev client with the mod
gradle runServer            # dedicated server
gradle build                # jar in build/libs
```
`neoforge/libs` holds the 1.21.1 dependency jars copied from the pack's `mods/`; they are declared
`implementation` (not `compileOnly`) so FML finds them at runtime - the mod's `neoforge.mods.toml`
requires curios/geckolib/patchouli, and a missing one aborts loading with "missing prereqs".
Patchouli's version string is `1.21.1-93-NEOFORGE`, so its range must be `[1.21.1-93,)`; a bare
`[93,)` never matches because maven compares the leading `1` first.

What is left is runtime work: the port compiles and loads, but no world has been run yet, so
registration/data/recipe behaviour is unverified.

**The target API shapes are documented in [docs/PORTING-NOTES.md](docs/PORTING-NOTES.md), which is
backed by a local mirror of the NeoForge 1.21.1 documentation (`docs/neoforge-1.21.1/`, 46 pages,
regenerate with `py scripts/fetch_docs.py`).**

## Error buckets (compile38) and what each needs

| count | bucket | plan (documented 1.21.1 shape) |
| --- | --- | --- |
| - | total | see latest `work/compile*.log` (5162 at compile52) |
| ~240 | networking: `NetworkDirection` (96), `ServerMessageDispatcher`'s `PLAYER` (50), `PacketDistributor` mob-effect packets (94) | `RegisterPayloadHandlersEvent` + `PayloadRegistrar`, `CustomPacketPayload` records with `StreamCodec`; this is the one subsystem left that needs a design pass rather than case-by-case fixes (61 packet classes in `messages/to_server` and `to_client`) |
| ~172 | entity/block registration cascades (`EntityInit` inference 100, `BlockInit` 72) | both are downstream of entity/block classes that do not compile yet; fix the classes, the inference failures disappear |
| ~66 | `CompoundTag cannot be converted to Provider` | the construct capability classes' own `save(CompoundTag)` now want `HolderLookup.Provider` |
| ~44 | `EnchantmentCategory` | data-driven enchantments: `Enchantment.EnchantmentDefinition` + `DeferredRegister.create(Registries.ENCHANTMENT, "mna")` |
| ~44 | `ToolAction` (Forge) | gone in NeoForge 1.21.1: tool behaviour is data-driven (`Tool`/`ItemAbility`), so the axe-arm construct needs its own check |
| rest | long tail: fluid stacks, recipes/`RecipeInput`, GUI/blit, particles, models, mixins | hand work per package |

**Ported already** (keep out of the bucket list): capabilities -> `AttachmentType`s (all 7 in
`capabilities/MAttachments.java`, providers are static accessors + `IAttachmentSerializer`, queries are
`Opt.of(Provider.get(receiver))`), mod-owned registries -> `DeferredRegister` + `com.mna.port.MnaRegistry`
(with `LegacyRegistry` now bound from `Registries`), advancement criteria, menu/screen registration,
config, GUI image buttons, synced entity data, inventory/durability/NBT helpers.

## Shims added (all in `com/mna.port`, source of truth in `shim/`)

`scripts/run_passes.ps1` copies `shim/` into the source tree as step 0, so a rebuild from `src/` does
not lose them.

* `RegistryObject` / `DeferredRegister` - keep the 1.20.1 registration API (`get`, `getId`,
  `isPresent`, `getKey`, `register(bus)`) on top of NeoForge's `DeferredHolder` so ~1350 call sites
  did not need rewriting. `register` is generic (`<I extends T>`) because the mod assigns results to
  narrower field types (`RegistryObject<TieredItem>`), which 1.20.1 Forge's signature allowed.
* `Nbt` - `getOrCreateTag`, `getTag`, `hasTag`, `setTag`, `setHoverName` on `DataComponents.CUSTOM_DATA`.
  `CustomData#getUnsafe()` returns the live tag, so mutation persists like the old NBT API did.
* `Effects` - `MobEffect` -> `Holder<MobEffect>` for the 1.21.1 effect APIs.
* `Menus` - `NetworkHooks.openScreen` replacement (`player#openMenu`).
* `NonNullLazy` - Forge's `NonNullLazy` on top of NeoForge's `Lazy`.
* `LegacyRegistry` - resolver indirection for what `@ObjectHolder` used to do (mod registries +
  data-driven enchantments). **Not wired up yet**: `bind`/`bindEnchantments` need calls from mod setup,
  and the eager static-init lookups in the `@ObjectHolder`-derived fields are a runtime landmine
  (class-load order vs registry freeze).

## Landmines found the hard way

1. FART cannot remap a member-only mapping (identity class names + official-named libs) - it NPEs in
   `EnhancedRemapper`. Decompile the SRG jar and rename in source text instead (`rename_srg.py`);
   SRG ids are globally unique per member, two collisions handled there.
2. Vineflower copies the jar's non-class entries into the output directory, so `src/` contains
   `assets/`, `data/`, `META-INF/` - they must not be copied into `src/main/java`.
3. Forge's `@ObjectHolder` gave null-initialised statics resolved at registry-population time. Any
   eager replacement breaks if the class is loaded during registration; prefer `DeferredHolder` or a
   lazy resolver per registry.
4. `Accesstransformer.cfg` from 1.20.1 needs pruning: lines for classes removed in 1.21.1
   (`StructureFeature`, `StructureSettings`, `com.mojang.math.Matrix4f` fields, `GuiComponent`) are
   fatal to the NeoForm AT step, and one stray `;` in a class entry kills it as well.
5. Port tree is gitignored on purpose (all-rights-reserved code); `scripts/`, `README.md` and this
   file are the only tracked parts.
6. Decompiled files are huge (Construct.java is 3000 lines) and the mod's own API names collide with
   vanilla renames: a blanket `.color(...)` -> `.setColor(...)` pass breaks `ARGB32.color(...)` and
   the mod's own `MAParticleType.setColor`, and a blanket `RenderUtils` -> `RenderUtil` breaks the
   mod's `WorldRenderUtils`. Fix those per line from the javac log (`fix_from_log.py`) instead.
7. Rewrite passes must be idempotent: a pass that rewrites `x.getTag()` into `Nbt.getTag(x)` will see
   `.getTag(` again on the next run and produce `Nbt.getTag(Nbt, x)`. Guard on the shim receiver.

## Next session: start here

1. `docs/PORTING-NOTES.md` + `docs/neoforge-1.21.1/` hold the documented 1.21.1 shapes for
   capabilities, networking, advancement triggers, config, fluids, curios - port to those, not to
   1.20.1-shaped shims.
2. Order of work by error volume: capabilities/`AttachmentType`s, advancement triggers, packets,
   GUI widgets, curios 9, attributes.
3. After each chunk: `cd neoforge; gradle -p . compileJava > ..\work\compile.log`,
   `py scripts/analyze_errors.py work/compile.log`, then `py scripts/fix_from_log.py work/compile.log`.
