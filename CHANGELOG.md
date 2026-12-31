# Changelog
## [0.1.160]
- Tune Cobblemon wild spawn density, legendary weights, and rarity buckets (#567, #575, #576).
- Limit cave Subterranodons and remove spawn animations (#572).
- Add brass recipe to the NuclearCraft alloy furnace (#560) and centrifuge recipe for helium from nitrogen (#574).
- Lower Deus Sanguinis tome upgradeLevel from 6 to 5 and preserve the `neovitae:alchemytable/deus_sanguinis_tome` recipe ID (#495).
- Allow Adventurer Harness mining while carrying a block with CarryOn (#580).
- Expand Tide fish finder `InfoItemContainer` items from accessory slots (#577).
- Enforce hard pre-release server and client boot and world-load gate (#564).

## [0.1.159]
- Fix startup crash (`IllegalClassLoadError`) in `packfixes` by moving its mixins into `dev.wyseman.packfixes.mixin` (`packfixes-1.0.1`).

## [0.1.158]
- Beacons work under roofs. Use Sky → Through Blocks to stop the beam at a roof while keeping powers and other visuals. Reach, weighted pyramids, lower costs, Voxy terrain occlusion and same-dimension rift bridges are included.
- Link 1×1 portal openings and enter negative target depths on submarine consoles.
- Ride both Rapidash forms. Second riders use their own camera, and mounts resync seats after portal travel.
- Hanging signs restore their text after display items are removed. Split the Atom hazmat protects against Infernal Cross radiation. Lead Platinum uses silver.
- NPCs handle short replies and failed tasks more reliably, reuse crafting tools and plan intermediate grapple hops.
- Reduce wild Pokémon density and prevent runaway fireball piles. Operators can use /shipcost to investigate physics lag.
- Preserve TreeChop log states across updates, reduce map log spam and disable hotbar highlights and HUD batching to prevent transparent items.

## [0.1.157-next.1]
- Restore AE2 interface textures by removing outdated AE2 GUI overrides from Create Energistics and Create Style Interface (#554).
- Add kill-based evolutions to all 14 Autisnautics origins. At 1,000, 5,000 and 10,000 mob kills, chat offers the Evolved, Ascended and Apex tiers, and you choose whether to accept. Each tier adds attribute or damage bonuses, and Apex keeps every type of bonus from Ascended (#485, #511, #513, #455).
- Update `murllos-beacon` to 1.2.7-nf.3. Warps are free by default, with an optional XP cost in `config/murllos-beacon-common.toml`. Beacons linked by sky bridge share one level of their effect. Broken beacons keep their paid tier, upgrades charge only the difference, and beams show a spell circle for each effect (#506).
- Portal Linker 1.3.1 lets survival players link a frame on land to a moving Sable ship or link two ships. Links survive rotation, assembly, disassembly, and ship travel between dimensions. Ship Claims and Open Parties and Claims protect both ends (#505, #507).
- Move the Overworld portal to Sky Islands from Y656 to Y800. The Sky Islands side stays at Y180. Dedicated servers now defer portal validation until dimensions load, repair missing links, and log administrator changes (#504).
- Keep riders and passengers together through portals and Sky Islands boundary recovery. Preserve Pokémon flight state and Immersive Aircraft engine power, roll, and seating. Immersive Aircraft no longer crash against a portal while destination chunks load (`portalmountfix` 1.0.2, `autisnauticsrifts` 1.5.49, #518, #516).
- The Ender Dragon prestige no longer upgrades other rift bosses. Sealed rift bosses that were already upgraded return to base strength when they load, and duplicate rift bosses that ignored all damage are removed (#517, #493).
- Create harvesters now pick Cobblemon berries and ripe apricorns and leave the plant to regrow, collect hearty grains, and replant electric, grassy, psychic and misty seeds on farmland. They no longer cut apricorn leaves. A harvester on a moving Sable ship no longer crashes the server when it reaches a ripe berry (#515, #522, #503).
- Spore infected no longer freeze in cold biomes, including the cold parts of Sky Islands (#521).
- Reduce client Java heap use by about 0.95 GiB on Java 25, so singleplayer fits in an 8 GB heap and survives an F3+T reload. Total process memory is still about 12 GB. New Prism imports get the new Java arguments; existing Prism instances keep theirs, and `docs/jvm-args.md` has the line to paste (`autisnautics-client-perf` 1.0.11, #498).
- Update `autisnautics-npc` to 0.2.5. Adds LLM profiles with encrypted key storage, an editable to-do list per bot, NPC voices that nearby players can hear, better tool and crafting choices, and an operator-only `/npc xray` toggle. Automatic supply order review is now off by default (#488, #489, #492).
- Fix a crash when pondering Create electric pumps after leaving a world (`littletiles-compat` 1.0.2, #512).
- Let players turn on offline forceloading for their own Open Parties and Claims chunks (#514).
- Speed up release builds and check that the Prism zip carries the intended Java arguments (#487, #510).

## [0.1.157]
- Add `regex-search-sable-compat` to search and highlight containers on Sable grids (#484, #438).
- Add dyeable moss recipe for blooming moss block (#483, #384) and `/oredistribution` debug command (#482, #391).
- Allow spectator left-click entity spectating with Better Combat toggle (#481, #473), set Artifacts snorkel water breathing to infinite (#480, #411), and allow Pokédex, PC, and Healing Machine use in OPAC claims (#479, #456, #457).
- Fix mounted Pokémon camera `yRot` in `cobblemon-sable-compat` (#478, #446) and clear Voxy `ChunkBoundRenderer` add/remove queues on reset (#477, #442).
- Port Murllo's Beacons 1.2.7 to NeoForge 1.21.1 with shader, Voxy, and Sable grid support, Dimensional Rift and sky-bridge warps, and per-beacon visual UI (#448).
- Update `shipclaims` to 0.2.0 with Gradle build, GUI, and limits, add `walker-portal-guard` 1.0.0, and update `littletiles-compat` to 1.0.1 (#476).
- Add `voxy-view-guard` to fix glasses crash with Voxy, rate-limit `SablePhysicsGuard` recovery (#475, #474), and add server-side safety net for `sky_islands` boundary crossing (#466).
- Update `skin-signature-bypass` to 1.0.1 to unlock other players' skins (#469).
- Fix server updater self-overwrite and settings loss, track stock SHA-1 hashes to preserve local customizations, and protect only LLM configs (#464, #467, #468).

## [0.1.156]
- Add Create: Split the Atom 0.7.1 and Ruminate 0.7.1, move deposits to Infernal Cross with unification and a primer quest chapter, and remove broken `sta` biome modifiers blocking world creation.
- Update `autisnautics-npc` to 0.2.2 (includes `dailyTokenBudget=0`).
- Add `skin-signature-bypass` companion mod for offline launchers and add `ely.by` fallback to SkinRestorer `autoFetch.providers`.
- Fix portal teleport disconnects, Touch 'n Motion wall rays near Sable ships, Poke Balls landing in claims, hoppers collecting items on Sable ships, saved IE wire sync under Immersive Portals, Neo Vitae & Create berry harvesting, Carry On pasture pickups, Command Staff recipe, Truly Modular smelting in Modern Foundry, and Blobbian quest reward guard.
- Disable Infernal Mobs Sticky modifier, add CI delta patch release assets and updater patch apply, and stop downloading full LFS history in Build Project.

## [0.1.155]
- Add the client-only Sodium x Accessories render fix 1.0.0 to restore the Accessories window and preview rendering with Sodium 0.8.15.
- Upgrade Sable to 2.0.7 with updated Walker addons and the Bits n Tracks collision fix, plus Immersive Portals physics and shader compatibility.
- Update the bundled AnalogLib yt-dlp to 2026.12.12.

## [0.1.154]
- Add the client-only Sodium x Accessories render fix 1.0.0 to restore accessory previews and prevent the Sodium 0.8.15 vertex consumer crash.
- Keep Ixeris enabled and queue framebuffer resize callbacks on the render thread to prevent the Veil resize crash.
- Hold Sable at 2.0.6 while fixing a Bits n Tracks collision injection incompatible with 2.0.7; keep the current Walker addons.

## [0.1.153]
- Upgrade Adventurer's Harness to 1.4 and all nine custom harnesses to companion 1.7.0; disable Overdrive in multiplayer while retaining Inject Stimulants.
- Add a template-free Diamond Warrior to Netherite Warrior Harness upgrade that preserves components and contents.
- Fix Undergarden mithril generation and add one-time retrogen for loaded chunks.
- Include the merged mod updates and compatibility fixes; reconcile NeoVitae 1.1.58 and BiomeSpy 1.4.0 across exports.
- Include the latest merged Autisnautics NPC build from PR #393.

## [0.1.152]
- **Autisnautics NPC (autisnautics-npc 0.1.0):** updated the bundled NPC mod to the latest build, adding recipe ingredient preparation for blocked recipe steps and labels on bot inventory slots.

## [0.1.151]
- **Fix: Create World crash from stale CobGyms ancient relic ore features:** removed the remaining CobGyms ancient relic ore references from the Density Ores submarine hull config, Thaumaturge aspect index and rifts biome tag; the pack updater now also deletes the dead `ancient_relic` configured/placed feature and biome modifier files left behind by older installs, so world creation no longer fails with "Failed to load registries".

## [0.1.150]
- **Stay mounted through portals (#323, portalmountfix 1.0.1):** ridden Cobblemon, Immersive Aircraft and other mounts no longer throw you off when crossing an Immersive Portal.
- **Rifts 1.5.45 (#351, #352, #353, #354, #357, #358):** opened Cataclysm rifts stay open when the Ender Dragon prestige respawn fires, and OP `/autisnautics_rift unseal nearest|dimension|all` re-seals them and clears their bosses. Prestige rift bosses no longer roll teleport/launch affixes. Cataclysm altar bosses (Maledictus) no longer loop spawning on their tombstone and spam screen shake. Modern Foundry sky slime islands now generate in the Sky Islands instead of the Overworld.
- **Autisnautics Ship Claims 0.1.0 (#356):** new claim console block you can place on an assembled ship to claim it and protect it with Open Parties and Claims. Craft with a compass, iron ingots and a Create brass casing; empty-hand right-click opens the menu.
- **Fix: struts crash on girder break (#331/#333/#334, strutsfix 1.0.0):** breaking a strut no longer throws a ConcurrentModificationException in `StrutBlockEntity.tick`.
- **Fix: boss health overlay disconnect (#339, bossbar-guard 1.0.0):** looking at an Infernal Mobs boss that also owns a boss bar (Iron's Spellbooks FireBoss/Tyros, DeadKing) no longer disconnects the client.
- **Fix: false magic death message from poison (#350):** Enigmatic Legacy's Poison now leaves you at half a heart without announcing a magic death.
- **Fix: Sable lodestone compasses (#302, sablelodestonecompass 1.0.3):** compasses track Sable-placed lodestones correctly alongside Quark, and legacy compasses migrate on join.
- **Fix: Navigation Table waypoint screen double-blur (#321, navtablexaerowaypoints 1.0.1).**
- **Better Combat toggle 1.0.1 (#362):** integrates boogaloo core best practices - two-handed offhand hiding, weapon range tooltips, combo tracking, and stuck-swing cleanup when toggling between Better Combat and vanilla.
- **Angel origin (#328/#329):** Alex's Caves candy cavity sweets now count as sugar.
- **Recipes (#293, #326, #327, #330, #332, #340):** twisted log and sapling get an overworld recipe; obsidian melts in the smeltery; default Create gravel and red sand washing duplicates removed; saguaro cactus can be shaped into vanilla cactus.
- **Server and config:** Analog Audio's built-in cassette file server is enabled (#322); NeoVitae soul snare no longer targets non-Enemy mobs (adventurers-harness-portals 1.6.4, #338); LLM chat bot per-player cooldown raised to 10 minutes (#324); pack updater supports manual no-argument runs with root auto-discovery (#341); first-join starter items and MOTD are skipped for NPC bots.
- **Cobbreeding 2.4.1 (#363/#364):** added for Cobblemon breeding.

## [0.1.149]
- **Sky Islands (#319, autisnauticsrifts 1.5.42)** Fly up through the Overworld ceiling at Y 656 to reach the Sky Islands. Descend through Y 180 to return. The `/skyislands` command has been removed. On existing worlds missing the connection, a server operator can run `autisnautics_rift link_sky` once from the console.
- **Client memory (#314, autisnautics-client-perf 1.0.9)** Cleaning up scan data and adjusting the EMI cache reduced live Java heap usage by about 350 MiB. Total RAM usage did not drop in tests with the default Java settings.

## [0.1.148]
- **Sky Islands dimension (#273, #313, autisnauticsrifts):** new dimension `autisnautics:sky_islands` with floating islands and no sea. Villages, trial chambers, pillager outposts, woodland mansions, desert and jungle temples and igloos now generate up there, not in the Overworld. It sits above the Overworld with no barrier, with no lava at the bottom and a single membrane layer. `/skyislands` (op) takes you to an island, `/skyislands leave` brings you back.
- **Cataclysm bosses no longer leave a respawner block (#312, autisnauticsrifts 1.5.41):** the rift floor now clears 4 seconds after the boss dies, so loot lands on solid ground and the boss cannot loop through the portal.
- **Radiation (#312):** Creative and Spectator players no longer take NuclearCraft radiation. The radiation overlay and ticking now show without holding a Geiger counter (`radiation_require_counter` is off).
- **Cobblemon on Sable ships (#282, cobblemonsablecompat 1.0.1):** Pokemon can walk on a ship, ridden Pokemon move freely on one, and the Cobblemon PC works on a ship.
- **Navigation Table waypoints (#305, navtablexaerowaypoints 1.0.0):** shift-right-click (or empty hand on an empty table) opens a picker with your Xaero's Minimap waypoints or typed X/Y/Z. Server checks reach and the target block.
- **Fix: Xaero's World Map crash on open (#299, autisnautics-client-perf 1.0.8):** stale OpenGL error 1281 no longer crashes the map. Also guards a LittleTiles null chunk crash.
- **Client memory (#308):** Cobblemon animations keep less in memory. One Steam Deck run showed about 550 MiB less live heap at spawn.
- **Blaze Burner Adventurer's Harness (#283, #296, #301):** new late-game harness with real cogwheels, mirrored arms and three potato cannon arms. Arm poses match the base mod.
- **Fix: Psi CAD Assembler (#315):** part slots only take real parts, so a finished CAD no longer turns into a blank pink/black one. Psi quest icons show an assembled CAD.
- **Snail origin (#288):** ether disease works again (#271). Snail upsides removed again (#270, #213).
- **Petroleum (#291):** Create Diesel Generators fuel buckets burn in the portable engine and furnaces (#278). Lubricant can be processed with Create mixing recipes (#264). Gasoline superheats blaze burners (#267). Immersive Petroleum buckets still do not burn in the portable engine.
- **Fix: Metal Truss pipe works under a pumpjack (#289/#274).** Unused Coke Cake items removed (#290/#269).
- **Fix: remote typewriter no longer closes on moving ships (#287/#285, typewriterfix 1.0.1).**
- **Fix: Ars Nouveau magelights no longer render as black boxes in Voxy LODs (#286).**
- **Fix: client crash when a Gadgets n Gizmos hologram draws More Red wire (#298, renderflushguard 1.0.3).**
- **KANDELWICK disc (#297):** Water Breathing now also works from a Sophisticated Backpacks or Storage jukebox upgrade. The KubeJS script is a working watchdog for the vanilla jukebox and Sable ships.
- **Server and config:** Simple Backups keeps 5 backups, cap 200 GB (#303); Steam chat bridge reconnect fixes (#295); LOCAL chat is never forwarded to Steam or Discord (#284); BC-250 test harness added under `testing/bc250` (#292, dev only).
## [0.1.147]
- **Rifts reseal and boss dungeons rebuild on the Ender Dragon prestige respawn (autisnauticsrifts 1.5.37, by Wyseman):** when the prestige respawn fires, every Cataclysm boss-plugged rift is resealed and its boss dungeon plus 3-layer bedrock seal is rebuilt, immediately if the chunks are loaded and lazily (also after a restart) when they load. Stale bosses of the room are discarded so they cannot double-stack, and players inside a rebuilding dungeon are lifted above the roof with Slow Falling. New OP commands `/autisnautics_rift reseal nearest|all`. The prestige announcements now mention the reseal. Supersedes #262; verified in-game on THEWORKSTATIONTM (two boss rooms, kill+reseal, `reseal all`, restart with a rebuild pending, `prestige trigger_now`).
- **Ocean monuments and shipwrecks generate in Deep Sea only (autisnauticsrifts 1.5.35):** Structurify no longer disables `minecraft:ocean_monuments`/`shipwrecks` (and the `monument`/`shipwreck` structures). The sky-island Overworld is an ocean world too (sea level 188) with the same ocean biomes, so biome lists cannot separate the dimensions; the existing Deep Sea mixins now also refuse to start these two structures in any dimension with sea level below 256, so `oceanworld:deepsea` (300) gets them and the Overworld does not. Beached shipwrecks and all Cobblemon/other-mod monuments and coves stay disabled. Verified with a headless server: `/locate structure minecraft:monument` and `minecraft:shipwreck` succeed in deepsea and fail in the Overworld; the 1.5.34 jar finds them in the Overworld.
- **Client performance companion (#280, autisnautics-client-perf 1.0.3):** client-only mod plus two config defaults cutting the largest Render-thread CPU costs found in client Spark profiles, with no visual change.
- **Better Combat toggle (#275):** new keybind (Controls -> Combat Toggle, unbound by default) switches between Better Combat and vanilla combat (autisnautics-combat-toggle 1.0.0).
- **Typewriter remote-use hotkey works on dedicated servers (#214/#272):** new typewriterfix 1.0.0 mod.
- **Sable Lodestone Compass (#248):** lodestone compasses now track lodestones placed on Sable crafts (sablelodestonecompass 1.0.0).
- **Sable Leafcutter Anthill support (#252):** ship-bound Leafcutter Anthills work; Citadel ChunkCache cross-space OOM guard kept (citadel-chunkcache-guard).
- **Psi Adventurer's Harness (#162/#254):** 3-tier harness line with Daemon origin synergy.
- **Fix: universal tome repair (#261):** no longer throws or gets players kicked by Neruina.
- **Fix: Angel sugary cakes/pies grant sugar (#229/#257); sugar-rich food findings #217/#218.**
- **Fix: shulker box wheel scrolling (#233/#256):** large storage GUIs (e.g. manyullyn shulker) scroll over slots again.
- **Fix: duplicate copper wire cutting recipe removed (#184/#258); Regions Unexplored painted planks recipes added (#215/#260).**
- **Fix: Dimension Progression quest background and Rift Compass node (#253).**
- **Server performance:** jukebox water-breathing scan now uses block entities (#242/#259); fewer campsites/mimics, Cobblemon and mobcap entity load (#265); ServerCore vertical activation range enabled (#263).
- **Config:** FTB Essentials `/back` and `/tpa` disabled (#255); OPAC `maxPlayerClaims` set to 121 (#251); LLM chat bot renamed Warden, `@warden` trigger, new model and knowledge file (#241); MOTD points to the 1.21 repo (#266).
## [0.1.146]
- **Ponyta rideable, both forms (#57):** species-level riding addition (land/horse, middle seat) replaces the malformed PR74 form entry that created a duplicate junk Galar form. Verified in-game (species probe + send-out + mount on THEWORKSTATIONTM).
## [0.1.145]
- **Snail origin buff (#213):** +0.4 step height (one-block ledges without jumping) and +0.5 water movement efficiency; 25% speed penalty retained. Verified in-game.
- **Alchemist fixes:** bombs throw again (NeoOrigins projectile spawn replacing the broken KubeJS command) and the gas mask view overlay is cleared while mask protection is unchanged. Verified in-game.
- **Blackwood bookshelves (#230)** can now be crafted from blackwood planks; **Cow in a Jar (#232)** milk-jar tooltip explains the falling-anvil setup (native conversion verified by 2- and 5-block drops).
- **Iris:** one-second idle timeout to reduce buffer scans (#231).
- **Claims (#237):** waystones usable and wild Pokémon catchable inside OPAC claims (ball item/projectile + entity exceptions); chests and block break/place protection unchanged.
## [0.1.144]
- **Fix: Hydro Reanimodel datapack removed (world-load crash).** The pack from 0.1.143 referenced undefined Cobblemon ability `updraft` / move `laceration`, fatally failing datapack load. Datapack zip removed; resourcepack kept. Verified loading clean on THEWORKSTATIONTM.
- **FTB Teams ally claim access (#193/#210).** Players can opt in to full claim access for FTB Teams allies from the Teams panel footer; default stays party-only.
- **Gliders cape-slot fix (#183), recipe dedupe (#184), Discord bridge reconnect fix.**
- **Voxy:** cross-dimension rendering off by default; geometry budget + portal preference settings companion.
- **Chat bridges:** Discord <-> Steam relay, death/lifecycle/say/LOCAL mirrored to Discord, Steam tab removed from ChatPlus.
- **Entity Culling updated to 1.12.3** (kept enabled by default).
- **Angel: Bottomless Pit hunger drain removed.** Normal hunger; sugar bar retained.
- **OctoLegs:** mousewheel speed control, speed-coupled gait, auto-walk, smooth Alt-tilt; rift-proximity portal probe bounded.
- **Cobblemon Ride Expansion + CobbleMotion 1.6 sync.**

## [0.1.143]
- **Fix: client pack missing ip_aeronautics (Prism startup crash).** Two builds ran at the exact same time and raced the pakku export, dropping `ip_aeronautics` (the `immersive_portals` provider) from the client pack; mod loading then failed and the Drippy early-window crash was downstream of that. Clean serialized rebuild restores it.
- **Fix: sealed oxygenator radiation protection.** Players are shielded from NuclearCraft radiation inside sealed Create Submarine oxygenated compartments (autisnauticsrifts 1.5.31).

## [0.1.142]
- **Fix: OctoLegs underwater movement.** Buoyancy resistance, seabed grip, and drive strength fixed (walker swim fix); the fix now lives directly in the octolegs mod.
- **Sable block weight compats.** Block weight compat packs added, plus Sable: Mass View; Create industrial and weathered iron blocks tagged `sable:super_heavy`.
- Includes everything from 0.1.141 (Klaxium custom-JSON recipe, Cobblemon Otherside spawns, harness scaling, offhand thaumometer, spawn exclusion removal, bottomless pit, KANDEL WICK water breathing, train fuel, rat climb toggle, rubber recipes).

## [0.1.141]
- **Fix: Klaxium mixing recipe as custom JSON.** The `Fluid.of` attempt still failed (builder tag amounts counted as fluid inputs, 4 > 2). Rewritten as raw custom JSON (plain tags + `neoforge:single` lava), verified on THEWORKSTATIONTM and live.
- **Fix: Cobblemon spawns/fishing in the Otherside (#155).** Otherside biomes now count as overworld for Cobblemon spawns, so spawn/fishing timers work again in the skulk zone.
- **Fix: Thaumaturge harness scales to the wearer (#158).** Harness arms and clearance now scale to wearer height instead of clipping at smaller sizes.
- **Fix: thaumometer scanning from the offhand (#132).** Offhand thaumometer scans while the main hand holds an item.
- **Fix: starter spawn exclusion removed.** The spawn `safezone` exclusion near starter spawn is gone.
- **Fix: Angel bottomless pit consumption.** Applies exactly 2x exhaustion and 1.5x nutrition (keeps power on Angel).
- **Fix: KANDEL WICK disc water breathing (#174).** The disc now grants water breathing near its jukebox.
- **Fix: trains require fuel (#170).** Steam 'n' Rails gates all train fuel consumption behind `realism.realisticTrains`; the pack now requires fuel as intended.
- **Fix: rat spider climb toggle (#102).** Spider climbing for rat origin is now toggleable.
- **Fix: raw rubber recipes restored (#171).** Raw rubber and its recipes are back.

## [0.1.140]
- **Performance pack (#145 fixes).** Render-flush-guard companion (Iris clear coalesce, Sable particle fast-path, KubeJS highlight depth); KubeJS web server disabled; Voxy and ParticleRain capped; ImmPtl client chunk-map lambda allocation fixed; Curios/Xaero cache fixes. A/B at spawn: ~+27% FPS and roughly half the whole-process CPU vs stock.
- **Perf: NaturalSpawner throttling.** ServerCore spawn intervals raised from 1 tick (MONSTER 4, all other categories 20 incl. AMBIENT/AXOLOTLS/WATER/SPORE/FRIENDSANDFOES) so the spawner no longer retries every category every tick across hundreds of loaded chunks in the tall Skylands overworld; FRIENDSANDFOES_GLARES mobcap 15 → 5. NuclearCraft radiation player tick rate 5 → 20. Applies on next restart.
- **Fix: chain mold is hand-craftable.** Create Diesel Generators' chain mold was mechanical-saw only (component variant hidden from JEI lookup); added an equivalent crafting-table recipe (iron plate → mold with `mold_type=chain`).
- **Fix: @bot works in Global chat.** llmchat 1.3.1 listens at HIGHEST with `receiveCanceled=true` (survives ChTR cancellation) and its trigger now matches `!@bot` as well as `@bot`.
- **Config: Steam 'n' Rails accepts diesel/oil.** Added Create Diesel Generators and Immersive Petroleum diesel/crude oil fluids to the `c:fuel` fluid tag, which Steam 'n' Rails locomotives burn (`conventional_fuels.json`).
- **Fix: Klaxium recipe correction.** The `Fluid.of` attempt still failed (builder tag amounts counted as fluid inputs, 4 > 2). Rewritten as raw custom JSON (plain tags + `neoforge:single` lava), verified on THEWORKSTATIONTM and live. Ships next release.

## [0.1.139]
- **Fix: chat bridge marker on 0.1.138.** The shipped `kubejs/server_scripts/chatbridge.js` used `const` locals, which this KubeJS engine rejects inside the `decorateChat` handler (`redeclaration of var ...`), so no `[chat-bridge]` marker was published and player chat did not relay to the build server or Steam. Rewritten to use `var` (the live-proven form); live was hot-fixed the same way.
- **Config: Steam tab sends Global.** The shipped ChatPlus config now sets the Steam tab `autoPrefix` to `!`, so typing on the Steam tab sends Global (broadcast) and reaches Steam (and the build server) via the bridge.
- **Config:** Right Alt now cycles chat tabs (`keyCycleTabRight`), alongside Left Alt for the send channel.
- **Fix: Klaxium alloy mixing recipe.** `kubejs:klaxium_ingot_from_clay` used `Fluid.sizedIngredientOf`, which this KubeJS/Create version miscounts as 4 fluid inputs and rejects, so the recipe never registered. Rewritten as raw custom JSON (plain tags + neoforge:single lava); verified on THEWORKSTATIONTM and live (hot-applied).

- **Config: Steam 'n' Rails accepts diesel/oil.** Added Create Diesel Generators and Immersive Petroleum diesel/crude oil fluids to the `c:fuel` fluid tag, which Steam 'n' Rails locomotives burn (`conventional_fuels.json`).
- **Perf: NaturalSpawner throttling.** ServerCore spawn intervals raised from 1 tick (MONSTER 4, all other categories 20 incl. AMBIENT/AXOLOTLS/WATER/SPORE/FRIENDSANDFOES) so the spawner no longer retries every category every tick across hundreds of loaded chunks in the tall Skylands overworld; FRIENDSANDFOES_GLARES mobcap 15 → 5. NuclearCraft radiation player tick rate 5 → 20. Applies on next restart.

## [0.1.138]
- **Config:** Create `maxRopeLength` raised to 999 and `maxBlocksMoved` (maximum contraption size) raised to 20480, so taller rope pulleys/elevators and much larger moving contraptions are allowed.
- **ChatPlus fork: send-channel selector button + Left Alt.** The send channel now has a clickable `⇄ Auto/Local/Global/Team` selector to the **left of the chat input box** (coloured per channel, left-click cycles forward, right-click back) that scales with GUI scale and window size, and the cycle keybind defaults to **Left Alt** (works while chat is open, never types a character, still rebindable). `Auto` (the default) follows the viewed tab — Local tab sends Local, Global tab sends Global, Team tab sends Team, and the **All** tab sends **Global** (shown as `⇄ Auto (Global)`); explicit Local/Global/Team choices override the tab. Rebuilt `chatplus-neoforge-2.10.0.jar` and refreshed the shipped `chatplus-v2.7.0.json` defaults (`sendChannel: AUTO`, `keyCycleSendChannel: left.alt`). Verified on THEWORKSTATIONTM at GUI scale 2 and 4 (screenshots in `docs/chatplus-send-channel/`).
- **Remove the steamchatbridge mod; Steam<->MC now runs in mc-chat-bridge (script-only).** The pack no longer ships `steamchatbridge-1.1.0.jar`. Steam->MC injection moved into `tools/server/mc-chat-bridge/bridge.mjs`, which now serves `POST 127.0.0.1:25582/steam` and broadcasts `[Steam] who: msg` to both live and build (MC->Steam via KubeJS `chatbridge.js` + `mc-chat-bridge` is unchanged). Operator step on CT109: set `STEAMBRIDGE_MC_URL=http://127.0.0.1:25582/steam` in `/etc/steam-chat-bridge/env`, deploy `bridge.mjs`, and drop any leftover `steamchatbridge` jar and `minecraft-steambridge.conf` drop-in.
- **Fix: cross-server chat relay under ChTR.** ChTR (`chatter`) handles player chat server-side, cancels `ServerChatEvent`, and never writes player chat to `logs/latest.log`, so the CT109 `mc-chat-bridge` stopped relaying it. Added `kubejs/server_scripts/chatbridge.js`, which publishes `[chat-bridge] <NAME> <GLOBAL|LOCAL> <message>` from `PlayerEvents.decorateChat` (HIGHEST, runs before ChTR cancels; `PlayerEvents.chat` is LOW with `receiveCanceled=false` and is skipped under ChTR). Updated `tools/server/mc-chat-bridge/bridge.mjs` to relay only GLOBAL live<->build and skip LOCAL while preserving say->Steam and Steam->build. The bridge is hand-infra on CT109: copy `bridge.mjs` and restart only `mc-chat-bridge`, not the Minecraft server.
- **ChatPlus fork: MMO-style sending channel.** The tab you view is now independent of the channel you send to. A new keybind (`\`` by default, configurable) cycles the send channel between **Local** (plain text), **Global** (`!` prefix) and **Team** (FTB Teams), with a small `Send: <channel>` HUD indicator while chat is open. The selection is per-player and wins at send time; the old per-tab `autoPrefix` / `sendToTeam` remains as the `Auto` fallback. This lets players keep the **All** tab open (seeing everything) while sending wherever they want — the workaround for Warden/`[Server]` `/say` messages being invisible on the Global tab.
- **ChatPlus fork: Steam tab.** Added a default **Steam** tab (pattern `(?s).*\[Steam\].*`) that filters the `[Steam] ...` lines injected by `steam-chat-bridge`. **All** continues to show `[Server]`, `[Steam]` and normal chat, while the **System** tab handles join/leave/death/advancement lines.
- **Config:** the shipped `chatplus-v2.7.0.json` now carries the All / Local / Global / System / Team / Steam tabs plus the `sendChannel` / `keyCycleSendChannel` defaults.
- **Self-serve config reset:** new client command `/chatplus config reset` (alias `/cp config reset`) rebuilds this player's local ChatPlus config from the shipped defaults (All/Local/Global/System/Team/Steam tabs, `sendChannel`, keybinds) and re-saves it. It is client-only and touches no server or other player; players can run it after a pack update to reclaim the default tabs/Steam tab/send channel.
- **MC → Steam relay (reported, not changed):** the `steamchatbridge` mod hooks ChatReworked's `ServerCustomPlayerMessageManager.acceptNewMessage` (falling back to `ServerChatEvent`) and the daemon formats `chat` events as `<player> message`; Steam → MC is confirmed working, but live MC → Steam could not be confirmed in this change set.

## [0.1.137]
- **Fix: ChatPlus is client-only.** Moved the ChatPlus fork jar out of the common overrides and into the client-only overrides, and moved its client config alongside it, so the serverpack no longer ships ChatPlus (clients still get it).
- **Fix: ChatPlus fork self-disables on dedicated servers.** The fork now guards its `@Mod` construction and its client command subscriber with `Dist.CLIENT`, so a dedicated server that still has the jar in its `mods/` is a harmless no-op instead of crashing at construction (`NoClassDefFoundError: com/mojang/blaze3d/platform/InputConstants`). Verified a NeoForge 21.1.265 dedicated server boots with the jar present, while the unguarded jar reproduces the crash.

## [0.1.136]
- **Chat overhaul (ChatPlus fork + ChTR):**
  - Replaced Chat Reworked / Chat Heads with a GPL fork of **ChatPlus 2.10.0**: All / Local / Global / System / Team tabs, persistent per-tab auto-prefix (`!` sends Global, `/commands` never prefixed), and a native **FTB Teams** channel that renders `[TEAM] Player: message` exactly once (#107).
  - Added **ChTR 1.0.0** for server-side local (100-block radius) + global `!` routing, tagged so ChatPlus can filter it (#106).
  - **steam-chat-bridge 1.1.0**: MC→Steam chat works again under the new custom chat payload (#80).
  - Quark Shift Lock disabled so inventory clicks pick items up instead of quick-moving stacks (#93).
- **Cross-server switching:**
  - New `/swapserver` transfers the player between the live and build servers, and broadcasts a system message naming the destination to the server they left (#104, #118).
- **Dimensions, bosses and Cobblemon:**
  - AE2 meteorites now generate in the Dimension of Caves, so the Meteorite Compass and Certus Quartz / Processor Presses are reachable there (#81).
  - Wild Cobblemon levels scale +10 (avg, ±2) per dimension stack layer, capped at 100, with level-appropriate movesets and full HP (#84).
  - **NG+ prestige cycle** for Ender Dragon and Cataclysm Rift Bosses: a 6-hour respawn after the Dragon falls, escalating Infernal Mobs affixes / +25% HP / +15% damage per kill, multi-boss rooms every 5 kills (up to 5), and `/autisnautics_rift prestige` (#83).
- **Crashes and performance:**
  - Disabled c2me's bundled native acceleration to stop the live worldgen direct-buffer OOM (`OutOfMemoryError: Cannot reserve ... direct buffer memory`) while keeping the density-function compiler on (#114).
  - Reduced ParticleRain particle load (density 100→40, max 1500→600) to cut spawn/wet-biome client lag while keeping rain visible (#119).
  - Iris shader portal-depth fix for horizontal dimstack portals (#82), reverted after live testing showed it was not the cause (#85).
  - ServerCore entity tuning: villager lobotomization enabled (#105).
- **Recipes, progression and quests:**
  - Removed the custom CABIN `dust_process` ore line (~80 over-yield recipes) so the mods' own processing applies; reconciled ore-processing primers, and added the 3-tier Thaumaturge harness line to the Thaumaturge primer (#115, #116).
  - Restored the `supplementaries:sus_sand` recipe; Polymorph now presents the sandpaper/suspicious-sand chooser (#113).
  - Sky Stone from obsidian + Certus Quartz (#94); Neodymium ingots now yield 4 per craft (#86).
  - Fixed a wood dupe (Utilitarian log→slab recipes made Quark map slabs back to logs) and removed the ore/crushed/grit→nugget conversions; fixed the redstone crusher exploit and the "Gold Hand" brass-hand name (#109, #117).
- **Fixes:**
  - `/report` bug batch: redstone exploit, sandpaper collision, nugget recipes, Create Ponder CABIN scene, and Squirtle ocean spawns (#109).
  - Near-spawn breeding no longer cancels bred babies; Blobbians can no longer withdraw XP from the Experience Hatch (#117).
  - Modern Foundry Traveler's Vest no longer blocks empty-hand block use (Create Depot/Toolbox) (#91).
  - **llmchat 1.3.0**: per-report consent before sharing diagnostic files, with private bounded storage; reports still work for players without the mod or who decline (#122).
- **Tooling/docs:** inert superflat test-world Paxi datapack under `tools/superflat/` for dedicated test servers; never loaded on live (#100).

## [0.1.135]
- **Server performance (`autisnauticsrifts` `1.5.25`):**
  - RiftPostgenCarver exit-band retirement now clears its saved marker and stops the Deep Sea "exit band still blocked" WARN spam; spawn-animation `/data` entity-Pos fast-path; entity-tick and spawn optimizations; ServerCore / Alex's Caves config tuning.
- **Origins fixes:**
  - Origin starting items are now granted exactly once across relog, server restart and pack update (dropped the `entity_action_lost` tag reset in the `starting_*` powers; #53).
  - XP orbs no longer follow Blobbian players forever; loose orbs retarget to a nearby non-Blobbian or clear their target (#54).
  - Rat origin is immune to fall damage via new `autisorigins:lightweight`; Rat size/balance and Bite-Sized / Cheesed tweaks (#55).
- **Harness, rails and mounts:**
  - Sneak-related actions work while harness-climbing (`ClimbMotionPreserveSneakMixin`; #56).
  - Create cart assembler can be placed on Everything-Is-Copper copper rails (`CreateCartAssemblerCopperRailMixin`; #59).
  - Galarian Ponyta is rideable (#57); harness portals `1.3.3`.
- **Prism client:** ships the Prism-recommended G1GC JVM arguments by default (G1, 20% young-gen floor, 20% reserve, 50 ms pause target, 32M regions), plus a CI check that the Prism zip carries them.
- **Chat Reworked `1.3.6`:** added, reworked in-game chat.
- **Tools/docs:** pure-Python Spark bytebin inspector (`tools/spark_inspect.py`); PR workflow documented in `GEMINI.md`.

## [0.1.134]
- **3-tier Thaumaturge harness line (`adventurersharnessportals` `1.3.2`):**
  - Added `Greatwood Thaumaturge's Harness` (Tier 1 starter: 3 arms, 5x5 selection, 4 reach; Arcane Workbench recipe), `Thaumaturge's Harness` (Tier 2 standard: Diamond tier, Thaumostatic astrolabe 3D model; Infusion Altar recipe), and `Thaumaturge's Warrior Harness` (Tier 3 combat: Void Robe base, 9 armor, 3.0 toughness, 0.1 knockback resistance, 25 enchantability, 5% Vis discount, Void self-repair, -15% magic/fire ward; Infusion Altar recipe).
  - Added scoped energy/fire Vis crystal fuel support (`ignis`/`lux` 800, `praecantatio` 1200, `potentia` 1600, `auram` 2400) isolated to the Thaumaturge-line harnesses.
- **Keep Inventory Penalty (`3.0.0`) & death rules:**
  - Added `Keep Inventory Penalty` (`3.0.0`), defaulted `keepInventory=true` on world load (`kubejs/server_scripts/gamerules.js`), and added `kubejs/server_scripts/keep_inventory_penalty.js` to enforce `penaltyPercentage=1.0` with a full 100% XP wipe (levels, partial bar progress, and total XP) on death.
- **Create Ponder + `ip_aeronautics` belt crash fix (`#44`, `autisnauticsrifts` `1.5.21`):**
  - Added `IpMcHelperEntityGetterGuardMixin` to guard `McHelper.traverseEntities` against synthetic `Level` entity getters (such as Create Ponder's `DummyLevelEntityGetter`), preventing the `ClassCastException` crash when a Ponder scene ticks a belt to its end.
- **Modern Foundry, Cobblemon toast & Rift carver fixes (`autisnauticsrifts` `1.5.20`):**
  - Added `ModernFoundryLazyResultNullMixin` to guard Modern Foundry's `LazyResultContainer` against `null` recipe results during JEI transfers or table ticks.
  - Fixed `kubejs/server_scripts/cobblemon_no_starter_toast.js` to pass `player.getUUID()` to `getGenericData`, avoiding overload errors when suppressing starter/party toasts.
  - Fixed `RiftPostgenCarver` in Deep Sea to accept water-fluid blocks as resolved water and retire blocked exit bands after 4 verification retries instead of looping forever.
- **Voxy direct patch (`voxy-0.2.17-alpha-sodium08-portal-lods-ipa11l`, `autisnauticsrifts` `1.5.18`):**
  - Patched Voxy directly (replacing `ipa11k`) for disabled-client spam, terrain sync opt-out, `NodeManager` warning spam, removed-mod missing block states, and server idle-world stalls, removing the temporary Voxy mixins from `autisnauticsrifts`.
- **Backpack crafting upgrade crashes (`autisnauticsrifts` `1.5.15`):** Sophisticated Core's crafting upgrade could throw a `NullPointerException` in two places, both from a `null` crafting result:
  - `ResultContainerNullStackMixin` turns a `null` stack into `ItemStack.EMPTY` in `ResultContainer.setItem` before Truly Modular (Miapi) sees it. Miapi's `VisualModularItem.isVisualModularItem` threw every tick, which Neruina handled by kicking the player.
  - `SophisticatedCraftingNullResultMixin` treats a `null` from `CraftingRecipe.assemble` as empty inside `CraftingUpgradeContainer.updateCraftingResult`. Before this, a backpack whose saved crafting grid matched a recipe that assembled to `null` could not be opened at all (`BackpackOpenPayload` failed on `itemStack.copy()` every time).
- **EMI + crash on KubeJS harness upgrade recipes (`autisnauticsrifts` `1.5.17`):** The copper-to-iron (and the other) Adventurer's Harness upgrade recipes use KubeJS `.modifyResult`, which asks a server script for the result and casts it to `ItemStack`. On the client there are no server scripts, so `assemble()` returned `null`, and Modern Foundry's Crafting Station crashed the client with `Result cannot be null` while rendering its result slot (`LazyResultContainer.getResult`). `KubeJsModifyResultNullMixin` falls back to the recipe's plain result item when that happens. Reproduced and verified on `THEWORKSTATIONTM`: the client's `assemble()` of `kubejs:harness_upgrade_copper_to_iron` returned `NULL` before and `1 adventurers_harness:iron_harness` after.
- **Dev bridge:** added an `assembleRecipe` command (client and server) that builds a shaped recipe's grid and calls `assemble()` on that side.
- **Ticking-player kick from Miapi's Teleport Block effect (`autisnauticsrifts` `1.5.19`):** Truly Modular (Miapi) 2.4.4 hooks `LivingEntity.randomTeleport(DDDZ)` at `HEAD` to block teleports while the entity has its Teleport Block effect (`Spatial Interdiction`), but its `@Inject` is not cancellable, so `setReturnValue` threw `CancellationException: The call randomTeleport is not cancellable`. Anything that teleported an affected player (The Beyond's `Unstable` effect on hurt, for example) threw in the player tick, and Neruina kicked them with "ticking exception on your player". `MiapiTeleportBlockGuardMixin` applies the same check first and cancels properly. Reproduced and verified on `THEWORKSTATIONTM` with Teleport Block + Unstable + Wither: kicked before the fix, no exception after.
- **Accessories Pocket slot removed:** `config/accessories_compat.json5` `addPocketSlot` is `false` again (it was switched on in `711511f9` with no stated reason and nothing references the slot).
- **Cobblemon Battle Extras:** `Open Battle Logs` is unbound by default (it clashed with Sophisticated Backpacks on `B`).
- **Default brightness:** new installs start on Moody via a minimal `config/defaultoptions/options.txt`.
- **CI (`build-release.yml`):** info/build/release jobs run on the self-hosted runner when `AUTIS_RUNNER` is set (PRs remain on `ubuntu-latest`).

## [0.1.133]
- **Hotfix (`kubejs/server_scripts/universal_tome.js`):**
  - Fixed `TypeError: Cannot call property level` in `PlayerTickPre` (`player.level.isClientSide()` instead of `player.level().isClientSide()`) that caused Neruina to kick players for a `Ticking player` exception.
- **Server tick lag:**
  - Added `AI Improvements: Performance Tuning` (`0.5.3`, server) to cut vanilla mob AI cost.
  - `config/nuclearcraftneohaul-common.toml`: `radiation_level_chunks_per_tick` `5` -> `2` (radiation update was ~12% of the server tick).
  - `config/cobblemon/main.json`: `ticksBetweenSpawnAttempts` `20` -> `40` and `maximumSpawnsPerPass` `4` -> `2` to reduce loaded Pokemon.
- **Pokemon battle speed doubled:** Added `Cobblemon Battle Extras` (`1.13.47`, both sides) and set `battleSpeedMultiplier` to `2.0` in `config/cobblemon-battle-extras-server.json` (shortens each battle wait to half).
- **New mods:** Added `Neo Vitae` (`neovitae`), `Roots 4` (`roots`) and `SlashBlade: Resharped` (`slashblade-resharped`), each with a quest primer chapter (`primer_neovitae`, `primer_roots`, `primer_slashblade`) and an entry in the dimension progression chapter.
- **Neo Vitae Nether gate (`kubejs/server_scripts/recipes/autis_dimension_gates.js`):** `neovitae:ara_vitae` now uses a Nether-gated recipe (Nether bricks, blaze rod, furnace, gold).
- **Keybindings:** Added default `NONE` bindings for the Roots keys in `config/defaultoptions/keybindings.txt`.
- **Updater source (`tools/autis-updater`):** `Updater.java` now streams the pack download with live speed, ETA and phase status instead of sitting at 0%, and `UPDATER_VERSION` is `6`. The source and manifest are updated, but the bundled `autis/updater.jar` has not been rebuilt in this release.

## [0.1.132]
- **Aeronautics / Sable physics explosion guard (`autisnauticsrifts` `1.5.13`):**
  - Added `SablePhysicsGuardMixin` targeting `SubLevelPhysicsSystem.updatePose` to reject non-finite (`NaN`/`Infinity`) poses, out-of-bounds coordinates, or extreme single-tick jumps (>256 blocks), zeroing velocity and invoking `recoverSubLevel()` at the ship's last valid pose instead of launching ships and riders into the void.
  - Increased `sub_level_substeps_per_tick` from `2` to `4` in `config/sable-server.toml` to improve rotary constraint stability (rudders, bearings, propellers).

## [0.1.131]
- **Client performance optimizations (`#52`, `autisnauticsrifts` `1.5.12` + KubeJS):**
  - **ParticleRain (`ParticleRainBiomeCacheMixin`):** Added a zero-allocation, per-tick 64-entry biome quart cache around `ClientLevel.getBiome` in `ParticleSpawner.tickBlockFX()` to eliminate 8–10x redundant `PalettedContainer` lookups per random block tick.
  - **Gliders (`GliderUpdraftCacheMixin`):** Fast-rejects non-updraft blocks and grounded players in `ClientUtil.updraftParticles()` before invoking `GliderUtil.isGlidingWithActiveGlider()` (Curios/Accessories capability rebuilds).
  - **Create / PowerGrid (`GogglesCacheMixin`):** Caches `GogglesItem.isWearingGoggles(player)` for the local player per client tick so `ip_aeronautics` remote ship world ticks don't repeatedly rebuild Curios/Accessories capabilities.
  - **Levitite (`LevititeItemEntityMixin`):** Moved the client-side `aeronautics:levitating` strip from KubeJS's per-entity `EntityTickEvent.Pre` Rhino hook (`kubejs/startup_scripts/autisnautics_levitite.js`) into a native Java `ItemEntity.tick` mixin.
  - **Universal Tome (`kubejs/server_scripts/universal_tome.js`):** Guarded `PlayerTickPre` to server-side only and throttled inventory/ender-chest scans to once every 40 ticks.

## [0.1.130]
- **Voxy cache crash fix (`autisnauticsrifts` `1.5.11`):**
  - Added `VoxyMissingBlockStateMixin` to guard `Mapper$StateEntry.deserialize` against `IllegalArgumentException` from `DataFixers` when deserializing cached block states from removed mods (such as `cobgyms`), allowing Voxy to fall back cleanly to `minecraft:air` instead of crashing on world join.

## [0.1.129]
- **AutisOrigins fixes (`#33`–`#40`, `#45`–`#47`, `#49`):**
  - **Blobbian (`#49`):** Restricted XP gain to crunchy XP snacks and XP drinks (`create:experience_nugget`, `super_experience_nugget`, `experience_cake`/`slice`, `minecraft:experience_bottle`, `ars_nouveau:experience_gem`/`greater_experience_gem`); blocked loose XP orbs, direct XP, and level grants while preserving XP spending.
  - **Rat (`#47`):** Shrunk `bite-sized` to `0.25x` (`-0.75` `generic.scale`, Inchling size) with a one-time legacy Pehkui scale reset.
  - **Alchemist (`#38`):** Added `createbigcannons:gas_mask` to starting gear.
  - **Khajiit (`#39`):** Moved super jump pounce to Skill 2 (`F7`), keeping Night Vision on Skill 1.
  - **Cactoid (`#40`, `#46`):** Blocked Hunger from eating Rotten Flesh and added thorn immunities for `ars_nouveau:sourceberry_bush`, `undergarden:blisterberry_bush`, and `yungscavebiomes:prickly_vines`.
  - **General Origins (`#36`, `#45`):** Auto-strip orphaned pre-`0.1.127` `*_key0` attribute modifiers and guarded all 12 `starting_*` powers with scoreboard tags to prevent login item dupes.
- **Overworld & Infernal Cross Ore Gen + Retrogen:**
  - Re-enabled Overworld **Lead** (`lead_galena_1..5` + B2 Lead calderas) and **Tin** (`tin_cassiterite_1..5`), boosted sky-island **Lead**, **Gold**, and **Silver** (paired with Lead on B3/B4), and added per-chunk NBT-tracked Overworld retrogen (`kubejs/server_scripts/ore_retrogen.js`) invoking the native `PlacedFeature`s.
  - Fixed a `minecraft:no_op` override that prevented all 7 NuclearCraft ores from spawning in **Infernal Cross**, and added `regions_unexplored:scorching_caves` & `alexscaves:forlorn_hollows` to `#autisnautics:infernalcross_biomes`.
- **Recipes, Harness & Visuals (`#35`, `#43`, `#50`, `#51`):**
  - **Charcoal (`#35`):** Removed `chisel:charcoal/raw` 9x charcoal craft so 9x charcoal crafts `quark:charcoal_block`, and added `quark:charcoal_block` to `#chisel:carving/charcoal`.
  - **Pre-Nether Brass:** Added unheated Create Mechanical Mixer molten brass recipe for Modern Foundry and Melter+Mixer tips in Brass quests.
  - **Harness (`#43`):** Cancelled PassableFoliage leaf fall damage while Harness Climbing Mode is active, and added Harness upgrades.
  - **Wheat Flour (`#51`):** Unified `create:wheat_flour` and Engineer's Delight `tmted:wheat_flour` via `#c:flours` / `#c:flours/wheat` across crafting, bottling, and fermenter recipes.
  - **Amethyst Block (`#50`):** Disabled GEO emissive ore glow on `minecraft:amethyst_block` (`config/geo_mod/geo_mod.json`).
- **Mods, Configs & Testing:**
  - Added `Thaumic Aeronautics 1.0.3`, removed `CobGyms`, patched `universal_tome` & `elytraslot` Soul Elytra cooldown, shipped default PTT Voice Chat config & `Ctrl+F` Regex Search, and added automated live testing harness (`testing/test-origins.py`).

## [0.1.128]
- **Steam Chat <-> Minecraft bridge (server-side, CT109):**
  - Added server-side NeoForge 1.21.1 companion mod (`companion-mods/steam-chat-bridge`, dormant unless `STEAMBRIDGE_TOKEN` is set; clients install nothing) forwarding chat, join/leave, death, and status events over loopback HTTP, plus `/steambridge status`.
  - Added CT109 Node.js Steam Chat daemon (`tools/server/steam-chat-bridge`, `steam-user` v5 `SteamChatRoomClient` + `steam-session` refresh tokens, burst coalescing, `!players` command), systemd units, and setup docs (`docs/steam-chat-bridge.md`).

## [0.1.127]
- **AutisOrigins pass, FluidLimiter tuning, and Voxy thread auto-sizing:**
  - **Rat (`bite-sized`, `cheesed_to_meet_you`):** Replaced broken Pehkui commands with `minecraft:generic.scale` (`-0.45`, ~1 block tall), replaced `alexscaves:sugar_rush` with Speed II + Haste II, and updated `forge:cheese` to `c:foods/cheese`.
  - **Cactoid (`thorns`):** Added `neoorigins:invulnerability` for `minecraft:cactus`, `minecraft:sweet_berry_bush`, and `minecraft:thorns`.
  - **Khajiit (`sprint_jump`, `moon_sugar`, `eye_of_night`):** Added `+0.25` base jump + `+0.85` sprint pounce, replaced `alexscaves:sugar_rush` (shader) with Speed III + Haste II, and switched `eye_of_night` to toggleable `neoorigins:persistent_effect` night vision.
  - **General Origins fixes:** Switched `miniature`, `ether__dwarfism`, and `ether__gigantism` from Pehkui to `minecraft:generic.scale`; changed `@p` to `@s` in all 13 `starting_*.json` powers; fixed `_autisoriginsKube.js` to read `neoorigins:origin` (with `origins:origin` fallback).
  - **FluidLimiter (`config/fluidlimiter-server.toml`):** Increased `budgetMs` (`2.0` -> `8.0`), `waterTicksPerTick` (`512` -> `2048`), and `lavaTicksPerTick`/`otherFluidTicksPerTick` (`128` -> `256`) so high-backlog worlds don't stall water flow.
  - **Voxy (`config/voxy-config.json`):** Removed hardcoded `service_threads: 5` so Voxy auto-sizes threads per CPU core count and remains configurable in-game.

## [0.1.126]
- **Fixed Corpse & death crash in soulbound harness script (`kubejs/server_scripts/soulbound.js`):** Replaced `entity.level()` with the KubeJS `entity.level` property (fixing `TypeError: Cannot call property level... It is not a function` that aborted `LivingDeathEvent` before Corpse could spawn), switched to `persistentData` / `level.registryAccess()`, and added `try/catch` guards on all handlers.

## [0.1.125]
- **Fixed narrator TTS initialization dialog (`narratorkill` `1.0.0`):** Cancelled `GameNarrator.checkStatus(boolean)` in `GameNarratorMixin` so players without system speech synthesis no longer see the `"Failed to initialize text-to-speech library"` dialog on startup or accessibility checks.
- **Skip incomplete GitHub releases in auto-updater (`autis-updater` v5 & `autis_updater_setup` `1.0.2`):** Verified the target release asset (`client.zip` or `prism.zip` fallback) returns HTTP 2xx with `Content-Length > 0` before prompting or downloading, preventing updates against partially uploaded releases (`skipped-incomplete-release`).

## [0.1.124]
- **Welcome quest dynamic keybinds & harness mobility guide:** Updated the `Welcome` chapter to use live Minecraft `{"keybind":...}` JSON components so displayed controls automatically follow each player's bindings, and added a starter mobility guide for the soulbound Copper Adventurer's Harness (equip in Body slot, radial menu for Climbing/Fuel/Backtank, Grapple).
- **Suppressed Cobblemon first-join notifications:** Added `kubejs/server_scripts/cobblemon_no_starter_toast.js` and tracked `config/toastcontrol-client.toml` blocking `CobblemonToast` so new players don't get the first-join starter/party tutorial popups (starter selection remains available anytime via `Right Arrow` or `~` → Cobblemon).
- **CI cleanup:** Removed leftover dead MultiMC workflow steps and release-note mention.

## [0.1.123]
- **Starting gear:** Added a Sophisticated Backpack (`sophisticatedbackpacks:backpack`) to new-player starting items (`kubejs/server_scripts/startingitems.js`).
- **Introductory quests rework:** Removed the unfinished `Tutorial` group (`Basic Info` and `Starting Gear`) and replaced the CABIN-derived `Welcome` chapter with a 7-node hub-and-branch intro written for Autisnautics 1.21 (covering Starting Gear, Controls & `~` EZ Actions radial menu, Origins & Stacked Dimensions, Tech/Vehicles/Storage, Magic/Combat/Exploration, and Server/Multiplayer tools).
- **Silenced Create Deep Seas update popup:** Tracked `config/create_submarine-client.toml` (`disableStartupScreens = true`) in git so players no longer get the Deep Seas startup/update screen.
- **Version config sync (`bcc-common.toml`):** Updated `config/bcc-common.toml` to `0.1.123` and wired `build-release.yml` to stamp `modpackVersion` automatically on every build.

## [0.1.122]
- **Default keybinds cleanup & conflict resolution:**
  - Moved Adventurer's Harness radial menu back to its default `X`, and moved Ars Nouveau previous/next spell slot to `,` / `.` (`<` / `>`).
  - Unbound `accessories.key.open_accessories_screen` (accessible via inventory UI and radial menu) and `key.geo_mod.open_config`.
  - Resolved all unmanaged keybind conflicts for newly-added mods (`L_Ender's Cataclysm` on `F8`/`F9`/`Home`/`End`, `Fight or Flight` start battle on `Z`, `Thaumaturge` hover/focus/misc on `H`/`'`/`\`, `Walker Swim Fix` on `Insert`, `LittleTiles` on Numpad `0–9`, keeping `GuideME` GUI-only on `G` and `Walker Pistons` on `Page Up`/`Page Down`).
  - Synced Raw's Visual Keybinder preset (`Autisnautics Default`) 1:1 with `config/defaultoptions/keybindings.txt` and removed stale entries from removed mods.
- **EZ Actions radial menu (`~` / `` ` ``):**
  - Bound EZ Actions radial menu to `` ` `` (`~`) and populated `config/ezactions/menu.json` with quick access to Backpack, Quests (`K`), Accessories, Harness Menu, World Map, Waypoints, Cobblemon Summary, and a **More…** submenu (Thaumonomicon, New Waypoint, Voice Chat, Sound Muffler, Origin Info, Keybinds).

## [0.1.121]
- **Removed Crash Assistant:** Removed `crash-assistant` from the modpack.
- **Auto-updater Cancel on failure (`autis-updater` v4):** Added a **Cancel** button alongside **Launch anyway** when an update or GitHub check fails (pre-launch and agent modes), allowing players to abort launching Minecraft instead of starting with a mismatched pack.
- **Primer quest advancements:** Converted 132 primer quests across 19 chapters to track real mod advancements, and defaulted the `announceAdvancements` gamerule to `false` on world load.
- **Release pipeline reliability:** Prevented pushes to `main` from cancelling in-flight GitHub release uploads and switched release publishing to draft-then-publish so `/releases/latest` never exposes partial assets.
## [0.1.120]
- **Copper Harness fuel/Backtank menu access (`adventurersharnessportals` `1.3.1`):**
  - Enabled opening the Copper Harness inventory (and exposed `Inventory` in its radial menu), while disabling all non-Fuel/non-Tank slots (`TOOL`, `BLOCKS`, `UTILITY`) so players can retrieve fuel and Backtanks without getting full harness storage.

## [0.1.119]
- **Enabled Ocean Monuments, Ocean Ruins, and Shipwrecks in Deep Sea (`autisnauticsrifts` `1.5.9`):**
  - Added `DeepSeaOceanMonumentMixin` and `DeepSeaShipwreckMixin` so vanilla Ocean Monuments and underwater Shipwrecks generate in `oceanworld:deepsea` (`seaLevel > 128`) even near `alexscaves:abyssal_chasm`, leaving Overworld untouched.
  - Added `alexscaves:abyssal_chasm` to `#minecraft:has_structure/ocean_ruin_cold` so Ocean Ruins also spawn across `oceanworld:deepsea`.

## [0.1.118]
- **Updated Rift Compass recipe (`autisnauticsrifts` `1.5.8`):**
  - Changed `autisnautics_rifts:rift_compass` crafting recipe to 1 Compass, 4 Diamonds, and 4 Lapis Lazuli (`DLD / LCL / DLD`).

## [0.1.117]
- **10x Let It Walk walker block limits & 256k Simulated structure limit (`walkerswimfix` `1.3.4`):**
  - Added `BuiltLegAssemblerMixin` in `walkerswimfix` (`1.3.4`) and `[assembly]` config options in `config/walkerswimfix-common.toml` raising Let It Walk's walker hull limit from `4096` to `40960` blocks and leg-segment limit from `512` to `5120` blocks.
  - Doubled `maxBlocksMoved` in `config/simulated-server.toml` from `128000` to `256000` blocks for Create Aeronautics / Simulated structures.

## [0.1.116]
- **Disabled Infernal Mobs in the Overworld (`autisnauticsrifts` `1.5.7`):**
  - Updated `InfernalMobsScalingMixin` so `minecraft:overworld` (depth `0`) never spawns Infernal Mobs, reserving them for deeper dimensions in the stack (`1+`).

## [0.1.115]
- **Added AtomicStryker's Infernal Mobs (`1.21.1.3NF`) with depth scaling (`autisnauticsrifts` `1.5.6`):**
  - Added `atomicstrykers-infernal-mobs` (`infernalmobs-1.21.1.3NF.jar`, CurseForge `227875`, `side: BOTH`) to `pakku-lock.json`.
  - Added `InfernalMobsScalingMixin` + `RiftDimensionDepth` in `autisnautics-rifts` so Elite, Ultra, and Infernal spawn chances ramp up smoothly with dimension stack depth (from Overworld depth `0` down to Molten Depths/The End depth `8–9`), while excluding Cataclysm rift bosses and Cobblemon.
  - Added a duplicate-boss guard in `RiftBossPlugs.onEntityJoinLevel` so at most one rift boss can spawn per rift.

## [0.1.114]
- **Eliminated duplicate boss plugs & main-thread chunk-gen stalls (`autisnauticsrifts` `1.5.5`):**
  - Added 128-block proximity deduplication in `RiftSealSavedData` and `RiftBossPlugs` so slight `RiftLocator` jitter never places overlapping Cataclysm structures on the same rift (which caused fluid neighbor cascades and `ServerWatchdog` hangs).
  - Made `PlaceJob` non-blocking: skips chunks that don't intersect any `StructurePiece`, never synchronously generates unloaded chunks on the main thread (letting C2ME/vanilla generate them asynchronously), and places at most 1 already-loaded chunk every 2 ticks.

## [0.1.113]
- **Slow Falling protection on rift boss defeat (`autisnauticsrifts` `1.5.4`):**
  - Grants 60s of max-amplifier Slow Falling (`minecraft:slow_falling`) to all nearby players when any rift-plug Cataclysm boss dies so players don't die from falling through the opened rift.

## [0.1.112]
- **Cylindrical rift clear, itemless altar summoning, & party-wipe reset (`autisnauticsrifts` `1.5.3`):**
  - Updated `RiftBossPlugs.ClearJob` to carve only the standard circular rift cylinder (`RiftLocator.isRiftColumn`) instead of a square bounding box.
  - Added itemless right-click summoning/awakening for sealed rift bosses (Leviathan `altar_of_abyss`, Ignis `altar_of_fire`, Harbinger, and Ancient Remnant).
  - Added party-wipe reset tracking: if all living challengers near an active rift boss fall for 5 seconds, altar-summoned bosses despawn with their altar restored, and dormant/pre-spawned bosses reset to full health at their arena.

## [0.1.111]
- **Submerged Deep Sea boss plugs & fast full-clear (`autisnauticsrifts` `1.5.2`):**
  - Added automatic water submersion and waterlogging inside water-filled (`oceanworld:deepsea`) boss plug structures so `cataclysm:sunken_city` has no surrounding air box.
  - Rewrote `RiftBossPlugs.ClearJob` to use chunk-by-chunk direct `LevelChunkSection` writes + block-entity cleanup + chunk packet resends so defeating a boss clears the entire structure and full rift disc in ~2–3 seconds.
  - Added block-entity cleanup in `RiftPostgenCarver.carveChunkImmediately`.

## [0.1.110]
- **Fixed server freeze when placing large Cataclysm boss rift plugs (`autisnauticsrifts` `1.5.1`):**
  - Time-sliced `RiftBossPlugs` structure placement chunk-by-chunk across server ticks (5ms/tick budget) instead of generating/placing ~170 chunks in a single tick, and prevented `RiftPostgenCarver` from carving above the bedrock seal on sealed rifts.

## [0.1.109]
- **Cataclysm Boss Rift Plugs (`autisnauticsrifts` `1.5.0`):**
  - Added toggleable, Cataclysm-aware boss plugs (`[boss_plugs] cataclysmBossPlugs = true`) for floor rifts `1_2` through `7_8` (Deep Sea down to The Nether: The Leviathan, The Harbinger, Ender Guardian, Maledictus, Ancient Remnant, Netherite Monstrosity, and Ignis; Overworld `0_1` and Molten Depths `8_9` remain unplugged).
  - Defeating the mapped Cataclysm boss near its sealed rift unseals it and clears the entire structure and full rift disc back to the rift's natural fill.
  - Emptied random worldgen tags for those 7 structures in `Autisnautics Progression` so they generate exclusively as rift plugs.
- **Patched Dimension Ore-Gating Leaks (`Autisnautics Progression`):**
  - Disabled Overworld `autisnautics:ore/lead_galena_1..5`, `autisnautics:aquamarine_ocean_floor`, `immersiveengineering:lead`, `immersiveengineering:uranium`, `stellaris:add_overworld_ores`, and removed `_tin_`, `_lead_`, and `_uranium_` features from Overworld `autisnautics:molten_calderas`.
  - Removed vanilla Overworld cave biomes from `infinite_abyss_biomes` and Cave Dimension biomes from `infernalcross_biomes`.

## [0.1.108]
- **Added Copper Adventurer's Harness & set as starter harness (`adventurers_harness_portals` `1.3.0`):**
  - Added `adventurers_harness_portals:copper_harness` with 2 upper copper limbs, climbing and grapple only (no inventory, combat, mining, building, or utility modes), fueled by furnace fuel or a Create Backtank (bundle-style right-click).
  - Updated `kubejs/server_scripts/startingitems.js` to grant `adventurers_harness_portals:copper_harness` instead of `adventurers_harness:iron_harness`.
- **Removed FTB Ultimine & Create Ultimine:**
  - Removed `ftb-ultimine-forge` and `create-ultimine` from `pakku-lock.json` and deleted `config/ftbultimine-server.snbt`, `config/createultimine-server.snbt`, `config/attributefix/ftbultimine/`, Ultimine keybinds in `config/defaultoptions/keybindings.txt`, and Ultimine quest descriptions.
  - Set `enableUltimineCompat = false` in `config/chisel-common.toml`.

## [0.1.107]
- **Added Create Aeronautics: Gadgets & Gizmos (`2.1.3`):**
  - Added `create-aeronautics-gadgets-and-gizmos` (`gadgets-and-gizmos-bundled-2.1.3.jar`, Modrinth `Sza3GgEL`, `side: BOTH`) to `pakku-lock.json`.

## [0.1.106]
- **Re-enabled Biodiesel as a valid Diesel/Oil Engine fuel:**
  - Updated `config/paxi/datapacks/Autisnautics2/data/createdieselgenerators/createdieselgenerators/fuel_type/biodiesel.json` from `"#c:no_op"` to `"#c:biodiesel"` so both Create Diesel Generators and Immersive Engineering biodiesel work in Compact, Modular, and Huge Oil/Diesel Engines.

## [0.1.105]
- **Fixed floating Backtank model on harnesses (`adventurers_harness_portals` `1.2.2`):**
  - Added client-side `BacktankOnHarnessMixin` targeting `com.kompot.createharness.client.BacktankOnHarness#render` to cancel the `+0.25F` Z offset (and lift `0.0625F`), attaching the Backtank flush against the harness/player's back.

## [0.1.104]
- **Allowed all harnesses to be fueled via Create Backtank (`adventurers_harness_portals` `1.2.1`):**
  - Added `BacktankTankMixin` targeting `com.kompot.createharness.BacktankTank#hasSlot` so every Adventurer's Harness tier and variant (including Leather, Iron, Gold, Diamond, and Diamond Warrior) has the Backtank tank slot enabled instead of only Andesite/Brass and Netherite harnesses.

## [0.1.103]
- **Added Steam 'n' Rails Neoforge (`0.3.0-beta.2+neoforge-mc1.21.1`):**
  - Added `create-steam-n-rails-1.21.1` (`railways-0.3.0-beta.2+neoforge-mc1.21.1.jar`, unofficial 1.21.1 NeoForge port) to `pakku.json` and `pakku-lock.json` (`side: BOTH`).

## [0.1.102]
- **Swapped `7_8` rift fill between Nether floor and Molten Depths ceiling (`autisnauticsrifts` `1.4.6`):**
  - Changed `minecraft:the_nether` floor rift (`7_8`) from `LAVA` to `AIR` and `autisnautics:molten_depths` ceiling rift (`7_8`) from `AIR` to `LAVA` in `config/autisnautics_rifts_stack.json` and `RiftBoundary.java`.

## [0.1.101]
- **Tuned Molten Sea underwater/sealed-hull fog to match Deepsea's thick visibility curve in deep red (`moltensea` `1.0.6`):**
  - Changed fog color to deep molten red `(0.45, 0.04, 0.01)` and tightened distances to `4.0..20.0` inside sealed Create Deep Seas hulls (keeping the cockpit clear while matching Deepsea's ~20-block exterior visibility limit) and `-8.0..6.0` (`-4.0..10.0` with Fire Resistance) when diving unsealed.

## [0.1.100]
- **Added exterior molten-sea fog for sealed Create Deep Seas hulls (`moltensea` `1.0.5`, `companion-mods/molten-sea/`):**
  - Updated `MoltenSeaClient` so that when inside a submerged, sealed Create Deep Seas vessel in `autisnautics:molten_sea`, the interior remains clear (`near = 8.0`) while exterior molten-lava fog (`(0.6, 0.1, 0.0)`) ramps in from `8.0` to `32.0` blocks instead of staying completely clear out to `96.0`.

## [0.1.99]
- **Added lava-like underwater fog for submerged Molten Sea fluids (`moltensea` `1.0.4`, `companion-mods/molten-sea/`):**
  - Updated `MoltenSeaClient` (`ViewportEvent.RenderFog` and `ViewportEvent.ComputeFogColor`) so diving unsealed into `autisnautics:molten_sea` molten metals applies vanilla lava fog color `(0.6, 0.1, 0.0)` and lava fog distances (`0.25..1.0` normally, `0.0..5.0` with Fire Resistance, half render distance in Spectator), while keeping the 96-block clear view when inside a sealed Create Deep Seas hull.

## [0.1.98]
- **Fixed remaining viewing-angle Ambersol light-ray pop-off (`portalrenderguard` `1.0.3`, `companion-mods/portal-render-guard/`):**
  - Added `AmbersolBlockEntityMixin` to expand `AmbersolBlockEntity.getRenderBoundingBox()` from 9×9×9 (`-4..+5`) to `-14..+15` to cover the full ~12-block light-ray radius.
  - Added `shouldRenderOffScreen` override in `AmbersolBlockRendererMixin` so Sodium does not occlusion/section-cull Ambersol rays when the block's chunk section leaves the frustum or sits behind a ledge while its rays are still visible.

## [0.1.97]
- **Fixed Alex's Caves Ambersol light-ray flickering (`portalrenderguard` `1.0.2`, `companion-mods/portal-render-guard/`):**
  - Added `AmbersolBlockRendererMixin` (gated on `alexscaves`) to skip `AmbersolBlockRenderer.render` and `AmbersolBlockRenderer.renderEntireBatch` when `PortalRendering.isRendering()` is true, preventing nested Immersive Portals passes from clearing `AmbersolBlockRenderer.allOnScreen` before the primary world's `AFTER_TRANSLUCENT_BLOCKS` stage runs, and explicitly flushes `ACRenderTypes.getAmbersolShine()` at the end of `renderEntireBatch`.

## [0.1.96]
- **Increased `oceanworld:deepsea` floor rift carve height by 10 blocks (`hi: 36` -> `hi: 46`):**
  - Updated `config/autisnautics_rifts_stack.json` and `autisnauticsrifts` (`1.4.4` -> `1.4.5`, `RiftBoundary.java`) so the Deepsea floor rift (`1_2` boundary to Dimension of Caves) now carves from `y = -64` up to `y = 46`.

## [0.1.95]
- **Updated `walkerswimfix` to `1.3.2` (`walkerswimfix-1.3.2.jar`, `companion-mods/walker-swim-fix/`):**
  - **Jointed group handoff in `IPStraddleControllerMixin`:** When an active **OctoLegs** or **Let it Walk!** pilot crosses a portal, `walkerswimfix` now queues `IPStraddleController$Handoff` for the entire `crossingGroup` (the piloted sub-level plus all jointed partner sub-levels) instead of only the piloted sub-level. This prevents `IPStraddleController.handOffAll` from holding back the piloted ship (`waiting for the N other ship(s) tied to it`) until attached/jointed sub-ships drift across on their own.

## [0.1.94]
- **Updated `walkerswimfix` to `1.3.1` (`walkerswimfix-1.3.1.jar`, `companion-mods/walker-swim-fix/`):**
  - **IPStraddle pilot-triggered handoff (`IPStraddleControllerMixin`):** Hooks `IPStraddleController.considerShip` (active when `/ip_aeronautics straddle` is on) so that when an active **OctoLegs** or **Let it Walk!** pilot crosses into the portal's destination dimension, the machine immediately queues a handoff with the pilot instead of waiting for the ship's center to cross, with a 40-tick bounce-back cooldown.
  - **Fixed OctoLegs `driver` restoration across dimension reload (`LegControlsBlockEntityMixin`):** Defers restoring `walkerswimfix:driver` until `tick()` / `sable$tick()` when `getLevel()` is non-null, fixing `self.getLevel()` being `null` during `BlockEntity.read()` when `IPSableBridge` reloads a sub-level into the destination dimension.

## [0.1.93]
- **Updated `walkerswimfix` to `1.3.0` (`walkerswimfix-1.3.0.jar`, `companion-mods/walker-swim-fix/`):**
  - **Pilot-triggered portal traversal (`IPShipPortalTraversalImplMixin`):** When a pilot controlling an **OctoLegs** helm or **Let it Walk!** walker crosses an Immersive Portals dimensional boundary while the machine overlaps the portal, the machine transitions immediately with the pilot instead of waiting for its bounding-box center to cross.
  - **Preserved OctoLegs pilot state (`LegControlsBlockEntityMixin`):** Saves and restores the active `driver` UUID across sub-level dimension serialization (when the pilot is online) so you stay in control after the transition without re-taking the helm.

## [0.1.92]
- **Fixed Iron's Arms & Artifice continuous firing & reloading in `adventurers_harness_portals` `1.2.0`:**
  - Cleared `FireDelayState.clear(fake)` before `GunplayManager.tryFire` in `IronsArtificeGuns` because `ArmShooters.pose(shot)`'s `FakePlayer` never ticks, which left Iron's Artifice's `FIRE_DELAY` attachment active forever after the first shot (`FIRE_DELAY_ACTIVE`), preventing subsequent shots and magazine reloads.
  - Fixed `IronsArtificeGuns.rounds(ItemStack ammo)` to return round counts for ammo items and `BulletContainerItem`s rather than `GunItem`s.

## [0.1.91]
- **Fixed `HarnessMiningMixin` in `adventurers_harness_portals` `1.2.0` (`adventurersharnessportals-1.2.0.jar`):**
  - Updated `HarnessMiningMixin.harnessPortals$bindJobContext` descriptor to match `HarnessMining.add(ServerPlayer, Session, List<BlockPos>, int[], boolean, boolean)` in `adventurers_harness` `1.3`, fixing the `InvalidInjectionException` / Neruina player-tick kick and server crash on logout.

## [0.1.90]
- **Added `LittleTiles` (`v1.6.0-pre242`) & updated `CreativeCore` (`v2.13.56`), plus `littletilescompat` `1.0.0` (`littletilescompat-1.0.0.jar`, `companion-mods/littletiles-compat/`):**
  - Added `LittleTiles_BETA_v1.6.0-pre242_mc1.21.1.jar` and updated `CreativeCore` (`2.13.54` → `2.13.56`) in `pakku-lock.json` (which includes built-in Sable assembly, mass, and sublevel rendering support shared by Sable, Let it Walk!, and Create Aeronautics).
  - Created `littletilescompat` (`1.0.0`) to bridge Create contraptions with LittleTiles:
    - Registers `MovedBlockTransformerRegistries.BLOCK_ENTITY_TRANSFORMERS` for `BE_TILES_TYPE` and `BE_TILES_TYPE_RENDERED` with full multi-axis (`X`/`Y`/`Z`) rotation and mirroring via `LittleBlockTransformer`.
    - Adds `BlockTileMixin` + `ContraptionWorldAccessor` so `BlockTile.loadBE` resolves `BETiles` from Create `ContraptionWorld` for accurate contraption collision shapes.
    - Adds `BETilesRendererMixin` so static LittleTiles render inside Create's `VirtualRenderWorld` using `BERenderManager.getRenderingBoxes` and cached `LittleRenderBox` quads.

## [0.1.89]
- **Added Iron's Arms & Artifice gun compatibility to `adventurers_harness_portals` `1.2.0` (`adventurersharnessportals-1.2.0.jar`).**
  - Added `IronsArtificeGuns` (`RangedWeapon` adapter) and `RangedWeaponsMixin` so Iron's Arms & Artifice `GunItem`s, `irons_artifice:ammo` bullets, and `BulletContainerItem`s (bullet boxes) work in Adventurer's Harness gun/ammo slots with full `GunplayManager.tryFire` and magazine reloading.

## [0.1.88]
- **Updated Adventurer's Harness & Create: Adventurer's Harness, plus `adventurers_harness_portals` `1.1.0`.**
  - Updated `adventurers_harness` (`1.2-Sable` → `1.3-NeoForge-1.21.1`) and `create_adventurers_harness` (`1.1` → `1.2-NeoForge-1.21.1`) in `pakku-lock.json`.
  - Updated `adventurers_harness_portals` to `1.1.0` (`adventurersharnessportals-1.1.0.jar`) against `adventurers_harness-1.3`, adding `HarnessKindsMixin` to limit `DiamondWarriorHarnessItem` (`adventurers_harness_portals:diamond_warrior_harness`) to 1 gun slot.

## [0.1.87]
- **Updated `walkerswimfix` to `1.2.0` (`walkerswimfix-1.2.0.jar`, `companion-mods/walker-swim-fix/`):**
  - Added cross-portal piloting support for **OctoLegs** (`LegControlsBlockEntityMixin`) and **Let it Walk!** (`WalkerControlPayloadMixin`, `CrossPortalHelper`) so pilots can keep controlling their machine seamlessly across Immersive Portals dimensional boundaries even when the pilot crosses before the ship's center.

## [0.1.86]
- **Updated `walkerswimfix` to `1.1.0` (`walkerswimfix-1.1.0.jar`, `companion-mods/walker-swim-fix/`):**
  - Added Immersive Portals dimensional portal compatibility (`IPShipJointsMixin` + `WalkerCoreBlockEntityMixin.sable$getConnectionDependencies()`): shifts `BuiltLeg` plot coordinates (`Joint.parentPlot`, `Joint.childPlot`, `footPlot`, `segmentOffsets`) when a walker crosses into a dimension with a different Y-section offset (e.g., `oceanworld:deepsea` → `dimension_of_caves:cave`) and clears stale contact-filter handles so legs no longer disappear on portal transition.

## [0.1.85]
- **Added `walkerswimfix` (`walkerswimfix-1.0.0.jar`, `companion-mods/walker-swim-fix/`):**
  - Defaults `Let it Walk!` walker swimming to `OFF` (`defaultSwimEnabled = false`) and persists the per-walker toggle in NBT.
  - Adds a `Toggle Walker Swim` keybind (`B` by default, under `Let it Walk!`) usable while actively piloting with Pilot Controls, Remote Controller, or Dashpanels.
  - Gates swimming on Sable contraption mass/density (`useMassDensityCheck = true`, `maxBuoyantDensity = 1.0`) in `config/walkerswimfix-common.toml` so heavy walkers (e.g. iron blocks) sink even if swim is toggled on.

## [0.1.84]
- **Added `Let it Walk! Walker Pistons!` (`walker-pistons-0.2.1.jar`) and `Let it Walk! Walker Convoys` (`walker-convoys-0.1.jar`) to `.pakku/overrides/mods/` (with `Let it Walk!` at `0.1.5`).**

## [0.1.83]
- **Added `Ancient Remnants` (`ancient_remnants-1.5.2+1.21.1-neoforge.jar`) + `Fragmentum` (`fragmentum-5.4.0+1.21.1-neoforge.jar`) with dedicated floating islands (`Autisnautics Ancient Remnants` Paxi datapack):**
  - Wrapped all 6 Ancient Remnants structures (`oakwood_monument`, `crimson_citadel`, `sandstone_temple`, `frozen_bastion`, `granite_palace`, `ruined_observatory`) in dedicated biome-themed floating islands generating at `Y = 260..380` across `#minecraft:is_overworld`.
  - Combined them into `oakwood_monument.json` (`spacing: 198`, `separation: 100`, ~1 per 10 km²) and disabled all other Overworld structures (`modernfoundry:overworld_sky_island`, `modernfoundry:overworld_ocean_island`, `autisnautics:wafer_maze`, and Structurify-managed Overworld structures).
- **Updated custom Voxy to `ipa11k` (`voxy-0.2.17-alpha-sodium08-portal-lods-ipa11k.jar`, `.pakku/overrides/mods/`).**

## [0.1.82]
- **Updated custom Voxy to `ipa11i` (`voxy-0.2.17-alpha-sodium08-portal-lods-ipa11i.jar`, both sides) and synced companion sources (`companion-mods/voxy-portal-lods/`).**
  - **Cross-dimension Immersive Portals LOD rendering:** Renders destination-dimension Voxy LODs cleanly through cross-dimension portals with proper LOD detail and without portal lookback FPS drops (`CrossDimPortalManager`, `ImmPortalsCompat`, `PortalPassState`).
  - **Sequential outward server-to-client LOD streaming:** Streams pregenerated server chunks outward in a steady spiral starting right at the edge of vanilla render distance, skipping both ungenerated server chunks and chunks the client already has cached (with fast 4× coverage bitmap upload and direct coverage keys).
  - **Zstd Level 15 storage compression + thread-local contexts:** Bumped default Voxy RocksDB Zstd compression level from `3` to `15` (~28% smaller Voxy disk footprint with faster decompression and full backward compatibility with existing Level 3 databases) and reused thread-local `ZstdCompressCtx`/`ZstdDecompressCtx` instances (`StorageConfigUtil`, `ZSTDCompressor`).
  - Updated `config/voxy-config.json` (`server_terrain_sync_background_chunks_per_tick = 4`).
- **Updated `llmchat` to `1.1.0` (`llmchat-1.1.0.jar`, `.pakku/overrides/mods/`):** Synced the server's `1.1.0` build (adding `ModIndex`, `ToolBox`, and `WebSearch` support) into the pack overrides.

## [0.1.81]
- **Updated `autisnautics_rifts` to `1.4.4` (`autisnauticsrifts-1.4.4.jar`).**
  - `RiftLocator` now falls back to the matching partner dimension's enabled rift density function when a face has carving disabled (`enabled = false`), so the Rift Compass in Deepsea still points to the overhead `0_1` Overworld ceiling openings.

## [0.1.80]
- **Fixed C2ME chunk-load deadlock in `autisnautics_rifts` `1.4.3` (`autisnauticsrifts-1.4.3.jar`).**
  - `RiftPostgenCarver.carveChunkImmediately` now writes directly via `LevelChunkSection.setBlockState` instead of `LevelChunk.setBlockState`, avoiding `LiquidBlock.onPlace` → `FluidInteractionRegistry` neighbor chunk lookups inside C2ME's `ChunkEvent.Load` callback.

## [0.1.79]
- **Updated `autisnautics_rifts` to `1.4.2` (`autisnauticsrifts-1.4.2.jar`).**
  - **Immediate fresh-chunk carving:** Rift-touching newly generated chunks now carve immediately on `ChunkEvent.Load` via `LevelChunk.setBlockState` (plus raised tick-verification budget to `8 ms` / `8192` units), preventing tall rifts from stalling partway through seabeds/floors before chunks unload.
  - **Overworld floor `0_1`:** Raised `hi` from `240` to `290` (`WATER` below `188`, `AIR` at `>= 188`) to ensure complete breakthrough above the seabed.

## [0.1.78]
- **Fixed `autisnautics_rifts` `1.4.1` (`autisnauticsrifts-1.4.1.jar`) post-gen carver chunk lookup and Deepsea/Overworld worldgen drying.**
  - Replaced `ServerChunkCache.getChunkNow` (which missed non-ticking/portal-loaded chunks and parked all 2,048 slots) with `getChunk(cx, cz, ChunkStatus.FULL, false)` plus a 9-point rift pre-filter in `onChunkLoad` so only rift-touching chunks are queued and carved immediately.
  - Zeroed `dry_active_oceanworld_deepsea.json` and `dry_active_minecraft_overworld.json` so worldgen no longer dries out Deepsea's ceiling/floor or Overworld's water-filled rift.

## [0.1.77]
- **Updated `autisnautics_rifts` to `1.4.0` (`autisnauticsrifts-1.4.0.jar`).**
  - Added per-face `enabled` toggle (`autisnautics_rifts_stack.json`) and disabled carving on `oceanworld:deepsea` ceiling (`0_1`, both post-gen and `wrap_rift_0_1_oceanworld_deepsea.json`).
  - Defaulted `sealFluids = false` on all faces so rifts only remove/replace blocks inside the rift without placing stone walls.
  - Raised Overworld floor `0_1` to `hi = 240` (`WATER` up to `fluidMaxY = 188`, `AIR` above), extended Deepsea floor `1_2` to `-64..36` (`WATER`), extended all deeper dimension floor/ceiling carves by ~75 blocks (`100` blocks tall), and set Nether floor `7_8` (`0..100`) and Molten Depths floor `8_9` (`-64..36`) to `LAVA`.

## [0.1.76]
- **Updated `autisnautics_rifts` to `1.3.0` (`autisnauticsrifts-1.3.0.jar`).**
  - **Rift Compass bobbing fix:** Overrode `shouldCauseReequipAnimation` and `shouldCauseBlockBreakReset` in `RiftCompassItem` so updating target data components while moving no longer triggers the hand re-equip animation.
  - **Auto-populated per-dimension-stack config (`config/autisnautics_rifts_stack.json`):** Populates on first world start with every dimension face in the stack, allowing per-face `lo`, `hi`, `anchorY`, `fill` (`AIR` / `WATER` / `LAVA`), and `sealFluids`.
  - **Overworld & Infinite Abyss rift fixes:** Overworld floor `0_1` now carves `lo=-64..hi=188` filled with `WATER` so it reaches above the seabed; Infinite Abyss ceiling `2_3` now carves `lo=126..hi=128` (`sealFluids=false`, plus `wrap_rift_2_3_infinite_abyss_first_layer.json` clamped to `126..128`) so it only pierces the ceiling.
  - **Rift Density Config (`autisnautics_rifts-common.toml`):** Added `riftGridSpacing`, `minRiftRadius`, and `maxRiftRadius` under `[density]`.

## [0.1.75]
- **Updated `autisnautics_rifts` to `1.2.1` (`autisnauticsrifts-1.2.1.jar`).**
  - Added `madeInAbyssEndCeilingOnly` (default `true`): when Made in Abyss mode is enabled and the bottom dimension is `minecraft:the_end`, the central shaft stops after piercing The End's ceiling instead of carving 3/4 of the way down.

## [0.1.74]
- **Upgraded `autisnautics_rifts` to `1.2.0` (`autisnauticsrifts-1.2.0.jar`).**
  - **Bedrock-at-Rifts Override (`bedrockOnlyAtRifts = true`):** Mixin into Immersive Portals' `DimStackManagement.replaceBedrock` preserves floor/ceiling bedrock everywhere except inside dimensional rifts (and the Made in Abyss shaft).
  - **Adaptive Dimension Stack (`adaptiveDimensionStack = true`):** Dynamically discovers `VerticalConnectingPortal` floor/ceiling links and generates matching Voronoi cellular rifts + Rift Compass tracking for any arbitrary dimension stack.
  - **Made in Abyss Mode (`madeInAbyssMode = false`, `madeInAbyssRadius = 128`):** Carves a configurable-radius central circular shaft around `(0, 0)` through every dimension in the stack, stopping at 3/4 depth in the bottom dimension.

## [0.1.73]
- **Upgraded `autisnautics_rifts` to `1.1.0` (`autisnauticsrifts-1.1.0.jar`) as a fully self-contained mod.**
  - Bundled all `Autisnautics Abyssal Stack` worldgen, dimension, and Lithostitched rift density functions directly into the mod (`data/`), removing the separate Paxi datapack.
  - Ported `rift_boundary_postgen.js`, `rift_boundary_repair.js`, `rift_fresh_entity_guard.js`, and `rift_api.js` into native Java (`RiftPostgenCarver`, `RiftEntityGuard`, `RiftRepairCommand` with `/autisnautics_rift locate|preview|apply`) and retired those KubeJS scripts.

## [0.1.72]
- **Added `autisnautics_rifts` 1.0.0 (`autisnauticsrifts-1.0.0.jar`, `.pakku/overrides/mods/`, both sides).**
  - **Rift Compass (`autisnautics_rifts:rift_compass`):** Craftable from a Compass + 4 Amethyst Shards. Queries the dimension stack's live `DensityFunction` rift masks (`0_1` through `8_9`) to locate the nearest dimensional rift center in the current dimension.
  - Right-click to toggle between **Floor Rift (Descend ↓)** and **Ceiling Rift (Ascend ↑)** and ping the exact coordinates and distance.

## [0.1.71]
- **Updated `portal_linker:portal_linker` recipe to use `create:precision_mechanism`** instead of the removed `kubejs:enderium_machine`.

## [0.1.70]
- **Cleaned up FTB Quests formatting, chapter group naming, and primer recipes.**
  - Renamed `"Factory Guide"` to `"Dimension Guide"` (`kubejs/assets/ftbquests/lang/en_us.json`).
  - Updated the starting node of `Dimension Progression` (`6900000000000001`) to describe descending through dimensional barriers without referencing Immersive Portals.
  - Removed legacy CABIN stage chapters (`overview`, `stage_1..5`) whose custom machine/wafer/alchemy recipes were removed, and cleared 83 broken dependencies across `origin_selector` and `primer_*` chapters.
  - Converted mod primer quest descriptions (`primer_create`, `primer_aeronautics`, `primer_create_addition`, `primer_cei`, `primer_computercraft`, `primer_nuclearcraft`) back to standard mod/valid KubeJS recipes and replaced `kubejs:reinforced_mechanism` with `create:railway_casing`.

## [0.1.69]
- **Redesigned the Main Line FTB Quests chapter (`Dimension Progression`) as a vertical Dimension Stack tech tree.**
  - Added custom vertical dimension-stack cutaway background (`kubejs:textures/quests/dimension_stack_bg.png`).
  - Placed 33 progression, resource, magic, optional Cataclysm boss, and Stellaris rocket nodes directly on their corresponding layers from Space down to The End.

## [0.1.68]
- **Moved remaining gated addon/mod ores & structures out of the Overworld.**
  - Disabled `Autisnautics Density Ores` `tin_cassiterite_1..5` (`nuclearcraftneohaul:tin_ore`) in the Overworld (`tin_small`/`tin_large` remain in `infernalcross:dimension`).
  - Moved Iron's Spells `ore_mithril_placement` (`add_mithril_ore`) from `#minecraft:is_overworld` to `undergarden:undergarden` (targeting `undergarden:depthrock` and `undergarden:shiverstone`).
  - Cleared Overworld biome tags on Astral Sorcery's surface structures (`dig_site`, `column`, `focal_point`, `moon_dial`, `obliteration`, `rotunda`).

## [0.1.67]
- **Disabled Overworld NuclearCraft & Rock Crystal spawns from `Autisnautics Density Ores`.** Overrode `boron_1..5`, `lithium_1..5`, `magnesium_1..5`, `thorium_1..5`, `uranium_1..5`, and `rock_crystal_1..5` biome modifiers in `Autisnautics Progression` with `neoforge:none` so NuclearCraft ores only spawn in `infernalcross:dimension` and Rock Crystal only spawns in `infinite_abyss:first_layer`.

## [0.1.66]
- **Added `RegisterClientExtensionsEvent` duplicate-registration guard.** `RegisterClientExtensionsEventMixin` in `adventurers_harness_portals` skips already-registered items in `RegisterClientExtensionsEvent.registerItem` so the intermittent Create/Registrate `create:cardboard_helmet` duplicate client extension crash no longer aborts client startup.

## [0.1.65]
- **Fixed NeoOrigins leaving players stuck invulnerable when all classes are disabled.** `kubejs/server_scripts/_autisoriginsKube.js` now sets `hadAllOrigins = true` on login and every 20 ticks once `origins:origin` is chosen, preventing `CombatPowerEvents.onLivingDamage` from cancelling all damage when `origins:class` is disabled. Also added `minecraft:indirect_magic` to `autisorigins:brittle_soul`.

## [0.1.64]
- **Dimension-based progression overhaul.**
  - **Mod list updates:** Added **Thaumaturge 1.1.0** (`.pakku/overrides/mods/thaumaturge-1.21.1-NeoForge-1.1.0.jar`, ungated Overworld magic), added **L_Ender's Cataclysm 3.33** + **Lionfish API 3.1**, and swapped **Refined Storage** (+ Curios/EMI/JEI/ExtraDisks) back to **Applied Energistics 2 19.2.20** + **GuideME 21.1.22**.
  - **KubeJS cleanup & gates:** Removed old CABIN chapter scripts (`chapters.js`, `chapters/*`, `_A2_recipes.js`, `_A2_laser_alchemy.js`, `alchemy.js`, `gem_processing.js`); preserved casings and core mechanisms in `autis_mechanisms.js` (plus `chromatic_compound`, `refined_radiance`, and `shadow_steel`); added `autis_dimension_gates.js` gating Stellaris rockets behind Shadow Steel (body) & Refined Radiance (nose cone), AE2 Inscriber/Charger/Controller/Presses behind Cave-dimension Neodymium, Ars Nouveau & Iron's Spells starter stations behind Undergarden materials (no magic cross-pollination), and pre-Infernal NuclearCraft Hazmat/Rad-X/RadAway recipes.
  - **Paxi worldgen datapack (`Autisnautics Progression`):** Locked Immersive Petroleum & Create Diesel oil to `oceanworld:deepsea`, AE2 meteorites + underground Certus Quartz to `dimension_of_caves:cave`, Astral Sorcery ores/flowers to `infinite_abyss:first_layer`, all 14 NuclearCraft Neohaul ores to `infernalcross:dimension` (replacing blackstone/netherrack/deepslate at `Y=-44..56`) with mild ambient radiation (`infernalcross:dimension_0.05` in `nuclearcraftneohaul-common.toml`), and relocated all 8 L_Ender's Cataclysm boss structures off the Overworld into deeper dimensions / The End (with underground `start_height` overrides for roofed dimensions).
  - **FTB Quests:** Replaced `primer_refined_storage.snbt` with `primer_ae2.snbt`, remapped all remaining `refinedstorage:*` references to `ae2:*`, and added `dimension_progression.snbt`, `primer_thaumaturge.snbt`, and `primer_cataclysm.snbt`.

## [0.1.63]
- **Diamond Warrior Harness chest core socket now uses a diamond armor palette.** Added `WarriorCoreLayerMixin` and `diamond_warrior_core.png` so the non-glowing frame around the chest star renders in diamond colors instead of netherite gray.

## [0.1.62]
- **Adjusted `diamond_warrior_harness` crafting cost.** Upgrading `adventurers_harness:diamond_harness` to `adventurers_harness_portals:diamond_warrior_harness` now costs 7 `minecraft:diamond` and 1 `minecraft:gold_ingot` (shapeless 3x3) instead of a nether star.

## [0.1.61]
- **Updated `adventurers_harness_portals` Diamond Warrior Harness upgrade recipe.** Replaced the `harness_combination_template` smithing recipe with a shapeless crafting recipe (`adventurers_harness:diamond_harness` + `minecraft:nether_star` -> `adventurers_harness_portals:diamond_warrior_harness`), so upgrading no longer requires a smithing template.

## [0.1.60]
- **Added `adventurers_harness_portals` 1.0.0 (`adventurersharnessportals-1.0.0.jar`, `.pakku/overrides/mods/`, both sides).**
  - **Diamond Warrior Harness (`adventurers_harness_portals:diamond_warrior_harness`):** Diamond-tier combat harness (`HarnessTier.DIAMOND`, `warrior = true`) with full Diamond Chestplate armor stats, enchantability, anvil repair, Curios `body` slot support, and glowing `WarriorCoreLayer`. Upgrades from `adventurers_harness:diamond_harness` via Smithing Table (`harness_combination_template` + `nether_star`) and upgrades to `adventurers_harness:netherite_warrior_harness` via `netherite_upgrade_smithing_template` + `netherite_ingot`.
  - **Immersive Portals mining & building bridge:** `MiningInputMixin` uses `PortalUtils.portalAwareRayTrace` for harness targeting and sends `PortalTargetPayload` before `C2S$Mining`; `HarnessMiningMixin` binds the remote dimension and portal-transformed eye position to the mining job so harness mining and building work through Immersive Portals.

## [0.1.59]
- **Refined Storage defaults are gated behind the calculation mechanism again.** `kubejs/server_scripts/recipes/chapters.js` removes these recipe ids: `refinedstorage:silicon`, `refinedstorage:controller`, `refinedstorage:pattern`, `refinedstorage:disk_drive`, `refinedstorage:grid`, `refinedstorage:construction_core`, `refinedstorage:destruction_core`, and `refinedstorage:wireless_transmitter`. Recoloring recipes stay, because the removal is by id. Silicon is still heated out of silicon compound (`kubejs:silicon_from_compound`, `kubejs:silicon_blast`, `kubejs:reagent_extraction/silicon`). The controller is still `kubejs:rs_port/controller`, a fluix-casing donut around a calculation mechanism. The pattern is still `kubejs:rs_port/pattern` (glass, redstone, a calculation mechanism, and quartz enriched iron). The disk drive, grid, construction core, destruction core, and wireless transmitter are still the Create item applications `create:kjs/refinedstorage_disk_drive`, `create:kjs/refinedstorage_grid`, `create:kjs/refinedstorage_construction_core_refinedstorage_construction_core`, `create:kjs/refinedstorage_destruction_core_refinedstorage_destruction_core`, and `create:kjs/refinedstorage_wireless_transmitter`. `refinedstorage:1k_storage_part` keeps its shaped recipe, and the redstone-dust slot is now `kubejs:calculation_mechanism`. Importers, exporters, external storage, the autocrafter, cables, the machine casing, quartz enriched iron, the pattern grid, and the other storage parts and disks stay on their default crafts. No quest id changed. The silicon, controller, core, pattern, grid, transmitter, disk drive, and 1k quest text already describes these crafts.
- **Raw processors stay on the wafer line, and the withering processor joins it.** `kubejs/server_scripts/recipes/chapters/chapter_4_fab.js` removes `refinedstorage:raw_basic_processor`, `refinedstorage:raw_improved_processor`, and `refinedstorage:raw_advanced_processor`. The wafer dice (`kubejs:wafer_dice`, `kubejs:wafer_dice_polished`, `kubejs:wafer_dice_stacked`) still produce those raw processors, and smelting them into `refinedstorage:basic_processor`, `refinedstorage:improved_processor`, and `refinedstorage:advanced_processor` stays. Extra Disks' default `extradisks:raw_withering_processor` is removed. The replacement `kubejs:rs_port/raw_withering_processor` is a processor binding, a nether star, and a finished advanced processor, the wafer-line processor one tier below withering. Smelting that into `extradisks:withering_processor` stays. No quest asks for the withering processor.

## [0.1.58]
- **A diamond harness can mine Dreadrock.** Undergarden puts `#undergarden:needs_forgotten_tool` on every vanilla `minecraft:incorrect_for_*_tool` tag, including diamond and netherite. The harness mines only when `ItemStack.isCorrectToolForDrops` is true, and the first matching tool rule wins, so a diamond harness and a diamond pickaxe in the tool slot both refused dreadrock, its bricks, stairs, slabs, and walls, and the two dreadrock ores. The rogdoric ancient root is on that same tag and is an axe block, so the harness axe refused it too. `kubejs/server_scripts/harness_forgotten_tools.js` removes `#undergarden:needs_forgotten_tool` from `minecraft:incorrect_for_diamond_tool` and `minecraft:incorrect_for_netherite_tool`. Wood, stone, iron, and gold stay incorrect. Depthrock, shiverstone, and tremblecrust were never on that tag. Mithril ore and the knightmetal block stay incorrect for diamond; a netherite harness can already mine them.

## [0.1.57]
- **EnigmaticLegacy+ common setup no longer races the dispenser map.** `enigmaticlegacyfix-1.0.0.jar` (`.pakku/overrides/mods/`, both sides) redirects `EnigmaticLegacy.onCommonSetup`'s call to `CommonProxy.init` into `FMLCommonSetupEvent.enqueueWork`. 1.21.1-1.1.2 was registering the ichor spear dispenser behavior from a parallel common-setup thread, and a concurrent `put` threw `ArrayIndexOutOfBoundsException` in fastutil's `rehash`. The init body is unchanged.

## [0.1.56]
- **The Undergarden floor and ceiling generate as obsidian.** The Paxi datapack `Autisnautics Undergarden Floor` sets both the `minecraft:bedrock_floor` and `minecraft:bedrock_roof` surface rules, and the depthrock band at the top of the world, to `minecraft:obsidian`. The Undergarden jar places bedrock only in those noise settings. `undergardenfloor-1.0.0.jar` is no longer shipped. Its chunk-load scan was the listener in the C2ME hang.
- **Create: Massive Turbines 1.0.1** (`create_massive_turbines-1.0.1-NeoForge-1.21.1.jar`, CurseForge project `create-massive-turbines` 1820834, file 9738559, client and server). It requires Create `[6.0.10,6.1)`, which includes this pack's Create 6.0.10, and NeoForge `[21.1.219,)`, which includes 21.1.265. Sable and Create Aeronautics stay optional. `massiveturbinesfix-1.0.0.jar` (`.pakku/overrides/mods/`, both sides) empties `CasingHelper.renderAt` on a dedicated server. That method was loading `LocalPlayer` while the placement helpers initialized, and the dedicated server refused the class. The client keeps the original ghost render.

## [0.1.55]
- **Belts are dried kelp again.** Create's recipe stays: six dried kelp make one belt connector. The six-rubber belt craft is removed. `kubejs:rubber` stays, and it still seals a kinetic mechanism. The stage 1 belt quest depends on Kelp, and the belt text says dried kelp. The Rubber quest has no quest after it.

## [0.1.54]
- **Dead-end quest branches are gone.** Stage 2 Cobblestone, Gravel, and Iron Nugget; the stage 1 Algal Brick; the Create primer Algal Brick; and the stage 3 Log and Stick are deleted, including their English and translated lang keys. Algal Blend stays, and it no longer has a child quest. Builders Tea keeps its other quests. No other quest id changed.
- **Belts are rubber.** Create's dried-kelp belt recipe (`create:crafting/kinetics/belt_connector`, six dried kelp, one connector) is removed. Six rubber still make three connectors. The stage 1 belt quest, the rubber quest, and the primer belt quest say that.
- **Release notes name the zip to download.** The GitHub release body now says: Prism uses the Prism zip, the CurseForge app uses the CurseForge zip, everyone else uses the client zip, and a server uses the server pack. Importing the CurseForge zip into Prism works, and Prism downloads the mods during that import.
- **NeoOrigins Skill 2 defaults to F7.** `key.neoorigins.skill_2` was unbound in `config/defaultoptions/keybindings.txt` and in the Visual Keybinder preset. F7 is not used by any other line in that file. F6 stays Skill 1. Skill 3 through Skill 6 stay unbound. A new client gets F7. An existing client keeps its old `options.txt` until it loads the Autisnautics Default preset. Angel swoop and the blobbian ender throw say F7.
- **Progression pass.** The quest graph has 830 quests and no dependency cycle. Pearlescent levitite, refined radiance, and the three Transmission Linkage quests now say, in the English quest file, how to make the item. The millstone still mills netherrack into cinder flour, and the molten-iron fill is still the only electron tube recipe. Regular levitite, shadow steel, the task-id dependencies, and the hidden "never" quest were left as they are. The dead-end nugget, algal, log, and stick quests were removed afterward, and the dried-kelp belt recipe was removed afterward.
- **Quest translations match the current English keys.** Spanish, French, Portuguese, Russian, and Chinese gained the 20 keys English already had, including pearlescent levitite, the lumisene spout line, the three Transmission Linkage quests, and Taking Flight. The seven lines rewritten for the andesite alloy, the kinetic mechanism, the electron tube, the belt, and the algal brick were translated again. Keys that are not in `en_us` were left in place.
- **Transmission Linkage has three quests.** They sit in the Aeronautics primer. Andesite Linkage (`66A1000000000001`) is the andesite universal joint rod and the kinetic conversion bearing, after the andesite propeller, and pays copper sheets. Brass Linkage (`66A1000000000002`) waits on that quest and on the brass casing quest, and asks for the pneumatic rod, the brass universal joint rod, and the andesite hydraulic hinge. Precision Linkage (`66A1000000000003`) waits on Brass Linkage and on the precision mechanism quest, and asks for the brass hydraulic hinge, the universal joint head, and the pneumatic regulator. The connection head and the giant hydraulic rod are named in the text and are not separate tasks. Rewards are copper sheets, iron sheets, and honey bottles. No existing quest id was changed.
- **Pearlescent Levitite and Refined Radiance have recipes.** Pearlescent Levitite is a heated compact of 500 mB Levitite Blend plus Soul Sand or Soul Soil (`kubejs:pearlescent_levitite`), the same soul-fire cast the mod uses and the primer quest already asks for. Refined Radiance is a spout filling one Chromatic Compound with 250 mB Lumisene (`kubejs:refined_radiance`), the light the chromatic line already drains. The dropped-item conversion still needs a beacon. Neither recipe uses an electron tube, a precision mechanism, or an AE2 item.

## [0.1.53]
- **A fresh install has a version to compare.** The client zip and the Prism zip already carried `.autis/version.txt` (`0.1.52\n` in 0.1.52). The CurseForge zip did not, so a fresh import had nothing for `autis_updater_setup` to compare. The release workflow now writes `overrides/.autis/version.txt` into the CurseForge zip. The bytes are the release version plus a newline, the same text the updater writes after it applies a pack. The client zip stays `.autis/version.txt` and the Prism zip stays `.minecraft/.autis/version.txt`. The server pack does not get the file. If `.autis/version.txt` is missing or blank, the updater logs `no .autis/version.txt — skipping the update` and records `skipped-no-version`, and the setup mod logs `curseforge mode: no .autis/version.txt, skipping the update check`. Neither one downloads, and neither one writes a version file, so the next launch does the same thing instead of updating again. `java -jar autis/updater.jar --force` still updates.
- **CurseForge runs the updater after the game closes.** `autis_updater_setup` 1.0.2 replaces 1.0.1 and stays in `.pakku/client-overrides/mods/`. On a Windows CurseForge test of 1.0.1, the launcher held its instance in memory and wrote it back: the master `MinecraftGameInstance.json` was reset to `javaArgsOverride: null` one second after the post-exit rewrite, and `minecraftinstance.json` was overwritten at the next launch. No `autis/updater.log` was produced. The "curseforge master already hooked" line was also wrong when the master had two entries named Autisnautics-1.21 and neither had the hook. 1.0.2 does not write `minecraftinstance.json` or `MinecraftGameInstance.json` to add `-javaagent:autis/updater.jar`. If that token is already a whole JVM argument in a JSON string, a post-exit pass removes just that token; any other shape is left unchanged. At startup the mod reads `.autis/version.txt` and follows `https://github.com/InvalidArgument3/Autisnautics-1.21/releases/latest` the same way `autis/updater.jar` does. When the release is newer, it detaches a helper that waits until the game pid is gone, then runs `javaw -jar autis/updater.jar --game-dir <instance>` so the updater's own dialog can apply the pack. On Windows the java path is the executable that launched the game (`ProcessHandle` command), with `java.exe` swapped for the sibling `javaw.exe` when that file exists, otherwise `java.home\bin\javaw.exe`. The path is captured before exit and passed into the helper. A toast says the update will be installed when the game closes. Prism and MultiMC keep the 1.0.1 `PreLaunchCommand` hook and the post-exit rewrite. The log is still `autis/updater-setup.log`, with one line in `latest.log`.

## [0.1.52]
- **The Prism hook survives Prism's exit save.** On a fresh 0.1.51 CurseForge import, `autis_updater_setup` 1.0.0 wrote `PreLaunchCommand` at launch and again from the shutdown hook, then Prism saved `instance.cfg` from memory about 10 ms after the game exited and wiped `PreLaunchCommand` and `OverrideCommands`. The post-exit helper never started. The log said `no jar path`, because NeoForge's jar filesystem hides the mod's CodeSource. 1.0.1 (replaces 1.0.0, still `.pakku/client-overrides/mods/`) copies the mod to `autis/updater-setup-helper.jar` and starts that file with the Java that launched the game. On Linux and macOS the helper is `setsid` plus `nohup`, including inside Flatpak Prism, where the instance lives under `~/.var/app/org.prismlauncher.PrismLauncher/`. On Windows it is `start /b`. It waits until the game PID is gone and the watched launcher file has been quiet for a second, up to 30 seconds, then patches and logs whether the hook is still in the file. The next launch logs `previous write stuck` or `previous write was overwritten` while `autis/updater-setup.state` is `pending`. `latest.log` gets one INFO line, `[autis_updater_setup] patched prism`, `[autis_updater_setup] prism already hooked`, or `[autis_updater_setup] unsupported launcher`. A real Flatpak Prism import confirmed `post-exit rewrite verified`, and the next launch ran the updater and showed the update dialog. The jar stays in `.pakku/client-overrides/mods/`, so the server pack does not get it.

## [0.1.51]
- **The updater hooks itself into the launcher.** `autis_updater_setup-1.0.0.jar` (`.pakku/client-overrides/mods/`, Git LFS, client only) runs once the game is up and writes the existing updater into the launcher for the next launch. It is not in the server pack. `displayTest` is `IGNORE_SERVER_VERSION` and the Minecraft and NeoForge dependencies are `side = "CLIENT"`, so a server without the jar is not a mismatch. It does not download or apply a pack. Prism and MultiMC get `OverrideCommands=true` and `PreLaunchCommand="$INST_JAVA" -jar "$INST_MC_DIR/autis/updater.jar" --game-dir "$INST_MC_DIR"`, and an existing pre-launch command is chained in front of that only when it is not already this one. CurseForge gets `-javaagent:autis/updater.jar` on `javaArgsOverride` in `minecraftinstance.json` and in the matching `installPath` (trailing separator ignored) of `MinecraftGameInstance.json`. A `.pre-updater.bak` is kept once. Prism saves `instance.cfg` from memory when the game exits, and CurseForge can do the same, so the mod writes again from a shutdown hook and from a detached process that waits until that save goes quiet. If the updater already ran this launch, or the hook is already there, it leaves the files alone. `config/autis_updater_setup-client.toml` sets `enabled = true`; `false` stops the writes. That file ships from `.pakku/client-overrides/config/`, so the server pack does not get it either. The log is `autis/updater-setup.log`. The current Modrinth App keeps its pre-launch hook in a SQLite column (`override_hook_pre_launch`), which this mod does not edit; an older `profile.json` that still has `extra_launch_args` or `hooks.pre_launch` is updated. Anything else is logged as an unsupported launcher.

## [0.1.50]
- **Wild Pokémon can start a fight.** Cobblemon Fight or Flight Reborn 0.11.3 (`fightorflight-neoforge-0.11.3.jar`, CurseForge project 1168140, file 9603632, client and server). 0.11.1 is an older NeoForge 1.21.1 build. 0.11.3 is the newest published one, and its manifest requires Cobblemon `[1.8.2,)`, which includes this pack's 1.8.4. Architectury 13.0.11 already covers `[13.0.8,)`. 0.11.4 is only in the mod's source changelog and has no NeoForge 1.21.1 file. `config/fightorflight.json5` is the file a dedicated server wrote on first launch. `do_pokemon_attack_unprovoked` is `true`. `light_dependent_unprovoked_attack` is `false`, because the default only allows those attacks in the dark. The other keys stay at the mod's defaults, including `minimum_attack_unprovoked_level` 10 and `aggressive_threshold` 100. The overworld circle at X=0, Z=0, radius 128 still does not cover Cobblemon: `spawn_safezone.js` skips `cobblemon:` entities, and this aggression is behaviour of a Pokémon that has already spawned.

## [0.1.49]
- **CurseForge can run the updater as a Java agent.** `autis/updater.jar` carries `Premain-Class: Updater` and `Updater-Version: 3`. `-javaagent:autis/updater.jar` runs the same sync as `java -jar` and returns, so the game starts after the files are in place. It does not call `System.exit`, and a failure in the agent is logged instead of taking the launch down.
- **It will not replace itself with an older jar.** A copy from a release is installed only when it has `Premain-Class` and an embedded version at least as new as the running jar. The updater shipped in 0.1.48 has neither, so an instance that already has this jar keeps it. Installer files next to it (`README.txt`, `updater.log`, `java-hook.json`) are left alone. The sync still removes only extra `mods/*.jar` files.
- **Every pack is built from that source.** The release workflow compiles `tools/autis-updater` before export and again for the release asset. The client zip, the Prism zip, the CurseForge overrides, the server pack, and `autis-updater.jar` all carry this jar.

## [0.1.48]
- **The CurseForge manifest asks for 12 GB too.** `minecraft.recommendedRam` is rewritten to `12288` in `manifest.json` after `pakku export`, so an import that goes through the CurseForge path gets the same heap as the Prism pack. Prism reads that field in `PackManifest.cpp` and applies it in `FlameInstanceCreationTask`, capped to a fraction of the machine's physical RAM, so a small machine still gets a working value instead of an unlaunchable one.
- **The icon was already in the CurseForge zip.** `overrides/icon.png` has shipped since 0.1.45 and Prism's import reads it. What cannot be set from a zip is the picture the CurseForge *app* shows, which is the project avatar on their site and only exists once the pack is published there.

## [0.1.47]
- **A fresh install starts already up to date.** Both packs now carry `.autis/version.txt` stamped with the release version (`.minecraft/.autis/` in the Prism pack, `.autis/` in the client pack), so the first launch after an import finds nothing to do instead of re-downloading 1.3 GB of the release it just installed. The updater never writes that path from an archive — `.autis/` is on its protected list — so only an import sets it.

## [0.1.46]
- **A Prism instance pack is now a release asset.** `Autisnautics-1.21-<version>-prism.zip` unpacks through *Add Instance -> Import from file* into a ready instance: `instance.cfg`, `mmc-pack.json` and the icon at the root, the whole client tree under `.minecraft/`. One import gives the pack icon, the heap setting and the pre-launch hook, so `autis-bootstrap` is no longer needed for anyone who installs this way.
- **The pack asks for 12 GB of heap.** `OverrideMemory=true`, `MaxMemAlloc=12288`, `MinMemAlloc=4096` in `.pakku/prism-overrides/instance.cfg`. WARNING: a CurseForge-format import never reads that file — Prism writes its own `instance.cfg` for those — so the setting only lands through the Prism pack.
- **The updater accepts either layout.** It strips a leading `overrides/` or `.minecraft/` when unpacking and ignores `instance.cfg`, `mmc-pack.json` and the root icon, so the same engine reads the client pack and the Prism pack. If a release has no `-client.zip`, it falls back to `-prism.zip` instead of failing.

## [0.1.45]
- **The CurseForge zip carries the pack icon.** `icon.png` (512x512, the same artwork Prism shows for the dev instance) sits at the repo root, and `pakku.json` already lists it in `overrides`, so every export now ships `overrides/icon.png` (384 KB). Prism reads it on import — `InstanceImportTask::installIcon` looks for a root `icon.png`, then `overrides/icon.png` — and shows that instead of the default anvil. The file was listed under `.gitignore` § runtime state, so it carries an explicit `!icon.png` exception; without it a clean CI checkout exports a pack with no icon.
- **Client instances are unaffected otherwise.** The icon also lands at `icon.png` in the client zip and in the instance's `.minecraft/`, which nothing reads.

## [0.1.44]
- **The updater updates itself.** The pack already ships `autis/updater.jar` inside the client zip; it was ignored because `autis/` is protected from being written. Now the staged jar is compared with the installed one and, when it differs, parked as `autis/updater.pending.jar` and swapped in by a detached helper two seconds after the updater exits, because Windows cannot replace a jar the JVM still holds open. A swap that does not complete is retried at the next launch before anything else runs, and the file is only ever replaced when the bytes differ, so a pack that ships an unchanged jar does nothing.
- **Two paths, both tested.** Linux replaces immediately (the running jar can be unlinked); Windows queues the pending copy and the helper does `move /y` after the process is gone. A leftover pending file left by an interrupted update is consumed on the next start rather than accumulating.

## [0.1.43]
- **The update window shows the release notes.** The updater reads the newest release body from the GitHub API when it has something to offer (one request, only when an update exists, never on a launch that finds the pack current) and renders it in a scrollable pane above the buttons, with the GitHub comparison link at the end.
- **Configs are merged, not replaced.** Each update records a sha1 per file in `.autis/applied.txt`. A file the player edited keeps its content and the pack's version of it is written to `.autis/backups/<version>/conflicts/<path>`; pack files the player never touched are overwritten, and `mods/` stays pack-owned at one copy of each jar. Nothing deletes the config folder, and client-only configs were never in scope: `/config/**/*client.*` is gitignored, so those files are not shipped and are never written. The 15 that do ship are either whitelisted (`create-client.toml`, `sophisticatedstorage-client.toml`, `darkmodeeverywhere-client.toml`, `alexsmobsinteraction-client.toml`, `forge-client.toml`, `simpleclouds-client.toml`) or named outside that pattern (`clienttweaks-common.toml`, `immersive_paintings/client_config.toml`, `mezz_config/client/default/settings.ini`, `regex_search_client_settings.nbt`).

## [0.1.42]
- **One copy of each release artifact.** The `-latest-*` duplicates are gone. They existed because `releases/latest/download/<name>` resolves by filename, which needs a version-free name, but that cost 2.9 GB per release for URLs nothing in the repo actually used. The updater resolves the tag from the `releases/latest` redirect and asks for `Autisnautics-1.21-<tag>-client.zip` by its versioned name, so one file per artifact is enough. `UPDATEFROMGITHUB.sh` greps the release API for `*serverpack.zip`, which the versioned asset still matches.

## [0.1.41]
- **The pack updates itself on launch.** `autis-updater.jar` sits in `minecraft/autis/`, and the launcher runs it as a pre-launch command. It reads the newest release tag from GitHub, compares it with `.autis/version.txt`, and when the release is newer downloads `Autisnautics-1.21-latest-client.zip` and applies it over the instance. That one file is the only thing fetched; no Modrinth or CurseForge requests. `mods/` becomes exactly the pack's set, jars dropped from the pack are backed up and removed, `config/`, `kubejs/`, `defaultconfigs/`, `resourcepacks/` and `shaderpacks/` are overwritten file by file, and every replaced file is copied to `.autis/backups/` first. `saves/`, `options.txt`, `servers.dat`, logs and `*.jar.disabled` are never written. A directory holding `pakku.json` is skipped, so the dev workspace cannot be overwritten.
- **The client zip is a new release asset.** `Autisnautics-1.21-<version>-client.zip` (and a stable `-latest-client.zip`) carries all 426 client jars plus the merged client overrides. WARNING: `-curseforge.zip` cannot be used for this: it holds a CurseForge manifest and only the 78 redistributable jars, so applying it leaves 272 mods missing.
- **Existing instances need one step.** The pre-launch command lives in `instance.cfg`, which is only written at import. An instance imported before this release keeps working as-is; run `autis-bootstrap.ps1` (Windows) or `autis-bootstrap.sh` from the release once with the launcher closed, or re-import the pack.

## [0.1.40]
- **Chain and lantern swing is back.** Fancy World Animations 1.3.7-patch.2 still never finishes a chain animation (`AbstractChainAnimation.isFinished` returns false), and `LanternAnimation.isLast` always returns true. A link whose block below was not a chain yet stays a rendering end, each end draws every block above it, and the quad list stays alive until the level pass returns. A live client filled the heap. `fwachainfix-1.0.1.jar` (`.pakku/overrides/mods/`, Git LFS) keeps one rendering end for a column of vertical chains and hanging lanterns, soul lanterns included. That end draws the column and flushes it before the next one. A settled swing reuses its poses until a block update or an entity in the column. The other links stay, so the vanilla model stays hidden. A broken or standing lantern is removed. `config/fwa.json` sets `chain_state` and `lantern_state` to `true`. The wind sway is still the stock sine. The mod is client-only and loads on a dedicated server without applying those hooks.
- **Glowing Emissive Ores Definitive Edition 0.4.0** (`GEO-v0.4.0-mc1.21.1.jar`, mod id `geo_mod`, client only, not in the server pack). Pinned in pakku on Modrinth and CurseForge. The NeoForge metadata requires Minecraft `1.21.1` and NeoForge `[1,)`, which this pack meets with NeoForge `21.1.265`. The newer GEODE 1.0.4 upload is a Fabric multiversion loader and does not load on NeoForge, so 0.4.0 is the latest NeoForge 1.21.1 build. Autisnautics Density Ores only replaces placed features, and Paxi has no ore texture pack, so GEO's emissive models do not replace that worldgen. Iris stays `iris-neoforge-1.8.14-beta.1+mc1.21.1`. That Iris build has a known Continuity bug that breaks emissive textures on items while a shader pack is enabled. Ore blocks are what GEO changes, and the documented shader workaround is turning Floodfill off.
- **NeoContinuity 3.0.0+0.0.1** (`continuity-3.0.0+0.0.1+1.21.1.neoforge-all.jar`, mod id `continuity`, client only, not in the server pack). GEO's glow needs one emissive provider. Fusion 1.3.16 and ConnectedTexturesMod 1.2.1+3 are already in the pack. GEO's Fusion option also needs the separate Glowing Emissive Ores - Fusion pack, which this pack does not use, and ConnectedTexturesMod does not provide the emissive format. NeoContinuity is the NeoForge 1.21.1 option that does. It requires Minecraft `[1.21.1,1.22)` and NeoForge `[21.1.0,)`. The later 3.0.1 files are for Minecraft 26.x only.

## [0.1.39]
- **Create Confectionery 1.1.3.b is back, unpatched, as a test.** `create-confectionery1.21.1_v1.1.3b.jar` is on the client and the server again, pinned in pakku on Modrinth and CurseForge. There is no patch and no mixin. It previously crashed the client at startup: Create's `RegisterClientExtensionsEvent` reported a duplicate client extension for `create:cardboard_helmet` from Registrate's ItemBuilder, and that jar was the only difference from a good launch. The file, Create `1.21.1-6.0.10`, and NeoForge `21.1.265` are the same as that crash. This release is here so that crash can be checked again.
- **The candy cane mix requires a mundane potion again.** `kubejs/server_scripts/recipes/create_confectionery.js` replaces `create_confectionery:candy_cane_recipe`. The jar's fluid ingredient is the old `fluid_stack` form, which Create still loads and which drops the potion components, so any `create:potion` would match. The replacement is 250 mB of a regular mundane potion, 2 sugar, and a slimeball, for 4 candy canes.
- **Angel blood sugar includes Create Confectionery sweets again.** The same food items as 0.1.09 are back on the sugar tags. Light: candy cane, marshmallow, gingerbread man, honey candy, and the four full chocolate bars. Sweet: gingerbread, hot chocolate, soothing hot chocolate, marshmallow on a stick, the four chocolate and caramel bars, and the glazed marshmallows and berries. Rich: the sixteen chocolate candies and caramelized marshmallows on a stick. `c:milk` still contains vanilla milk, which the chocolate mixes use.
- **Create Aeronautics: Transmission & Linkage 0.2.9** (`create_aeronautics_transmission_linkage-0.2.9.jar`, client and server, mod id `aeronautics_utility_objects`). Pinned in pakku on Modrinth. It needs Create `[6.0.10,)`, Sable `[2.0.0,)`, and Simulated `[1.3.0,)`, which this pack meets with Create `1.21.1-6.0.10`, Sable `2.0.6`, and Simulated `1.3.2` inside the Aeronautics bundle. Its crafts are left as shipped. The universal joint rod and the damping stress bearing sit with andesite. The hydraulic hinge, the hydraulic rod, and the brass-sheet joint use a brass casing or brass sheet and do not take an electron tube. The brass hinge, the brass universal joint, the hydraulic connection, the giant hydraulic rod, and the hydraulic regulator take a precision mechanism, and the regulator also takes electron tubes. None of them give out an electron tube, a precision mechanism, or one of the twelve gated brass machines.

## [0.1.38]
- **Andesite stays the vanilla half, and the electron tube is molten iron.** Andesite alloy is the crafting-table recipe again: two andesite and two iron nuggets, or two andesite and two zinc nuggets. An unheated mixer does the same. The algal-brick mix is not registered. A kinetic mechanism can be made by hand from a hammer, a cogwheel, andesite alloy, and a stripped log. The rope pulley takes wool again. The crafting-table electron tube is removed. The only tube is a spout fill: polished rose quartz and 10 mB of molten iron. Reach that without a crushing wheel: a millstone mills netherrack into cinder flour (`kubejs:milling/netherrack_cinder_flour`, one flour and a 50% second, 250 ticks), a press compacts an egg, sugar, and that flour into a blaze cake base, a spout pours 250 mB of lava to finish the cake, and a superheated mixer melts an iron ingot into 90 mB of molten iron. An empty blaze burner is netherrack and iron sheets, and flint and steel lights it. The deployer is an electron tube, an andesite casing, and a brass hand. The brass hand is andesite alloy and brass plates. Contraption controls are a tube, an andesite casing, and a button. Neither of those, and not the casting depot, is cut from an andesite or copper machine. A precision mechanism is the sequenced assembly `kubejs:precision_mechanism`: a kinetic mechanism, an electron tube deployed twice, then wire cutters. Twelve brass machines lose their crafting-table recipes and are cut from a brass machine: mechanical crafter, sequenced gearshift, rotation speed controller, mechanical arm, smart chute, clockwork bearing, elevator pulley, content observer, display link, brass tunnel, brass funnel, and stockpile switch. The steam engine stays a craft of andesite alloy, a copper block, and a gold plate.
- **The Create quests follow that chain.** Five new quests teach the iron nugget, the cogwheel, cinder flour, the blaze cake base, and the blaze cake. The old electron-tube checkmark is Molten Iron and waits on the cake. The crushing wheel moves into the brass age, ahead of A Source of Steel, because crushed raw iron needs a mechanical crafter. The gold machine stays in that chapter. Quest text that still said algal bricks, a gold-sheet brass hand, a deployer cut from the andesite machine, or a dried-kelp belt that does not work now names the recipes that are live. The diesel quest asks for a distillation controller. The grindstone drain is a checkmark, because that block has no craft. The levitite blend quest asks for a bucket of the fluid.

## [0.1.37]
- **The Undergarden floor is obsidian.** The dimension's bottom is the `minecraft:bedrock_floor` surface rule in `undergarden:undergarden` noise settings: bedrock from Y=-64, fading out by Y=-60. Immersive Portals rewrites every bedrock block to `undergarden:depthrock` while a chunk generates, so an existing floor is depthrock and the ceiling stays depthrock too. The Paxi datapack `Autisnautics Undergarden Floor` changes only that floor rule to `minecraft:obsidian`, so new chunks generate an obsidian floor and the roof rule is left alone. `undergardenfloor-1.0.0.jar` (`.pakku/overrides/mods/`, Git LFS) converts an already-generated chunk once, on load, in `undergarden:undergarden` only: Y=-64 through Y=-60, `minecraft:bedrock` and `undergarden:depthrock` become obsidian, then a saved chunk attachment skips that chunk forever. Dreadrock at Y=0 is a different layer and is not touched. The stack portal sits at Y=-65, just under this floor, so mining through it is the way down into infernalcross.

## [0.1.36]
- **The dimension stack screen opens again, so the portal fix from 0.1.35 can actually be applied.** `/portal dimension_stack` failed with *"The client failed to process a packet from server"*. Building the first entry widget runs `DimEntryWidget.<init>` -> `McHelper.getDimensionName` -> `O_O.getModName(namespace)`, and `getModName` is `FMLLoader.getLoadingModList().getModFileById(modId).getMods()...` with **no null check**, so any namespace that is not a mod id throws `NullPointerException` out of `getModFileById` before the method can return anything. `getDimensionName` only reaches that call when the dimension has no translation key, which is true for every datapack dimension, and five namespaces in this stack are datapacks: `oceanworld`, `dimension_of_caves`, `infinite_abyss`, `infernalcross` and `autisnautics`. The live crash was on `oceanworld`, the first entry, right after `Cannot load texture oceanworld:textures/dimension/deepsea.png`. New client-only companion mod `dimstackguard-1.0.0.jar` (`.pakku/client-overrides/mods/`, Git LFS) injects at the head of `O_O.getModName` and returns null when the namespace has no mod behind it. Returning null is the behaviour the caller was already written for — `getDimensionName` guards the result with `modName != null ? modName : namespace`, so a datapack dimension now reads as *"A dimension of oceanworld (oceanworld:deepsea)"* instead of taking the screen down. `MixinAudit` scans all 1322 classes in the IP jar and asserts both methods are display-only: `O_O.getModName` is called only by `McHelper`, and `McHelper.getDimensionName` only by `DimEntryWidget`. If a future build gives either one a caller that does real work, the build fails rather than shipping a guard that changes behaviour somewhere it should not. It also fails if `getModName` ever grows a null check of its own, since the guard would then be dead code.

## [0.1.35]
- **Origin damage powers apply to the damage types they name.** NeoOrigins' Origins-compat loader only understands three `damage_condition` types. `OriginsCompatPowerLoader.parseConditionedModifyDamageTaken` handles `origins:name`, `origins:type` and `origins:amount`, and leaves its `name`, `damageType` and `amountFilter` locals null for anything else. The handler it builds guards each filter with a null check and falls straight through to `setAmount(damageMath.apply(amount))`, so an unrecognised condition does not narrow the power at all: it applies to every incoming damage event. `origins:in_tag`, `origins:or`, `origins:and`, `origins:not`, `origins:fire` and `origins:projectile` are all unrecognised, and ten of the eleven `modify_damage_taken` powers in AutisOrigins used one of them. Only `fall_resistance`, which uses `origins:name`, behaved as written. Clockwork was the worst case: `hot_plates` (fire) and `clockwork_lightning` (lightning) both used `origins:in_tag`, both used `multiply_base_additive` 1.0, and `collapseDamageMath` turns that into multiplier `1.0 + 1.0 = 2.0`. Both handlers fire on the same `LivingIncomingDamageEvent`, so Clockwork took **4x damage from every source** instead of double fire and double lightning. All nine powers are rewritten to the native `neoorigins:modify_damage`, whose `CombatPowerEvents.matchesDamageType` accepts a vanilla msg id, a namespaced type id, a `#`-prefixed tag, or a comma-separated list of any of those, so the `or` conditions become comma-separated `damage_type` lists and stay single powers. `hot_plates` and `clockwork_lightning` are fire x2 and lightning x2 again; `oily_feathers` fire x1.6, `snail_ooze` fall x0.5, `cracked_glaze` explosion x2, `shatter_prone` fall/kinetic/mob melee/anvil x1.4, `thin_quills` projectile/mob+player melee x1.5, `flammable` fire x2, `danmaku_emulator` projectile x0.5. `ether__slaughter` is left alone: its `modify_damage_taken` has no `damage_condition` at all, so there was no condition to drop. Affected origins: clockwork, cactoid, daemon, duckborn, haniwa, hedgehog, snail.
- **Dimension stack portals sit outside the bottom and top blocks.** `DimStackInfo.apply` pairs adjacent entries and calls `createConnectionBetween`, which resolves each dimension's `topY` and `bottomY` and hands them to `VerticalConnectingPortal.createConnectingPortal`. With `flipped` false the connector is `floor`, and that method places the portal plane in the upper dimension at `upper.bottomY` and the arrival point in the lower dimension at `lower.topY`. Every `bottomY` was that dimension's `min_y`, so the plane sat on the bottom face of the bottom block and you had to break the floor and drop into the block's own space to cross it. Three `topY` values were `max_content - 1`, so you arrived inside the top block rather than on top of it. `bottomY` is now `min_y - 1` and `topY` is `max_content`: overworld -49 to -65, deepsea -64 to -65, cave -48 to -49, first_layer 0 to -1 and 127 to 128, otherside 0 to -1 and 127 to 128, undergarden -64 to -65, infernalcross -48 to -49 and 63 to 64, nether 0 to -1, molten_depths -64 to -65. Both 300s are kept: deepsea's 300 is exactly its `sea_level` in `oceanworld:deepwater`, so arriving there means arriving at the ocean surface, and `max_content` is 320, which would drop you at the top of the world instead. **This only takes effect once the existing dim stack portals are cleared** — `DimStackManagement.updateDimStackFromPresetInDedicatedServer` skips the preset when portals already exist, so a plain restart will not move them. Run `/portal dimension_stack` and apply.
- **Neodymium particles are throttled.** `dimension_of_caves:cave` includes the `alexscaves:magnetic_caves` biome, and that biome places `alexscaves:scarlet_magnetic_node` and `alexscaves:azure_magnetic_node` at `count` 25 each, so 50 node clusters per chunk. Every node runs `NeodymiumNodeBlock.animateTick`, which guards its spawn with `random.nextInt(1) == 0` — always true — so the particle spawns on every call. The particle is `MagneticOrbitParticle extends AbstractTrailParticle`: lifetime `50 + random(30)`, a 64-entry trail buffer, `sampleCount()` 20, and `getRenderType()` `ParticleRenderType.CUSTOM`. `CUSTOM` cannot batch with other particles, so each one costs its own texture bind and draw. A single node keeps 50-80 of them alive, each drawing about 20 quads, and across a magnetic caves chunk that is tens of thousands of unbatched quads in view. There is no config switch for it. New client-only companion mod `neodymiumguard-1.0.0.jar` (`.pakku/client-overrides/mods/`, Git LFS) cancels `animateTick` at HEAD unless a throttle allows it. Each node gets a fixed phase from its packed block position and spawns only when `(gameTime + phase) % divisor == 0`, so over any `divisor` ticks each node spawns exactly once and on any one tick about `1/divisor` of the nodes in view spawn. Default divisor 4; override with the `neodymiumguard.divisor` system property, where 1 restores the original behaviour. `MixinAudit` asserts against the real Alex's Caves bytecode that `animateTick` has no side effect other than the particle spawn, which is what makes cancelling at HEAD safe, and the build is hash-pinned to `alexscaves-2.0.10.jar`.

## [0.1.34]
- **Swinging chains and lanterns are off, and Fancy World Animations no longer freezes the client.** `config/fwa.json` sets `chain_state` and `lantern_state` to `false`. The mod's chain animation is never removed once it exists (`isFinished` always returns `false`) and every chain animation rebuilds render data for the whole chain, so one long chain multiplies into millions of `AnimationQuad` objects. A live client reached 162 million quads (5.2 GB) plus 27 million `Matrix4f`, `Matrix3f`, `AnimationBlockData` and `PoseStack.Pose` objects, filled the 16 GB heap, and left the JVM in a full GC every two seconds with the render thread stuck in `ChainAnimation.tick` — the client froze and never recovered. Doors, trapdoors, fence gates, levers, buttons, repeaters, redstone dust, cauldrons, composters, lecterns, campfires, jukeboxes, bells, chiseled bookshelves, big dripleaves, end portal frames, vaults, chests and hanging signs are unchanged; the chain and lantern swing is the only animation lost.
- **Fancy World Animations 1.3.4 → 1.3.7-patch.2** (Modrinth `fwa`, client). Adds the Scholar lectern crash fix, the modded-block render type fix, and the large-world performance work. It calls the Entity Culling versionless culling API, so it needs the Entity Culling bump below.
- **Entity Culling 1.11.3 → 1.12.1** (Modrinth/CurseForge `entityculling`, client). 1.12.1 adds the API Fancy World Animations 1.3.7 uses. With 1.11.3 the mod fails at client setup with `NoClassDefFoundError: dev/tr7zw/entityculling/versionless/api/EntityCullingAPIVersionless`, which leaves the mod state broken and surfaces later as a misleading `Mod 'iris' failed while registering config options` crash. Nowheel needs `>= 1.11.2` and All The Leaks only rejects `<= 1.6.7`, so both stay satisfied.
- **No Chat Reports and No Chat Restrictions ship as pack overrides.** Both jars (`.pakku/overrides/mods/`, client and server) are removed from the lock and from the CurseForge and Modrinth manifests. WARNING: neither tracks upstream any more; a new release means replacing the jar in `.pakku/overrides/mods/` by hand.

## [0.1.33]
- **Saved-data cache keeps a missing file.** Molten Sea 1.0.3 still uses a concurrent map, and it stores the null that `DimensionDataStorage.get` writes when the data file is absent. 1.0.2 rejected that null and crashed dedicated startup while Sable loaded sub-level occupancy. Autosave still does not throw `ConcurrentModificationException` when Immersive Petroleum generates reservoirs on C2ME workers. The 1.0.2 jar is removed.

## [0.1.32]
- **ItemPhysic is gone.** ItemPhysic 1.8.17 (`itemphysic`, `ItemPhysic_NEOFORGE_v1.8.17_mc1.21.1.jar`, both sides) is removed from the client and the server. Its drop and pickup packets have to be on the server, so it could not stay client-only. `config/itemphysic.json` and the default `key.pickup.item` binding are dropped. CreativeCore stays: AmbientSounds still requires it, and nothing else in the lock depended on ItemPhysic.
- **Saved-data cache is safe during a Chunky pregen.** Molten Sea 1.0.2 replaces `DimensionDataStorage`'s map with a concurrent one, so Immersive Petroleum reservoir generation on C2ME worker threads no longer throws `ConcurrentModificationException` out of the autosave. `tools/server/` has a systemd watchdog that force-restarts the server when a shutdown hangs, Java hits an out-of-memory error and stays up, or startup never prints Done.

## [0.1.31]
- **Island bodies follow the biome's ground, with stone strata everywhere else.** In the overworld, biomes whose Terralith ground is already a specific material (granite cliffs, basalt cliffs and volcanic peaks, calcite cliffs and amethyst, painted mountains, badlands and mesas, frozen cliffs, calderas, rocky mountains, scarlet mountains, and sandstone deserts) keep that material through the island, under the grass, dirt, or sand. Other biomes stay plain stone, with horizontal 6-block sheets of granite, andesite, diorite, tuff, calcite, deepslate, and Create limestone, scoria, and scorchia every 32 blocks from Y 208. Plain stone stays the common island stone. The size-64 island stone blobs are unchanged, and ores still replace the new blocks.

## [0.1.30]
- **Island-height stone blobs.** Andesite, diorite, granite, and tuff (2 attempts each) and Create limestone, scoria, and scorchia (1 each) generate as size-64 blobs from Y 190 to 600 in overworld biomes only. Terralith's ore caps and Create's disabled striated ores are left as they are.

## [0.1.29]
- **Clockwork metal heals again.** Inert Flesh is `neoorigins:no_natural_regen`, which only blocks food regeneration. The old `natural_regen_modifier` of 0 was applied to every heal, including swallowing an ingot or a nugget.
- **Haniwa Kiln-Slow only slows hunger-bar regen.** It no longer uses `natural_regen_modifier`, which halved every heal. Food regen is turned off and put back at about half the usual pace. Potions and other healing are left alone.

## [0.1.28]
- **No deep-water damage.** Haniwa Soft Clay, Clockwork Rust, and the Hedgehog's 1-heart-per-second drowning are gone. Hedgehogs have three fewer hearts, and melee hits and projectiles deal 50% more. Haniwa have two fewer hearts, and explosions deal double. Clockwork takes double fire damage and swings 25% slower. Snail salt is unchanged.
- **Origins pass, and a Clockwork.** Descriptions on the AutisOrigins say how an active power is used and which pack default key it is: NeoOrigins Skill 1 is F6, Skill 2 is unbound, Use is right-click, Sneak is Left Shift. Duckborn feathers burn hotter and the waddle is slower. Haniwa heal at half rate. Khajiit hit 20% lighter. Snails keep the salt, the crawl, and the double experience cost, and the shell, the mucus, and a soft landing are the upside. Clockwork (`autisorigins:clockwork`) has two bars of natural armor, does not hunger, and does not drown. Food does not heal them. An ingot restores 5 hearts and a nugget restores half a heart, both on Use. They move 15% slower, and lightning damage is doubled. The Autist is unchanged.

## [0.1.27]
- Custom Voxy portal-LOD build **ipa10y** → **ipa10z** (`.pakku/overrides/mods/voxy-0.2.17-alpha-sodium08-portal-lods-ipa10z.jar`, client and server). ipa10y crashed on join because `AsyncNodeManager.<clinit>` had a stack map that put `Object` where a `Throwable` was required. That class, `NodeManager`, `RenderGenerationService`, and `VoxyClientInstance` are restored from the ipa10h bytes. Terrain-sync stays unregistered. The tint guard and portal LODs stay. The ipa10y jar is removed.

## [0.1.26]
- Custom Voxy portal-LOD build **ipa10x** → **ipa10y** (`.pakku/overrides/mods/voxy-0.2.17-alpha-sodium08-portal-lods-ipa10y.jar`, client and server). Terrain-sync network streaming is disabled on both sides: no payload registration, no server walker or transport, and no client apply, coverage, or visibility hook. Local chunk ingest and portal LOD rendering stay. The ipa10x jar is removed.

## [0.1.25]
- Custom Voxy portal-LOD build **ipa10w** → **ipa10x** (`.pakku/overrides/mods/voxy-0.2.17-alpha-sodium08-portal-lods-ipa10x.jar`, client and server). A write into a section the renderer is not watching now rebuilds the nearest watched ancestor, so LOD terrain keeps appearing while the player stands still. The 5-second client line reports geometry currently resident, sections submitted to the draw by LOD level, and applied columns that still have no geometry. zstd protocol 3, the 1 MiB cap, and off-thread apply stay. The ipa10w jar is removed.

## [0.1.24]
- Custom Voxy portal-LOD build **ipa10v** → **ipa10w** (`.pakku/overrides/mods/voxy-0.2.17-alpha-sodium08-portal-lods-ipa10w.jar`, client and server). A completing ack now marks the column held, so a later ring restart skips columns the client already applied. Coverage reads the live player instead of a reflective lookup that always looked empty. Every radius drop logs `ring reset`. The client line counts mesh requests, completed meshes, GPU uploads, tracker inserts, nodes drawn, and the farthest ring. zstd protocol 3, the 1 MiB cap, and off-thread apply stay. The ipa10v jar is removed.

## [0.1.23]
- Custom Voxy portal-LOD build **ipa10u** → **ipa10v** (`.pakku/overrides/mods/voxy-0.2.17-alpha-sodium08-portal-lods-ipa10v.jar`, client and server). A column is held only after the client acks it, so a ring reset no longer skips columns the client never applied. A stationary player does not restart the ring, and a pause always logs a cause. The client prints a `[terrain-sync][client]` line every 5 seconds, and coverage scans sections still in memory. zstd protocol 3, the 1 MiB cap, and off-thread apply stay. The ipa10u jar is removed.

## [0.1.22]
- Custom Voxy portal-LOD build **ipa10t** → **ipa10u** (`.pakku/overrides/mods/voxy-0.2.17-alpha-sodium08-portal-lods-ipa10u.jar`, client and server). A raw section starts with voxel protocol byte 2, which the client treated as a deflate frame and dropped, so `TerrainApplyQueue.offer` threw `Terrain count outside bounds` on every batch. Failed frames are kept, empty or oversized batches are rejected before the render thread, and a column that fails 32 sends is deferred for the next pass instead of abandoned. zstd protocol 3, the 1 MiB cap, and off-thread apply stay. The ipa10t jar is removed.

## [0.1.21]
- Custom Voxy portal-LOD build **ipa10s** → **ipa10t** (`.pakku/overrides/mods/voxy-0.2.17-alpha-sodium08-portal-lods-ipa10t.jar`, client and server). Section decode and `WorldUpdater.insertUpdate` stay on `voxy-terrain-apply`, off the render thread. The client holds at most 48 batches or 8 MiB and acks a batch when it has been applied, so a slow client pushes back on the server window. zstd protocol 3 and the 1 MiB player byte cap stay. `acceptLevel` still returns a `ClientLevel`. The ipa10s jar is removed.
- Custom Voxy portal-LOD build **ipa10r** → **ipa10s** (`.pakku/overrides/mods/voxy-0.2.17-alpha-sodium08-portal-lods-ipa10s.jar`, client and server). The reliable queue was sending two frames per tick and the client applied them on the render thread, so a standing player got about 2.3 columns per second and the ring sat on `waiting`. Applies now run on `voxy-terrain-apply` and write into the render engine. A server-thread stall longer than two seconds no longer resets the ring. zstd protocol 3 and the 1 MiB player byte cap stay. `acceptLevel` still returns a `ClientLevel`. The ipa10r jar is removed.

## [0.1.20]
- Custom Voxy portal-LOD build **ipa10q** → **ipa10r** (`.pakku/overrides/mods/voxy-0.2.17-alpha-sodium08-portal-lods-ipa10r.jar`, client and server). The per-player terrain byte budget is `server_terrain_sync_player_bytes_per_tick` (default 1 MiB per tick, allowed 64 KiB..8 MiB). Hello protocol 3 frames each section with zstd, counted against that budget after compression and compressed on the worker pool. Protocol 2 clients still receive raw sections. `acceptLevel` still returns a `ClientLevel`. The ipa10q jar is removed.

## [0.1.19]
- Custom Voxy portal-LOD build **ipa10p1** → **ipa10q** (`.pakku/overrides/mods/voxy-0.2.17-alpha-sodium08-portal-lods-ipa10q.jar`, client and server). Generated columns are read on the chunk IO worker and voxelized on a two-thread pool. The server tick only offers finished columns, nearest first, and still sends one column when the average tick is over 40 ms. `acceptLevel` still returns a `ClientLevel`. The ipa10p1 jar is removed.

## [0.1.18]
- Custom Voxy portal-LOD build **ipa10p** → **ipa10p1** (`.pakku/overrides/mods/voxy-0.2.17-alpha-sodium08-portal-lods-ipa10p1.jar`, client and server). ipa10p crashed the client on startup with `java.lang.VerifyError` in `TerrainSyncClientHandler.tickDrainApplyQueue`: `player.level()` is a `Level`, and the apply path calls `ClientLevel.registryAccess`. The player's own level is now taken as a `ClientLevel`. A packet for that world is still applied while Immersive Portals has swapped the render level, and a packet for any other world is still dropped. The ipa10p jar is removed.

## [0.1.17]
- Custom Voxy portal-LOD build **ipa10o** → **ipa10p** (`.pakku/overrides/mods/voxy-0.2.17-alpha-sodium08-portal-lods-ipa10p.jar`, client and server). A quiet server sends up to 32 columns per tick instead of one, and still sends one when the average tick is over 40 ms. Coverage keeps scanning until the local Voxy storage exists, and the client debug line `[terrain-sync-client]` follows `server_terrain_sync_debug`. A packet for the player's world is applied while Immersive Portals has swapped the render level. The ipa10o jar is removed.
- Custom Voxy portal-LOD build **ipa10n** → **ipa10o** (`.pakku/overrides/mods/voxy-0.2.17-alpha-sodium08-portal-lods-ipa10o.jar`, client and server). A saved chunk that produces no LOD no longer parks the ring. The walker was stopping about three rings out, on the first column past the loaded chunks, and only continued when the player changed chunk. The ipa10n jar is removed.
- **The welcome chapter reads as a tutorial.** The opening quests are retitled Autisnautics, Exploration, The Magic Mods, Create and the Tech Mods, Multiplayer, and What Is In This Book. The same text is rewritten in plain tutorial voice in English, Spanish, French, Portuguese, Russian, and Chinese (`config/ftbquests/quests/lang/en_us.snbt` and `kubejs/assets/ftbquests/lang/`).

## [0.1.16]
- **End flashes stay in the End.** In the overworld, "End Flash rumbles" (`minecraft:weather.end_flash`) was playing every few seconds from a changing direction, with no portal in the world. Immersive Portals: Aeronautics 2.8.17 builds a background `ClientLevel` for every dimension at login, including `minecraft:the_end`, and `ClientWorldLoader.tickRemoteWorld` ticks it inside `withSwitchedWorld`, which points `Minecraft.level` at that hidden level for the tick. VanillaBackport 1.2.2's `ClientLevelMixin.vb$tick` then calls `EndFlashRenderer.tick` for every End client level, and that plays the sound on the shared sound manager. **End Flash Guard 1.0.0** (client only, `.pakku/client-overrides/mods/endflashguard-1.0.0.jar`) cancels that tick unless the level is the one remembered from a tick that was not switched, and it cancels `EndFlashRenderer.render` and `calculateLightIntensity` unless `Minecraft.level` is still that remembered level. A portal render swaps `Minecraft.level` without setting the switched flag, so the sky flash and the light change follow the same rule. The real End still flashes. The jar is not in the server mods folder. Remove it to revert. Source is `companion-mods/end-flash-guard`.
- Custom Voxy portal-LOD build **ipa10m** → **ipa10n** (`.pakku/overrides/mods/voxy-0.2.17-alpha-sodium08-portal-lods-ipa10n.jar`, client and server). The client reports lod columns it already has, including ones it built locally, as `voxy:column_coverage`. Each packet is one 32×32 region, 128 bitmap bytes plus the two region coordinates. Hello is unchanged, and a peer without the new packet still streams. A chunk the server reloads is not put back by a later report. The ipa10m jar is removed.
- Custom Voxy portal-LOD build **ipa10l** → **ipa10m**. LOD columns start on the view-distance square instead of one chunk outside it. A noted chunk that is not on disk no longer holds the ring, so saved columns further out are still sent. Columns already given to that player are skipped before voxelizing, and those skips do not use the one-send tick budget. `server_terrain_sync_debug` in `config/voxy-config.json` is off by default; set it true for a summary every few seconds (ring, max radius, sent, skipped, client-reported columns, and why the walker is waiting). The ipa10l jar is removed.
- **A dropped levitite item no longer jitters in place.** `kubejs/startup_scripts/autisnautics_levitite.js` looks up `aeronautics:levitating` inside `ItemEvents.modification`, after registries exist, and removes it from `aeronautics:levitite` and `aeronautics:pearlescent_levitite` on both sides. Aeronautics' item-entity mixin floats a stack only when that component is present, on the client and the server. The 0.1.15 strip captured the component type while KubeJS was still starting. A client that had not registered it yet kept the default. The server sent an empty component patch, and the client put the component back from its own item prototype, so the client hovered while the server fell and position packets snapped the item back and forth. Levitite item entities also lose the component when they join a level, and on the client again before each tick. Motion and gravity are not written. End stone powder, music discs, and the cloud-skipper converter still have the component. A full game restart is needed for a startup script.

## [0.1.15]
- Custom Voxy portal-LOD build **ipa10k** → **ipa10l** (`.pakku/overrides/mods/voxy-0.2.17-alpha-sodium08-portal-lods-ipa10l.jar`, client and server). Chunk loads no longer push LOD packets. The server records the chunk and the square-ring walker is the only sender, nearest ring first, including one chunk per tick while the server is over 40 ms. A failed send stays on that cell and is retried; after 32 failures the cell is skipped and logged once. A chunk that was cancelled after four nacks, four timeouts, or a status-2 ack is put back in the set. A retried packet goes to the front of that player's queue. The send caps are unchanged. The ipa10k jar is removed.
- **The spawn structure is editable in survival.** `config/serilum/starterstructure.json` sets `protectStructureBlocks` to `false`. Starter Structure placed the spawn island from `config/serilum/starterstructure/schematics/skyview_house.schem` and wrote every placed block to `world/data/starterstructure/protection/overworld/`. With protection on, a break in survival was cancelled on the server, so the block broke on the client and snapped back with no chat line, while `playersInCreativeModeIgnoreProtection = true` let creative players edit the same blocks. No claim is involved: Open Parties and Claims has no claims in the world (the `player-claims` files hold only empty per-player records for Server, Expiration, Phantomewzik, and validpoint, so the dark blue area on the map is not a claim either), FTB Chunks is not in the pack, and `spawn-protection` in `server.properties` is 0. `protectSpawnedEntities` stays true. The recorded block list stays on disk, and the mod does not read it while the option is off.
- **Levitite stacks fall again, including block drops.** `kubejs/startup_scripts/autisnautics_levitite.js` removes the `aeronautics:levitating` component from `aeronautics:levitite` and `aeronautics:pearlescent_levitite` in `ItemEvents.modification`, so a new stack has normal gravity and Aeronautics' item-entity mixin has nothing left to float. The 0.1.14 change left the component in place and relied on the mod's mixin. The pack's item-tick and item-join listeners stay removed, the block still drops `aeronautics:levitite`, and a full game restart is needed for a startup script.

## [0.1.14]
- **Levitite keeps Aeronautics' float.** 0.1.13 took the `aeronautics:levitating` component off levitite and pearlescent levitite. That part is undone. `kubejs/startup_scripts/autisnautics_levitite.js` still has no item-tick or item-join listener, so the pack does not cancel gravity or push the stack upward. The items keep the component Create Aeronautics registers, and that mod's item-entity mixin is the float. The block still drops `aeronautics:levitite`.
- **The grapple shoots 64 blocks.** In `config/adventurers_harness-server.toml`, `[grapple] range` is 64. That file is the pack `config` override, so the client and the server pack both get it. There is no second copy under server overrides or `defaultconfigs`. The fighting reach stays 4.5.

## [0.1.13]
- **Mined levitite drops as a normal item.** `kubejs/startup_scripts/autisnautics_levitite.js` no longer cancels gravity on the item entity or pushes the stack upward every tick, and levitite and pearlescent levitite lose the `aeronautics:levitating` component, so Aeronautics' item-entity mixin leaves gravity alone. The float had two sources and neither was a config switch. The levitite block still drops `aeronautics:levitite`, and a full game restart is needed for the startup script.
- **Analog Audio's two binaries ship with the pack.** AnalogLib downloads FFmpeg and yt-dlp into `.analoglib/bin` on the first cassette or radio, about 116 MB, and it rejects anything it finds there unless `ffmpeg --version` says 6.0 or newer and `yt-dlp --version` says 2026.07.04 or newer. `pakku.json` now lists `ffmpeg.exe` (9.0.1, gyan essentials build) and `yt-dlp.exe` (2026.08.19) under `client_overrides`, so they land in `overrides/.analoglib/bin/` in the CurseForge zip and the mod finds them before it looks at the network. Only the client zip carries them; the serverpack does not, because the client does the download and uploads the result to the server's file server. `.analoglib/` is still ignored apart from those two files, and both go to Git LFS. yt-dlp ages out when YouTube changes, so it needs a bump each release.
- **The Create: Deep Seas photosensitivity warning never shows.** The mod opens `DeepSeasSafetyScreen` over the title screen, the Photosensitivity Warning with its "I am photosensitive or epileptic" box, until `safetyScreenSeen` is set in `config/create_submarine_client_state.json`. The pack now ships that file with `safetyScreenSeen = true`. The warning is the only thing removed: `photosensitiveMode` and `alarmSteadyLight` stay false, so the Industrial Alarm keeps its coloured flashing light and still blinks while it sounds. `disableStartupScreens = true` already bypasses the same screen, and the state file covers the case where that is set back to false.

## [0.1.12]
- **Original vanilla and mod recipes work again.** KubeJS leaves them in place, and the pack's crafts stay as extra options, including `kubejs:brass_hand_gold`, `kubejs:stock_link_lead`, and `kubejs:portal_linker_machine`. Ore smelting and blasting, Create's andesite alloy and machines, Thermal alloys, Immersive Engineering hammer crushing, and Tinkers ore melting are back. Removals that fix dupes, pattern conflicts, and broken recipes stay: Quark's raw-ore iron and gold smelt, chainmail melted into steel, the Farmer's Delight knife clash with Rechiseled, slag glass and the slag brick, the JAOPCA wood and salt storage blocks, NuclearCraft grinding pearls into enderium dust, JAOPCA netherite scrap and molten coal, the duplicate steel nugget recipe, paper and bamboo rolling, and the duplicate autocannon copper sheet.
- **Spore infected spawn only on snowy land, and half as often.** `config/spore-startup.toml` is the pack `config` override, so the client and the server pack both get this file. There is no second copy under `defaultconfigs`. NeoForge 21.1.265 has the biome tag `c:is_snowy` (snowy plains, ice spikes, snowy taiga, grove, snowy slopes, jagged peaks, frozen peaks, and snowy beach, plus an optional `forge:is_snowy`). Spore matches each entry as a biome tag or a biome id, and the blacklist is checked first. The blacklist is `minecraft:deep_dark`, `c:is_ocean`, `c:is_deep_ocean`, `c:is_beach`, and `c:is_river`, so frozen oceans, frozen rivers, and snowy beaches stay empty. World-spawn weights are halved and rounded down, and the group sizes are the same: human 40 (2–5), drowned 5 (1–2), pillager 20 (1–3), villager 35 (1–3), player 10 (1–2), wanderer 12 (1–2), witch 12 (1–2), diseased villager 5 (1–2). Daytime spawning stays off. Laboratory structure spawns are unchanged.

## [0.1.11]
- **The client server list includes Invalid's Server.** Desired Servers 1.6.0 is client-only. On startup it appends `Invalid's Server` (`mc.invalserb.com`) when that name and address are not already in `servers.dat`. Other entries stay. Deleting that entry brings it back on the next launch. The list is `.pakku/client-overrides/config/desiredservers/desiredservers.json`, so the server pack does not get the mod or the file. A shipped `servers.dat` was not used: Default Options only copies one when the player has no list, and putting the file in client overrides would replace the whole list on update.
- **Pack server properties match the live server.** `.pakku/server-overrides/server.properties` is the copy the server pack installs. The 0.1.08 updater was writing that file over CT109, which put port 25569, `online-mode=true`, and `max-tick-time=60000` back. `server-port` and `query.port` are 25565, `online-mode` is false, and `max-tick-time` is 120000. `generate-structures` stays true.
- **No natural mobs within 128 blocks of overworld X=0, Z=0.** The old zone was 64 blocks around the shared world spawn. Live spawn is 62, 489, 41, about 74 blocks from the origin, so the starter island was outside that circle. Center and radius are the constants at the top of `kubejs/server_scripts/spawn_safezone.js`. Height is ignored. The other gap is the event. On NeoForge 21.1.265, `FinalizeSpawnEvent` (KubeJS `checkSpawn`) is posted for vanilla spawners and trial spawners. Natural spawns, chunk generation, phantoms, patrols, raids, and structure placement call `Mob.finalizeSpawn` and then `addFreshEntity` without posting it, and the natural spawner does not read `isSpawnCancelled()`. Those joins are now cancelled in the zone when the mob was not loaded from a chunk, is not Cobblemon, and its spawn type is not a spawner, trial spawner, spawn egg, command, dispenser, bucket, breeding, conversion, mob-summoned, or silverfish broken out of a block. A mob added with no spawn type is treated as natural. That covers mods that call `addFreshEntity` and skip `finalizeSpawn`. Cobblemon stays exempt, because wild spawns use `NATURAL` and cancelling that would stop pastures. Mobs already saved in the chunks are left in place.

## [0.1.10]
- **Create Confectionery is removed.** 1.1.3.b crashed the client at startup. Create's `RegisterClientExtensionsEvent` reported a duplicate client extension for `create:cardboard_helmet` from Registrate's ItemBuilder, and the only difference from a good launch was that jar. It is out of `pakku.json` and `pakku-lock.json`. `kubejs/server_scripts/recipes/create_confectionery.js` is deleted. The angel sugar tags no longer list `create_confectionery` items. The `c:milk` tag stays: `minecraft:milk` and `minecraft:flowing_milk` are still in it, so Create's chocolate and tea mixes can take vanilla milk.

## [0.1.09]
- **Create Confectionery 1.1.3.b** (`create-confectionery1.21.1_v1.1.3b.jar`, client and server). Locked in pakku on Modrinth and CurseForge, pinned so it stays on this file. The jar requires Create `[0,)`, NeoForge `[21.1.65,)`, and Minecraft `1.21.1`, which covers Create `1.21.1-6.0.10` and NeoForge `21.1.265`.
- **Angel blood sugar includes Create Confectionery sweets.** Item ids were read from the jar. Each one below has a food component, so sugar is granted when the use finishes. Light (+150): candy cane, marshmallow, gingerbread man, honey candy, and the four full chocolate bars (each bite is nutrition 2, and the bar has 16 durability). Sweet (+280): gingerbread, hot chocolate, soothing hot chocolate, marshmallow on a stick, the four chocolate and caramel bars, and the glazed marshmallows and berries. Rich (+500): the sixteen chocolate candies and caramelized marshmallows on a stick. Hot chocolate and soothing hot chocolate are drinks with a food component, so finishing the drink counts. Chocolate, caramel, gingerbread, and candy-cane blocks, and the chocolate and caramel buckets, are not food. Candy cane tools are left out. Gingerdough, cocoa powder, cocoa butter, and crushed cocoa are ingredients.
- **Milk mixes can use vanilla milk.** `c:milk` had no fluids, so the dark, white, ruby, and hot chocolate mixes, and Create's own chocolate and tea mixes, could not take milk. `kubejs/server_scripts/tags.js` adds `minecraft:milk` and `minecraft:flowing_milk`.
- **The candy cane mix requires a mundane potion.** The jar's old fluid ingredient dropped the potion components, so any `create:potion` matched. `kubejs/server_scripts/recipes/create_confectionery.js` replaces that mix: 250 mB of regular mundane potion, 2 sugar, and a slimeball, for 4 candy canes.

## [0.1.08]
- **Three backups, and the updater keeps three override copies.** Simple Backups `backupsToKeep` in `config/simplebackups-common.toml` is 3. That file is the pack `config` override, so a serverpack deploy does not put 10 back. `UPDATEFROMGITHUB.sh` (shipped from `.pakku/server-overrides/`) still writes `overrides_backup_<timestamp>` before it replaces config, kubejs, and mods, then deletes older copies of those directories until three remain. `preserved_local_*` is left alone.
- **Angel sugar is granted when the item is used up.** Sugary food was listening for `food_eaten`. NeoOrigins 2.2.38 fires that on `LivingEntityUseItemEvent.Start`, so a right-click added blood sugar before the bite finished and letting go left the item in hand. `sugar_replenishment_food` now listens for `food_finished`, which fires when a food use completes and the item is consumed. Light, sweet, and rich amounts stay 150, 280, and 500. Raw sugar and the Supplementaries sugar cube are not foods: the use still consumes one item and the cooldown is 10 ticks. The `add_sugar` command is still the debug refill.
- **No natural mobs within 64 blocks of overworld world spawn.** `kubejs/server_scripts/spawn_safezone.js` cancels `FinalizeSpawnEvent` inside 64 blocks horizontally of the overworld shared spawn (`/setworldspawn`), ignoring height. That covers natural, chunk generation, structure, patrol, raid/event, jockey, and reinforcement. Spawners, trial spawners, spawn eggs, commands, dispensers, buckets, breeding, conversion, mob-summoned, and silverfish broken out of a block still spawn. Cobblemon entities are exempt, because wild Cobblemon calls `finalizeSpawn` with `NATURAL` and a blanket cancel would also stop pastures. Mobs already in the world are not removed. Other dimensions, including the Deepsea, are unchanged.

## [0.1.07]
- **Angel sugar withdrawal clears when blood sugar comes back.** Running out of blood sugar still applies withdrawal, and eating so sugar is above 0 now removes it on the next tick, including after a relog or a death. The old power was `origins:stacking_status_effect`. NeoOrigins 2.2.38 turns that into `neoorigins:persistent_effect` and moves the sugar check onto a power gate, so the effects are applied at infinite duration and the power stops ticking once sugar rises, which left the slow and the FOV zoom on. `sugar_withdrawal` is now a native persistent effect with `toggleable: false` and the `sugar <= 0` check as its own condition, so it keeps ticking and clears the effects as soon as sugar is above 0. The same stuck-effect path is fixed on Featherlight (Slowness II while wearing armor heavier than chainmail) and Empty Mask (weakness, fragility, and grievous while the head slot is filled). Flight levitation was already a native persistent effect and still drops when the toggle turns off.
- **Sugar withdrawal slow is Slowness II.** The slowness amplifier is 1. Weakness and mining fatigue stay at amplifier 4, and hunger stays at amplifier 0.

## [0.1.06]
- **Origins pass for the 13 AutisOrigins.** Bundled NeoOrigins origins and classes stay off in `config/neoorigins/content.toml`. Broken power references now point at things this pack loads: Forge reach, gravity, and step height are the 1.21.1 `minecraft:generic` and `minecraft:player` attributes; Modern Foundry (the Tinkers port) keeps bounce, magnetic, jump boost, extra jump, mining speed, ender slime balls, and cheese under `modernfoundry:`; the martian raptor is `stellaris:martian_raptor`; NuclearCraft sodium and the feral ghoul use `nuclearcraftneohaul`; thermal elementals, the rats plague effect, and the rats mask items are gone. Accursed is no longer only a quest hook: Spite (+20% damage dealt), Damned Endurance (+4 max health), and Grave Sight, with Cursed Hunger (1.4× exhaustion) and Brittle Soul (+25% magic damage taken). The hidden quest callback still completes `22107772A91372B0` and still does not give the ring. Duckborn lays an egg on waking in daytime (`autisorigins:lay_eggs`); webbed feet add swim speed and cost 10% land speed; undead hatred is +25% dealt and taken against undead. Khajiit pounce and scare creepers are real powers. Hedgehogs no longer spend hunger while sprinting, and not sprinting still burns extra. Blobbians gain no experience. The snail shell is +2 armor and some knockback resistance, and still only accepts a chestpiece. Snail salt is Galosphere pink salt plus real NuclearCraft NeoHaul sodium items and fluids. Ether disease reads the NeoOrigins origin attachment, so mutations can grant and revoke again. The alchemist icon is `createbigcannons:gas_mask`. Angel flight is unchanged: it still starts off, and NeoOrigins Skill 1 is still F6.
- **Angel blood sugar comes from sugary food.** Eating uses four disjoint item tags under `autisorigins:sugary_foods`. Raw sugar and the Supplementaries sugar cube, used from the hand, add 80. Cookies, sweet berries, Cobblemon berries, and small candy (`autisorigins:sugary_light`, 108 items) add 150. Candy, jam, jello, soda, pie slices, chocolate, honey, and mochi (`autisorigins:sugary_sweet`, 138 items) add 280. Whole cakes, pies, and the pancake (`autisorigins:sugary_rich`, 20 items) add 500. Flight still spends 10 sugar every 5 ticks out of a 1000 pool, so a cake is about 12 seconds and a cookie is about 4. Glow berries, Cobblemon EV and exp candies, savory pies, and blaze cakes are not in the tags.
- **Autist is the vanilla origin.** The five powers added in the origins pass (Brown Brick Affinity, Configurator's Eye, Pack Stamina, Sedentary, Analysis Paralysis) are removed. The only power is the canned-food start item. The description says this origin has no extra powers and no drawbacks, and plays like normal Minecraft.

## [0.1.05]
- **Portal render guard 1.0.1** (client only, `.pakku/client-overrides/mods/portalrenderguard-1.0.1.jar`, the 1.0.0 jar is removed). The 1.0.0 restore wrote raw GL after `drawPortalAreaWithFramebuffer` had already updated GlStateManager. That copy calls `_depthMask(true)`, `_colorMask`, `_enableDepthTest`, and `_viewport`, and those setters skip the driver call when the cache already matches. A translucent pass leaves the depth mask false. The copy sets the cache to true, the raw restore put the driver back to false, and the next pass that asked for a true depth mask did not call `glDepthMask`. 1.0.1 puts the saved state back through GlStateManager and flips each cached value first, so the cache and the driver both land on what was saved. The portal clip shift is gone. `activeClipEquation` is `FrontClipping.getActiveClipPlaneEquationBeforeModelView`, which is `n·(x - camera) + c`, and `blit_texture_depth_cutout.frag` unprojects with `inverse(projection * modelView)` where that modelView is Sodium's camera pose, so the point is already in that space. 1.0.0 looked up `Minecraft.gameRenderer()`; that member is a field (`public final GameRenderer gameRenderer`), so the shift never ran. Applying it would move the plane off the portal. `compatibilityRenderMode` stays true. The jar stays in client-overrides, not the server mods folder. Remove the jar to revert. Source is `companion-mods/portal-render-guard`.

## [0.1.04]
- **Portal Linker 1.2.0** (`.pakku/overrides/mods/portallinker-1.2.0.jar`, the 1.1.0 jar is removed). The linker craft is a column: crying obsidian, an enderium machine, an eye of ender. The machine is consumed. That is the chapter 3 ender-age gate, an ender casing around an abstruse mechanism (`kubejs/server_scripts/recipes/chapters/chapter_3.js`), and the abstruse mechanism is the heated mix of an inductive mechanism, an ender pearl, and chorus fruit just above it. `kubejs/server_scripts/recipes/portal_linker.js` has `GATE` true and re-adds that column with the machine item. The jar recipe uses the tag `portal_linker:linker_gate`, whose only entry is `kubejs:enderium_machine`. The old crying-obsidian / eye / crying-obsidian column no longer crafts. There is no Portal Linker quest, so no quest text changed.
- **Frames take four diamond blocks.** The corners are diamond blocks (`frames.cornerBlock`, tag `portal_linker:portal_corners`). The other frame blocks stay crying obsidian (`frames.frameBlock`). One frame is 4 diamond blocks at every size: 2×3 is 4 diamond and 10 crying obsidian, 5×5 is 4 and 20, 32×32 is 4 and 128. A full diamond ring at 32×32 would be 132 diamond blocks, so the corners are the diamond cost. A link already saved under 1.1.0 keeps working on crying obsidian until a frame block is broken. New crying-obsidian frames are refused. Saved data from 1.1.0 still loads.

## [0.1.03]
- **Portal Linker 1.1.0** (`.pakku/overrides/mods/portallinker-1.1.0.jar`, the 1.0.0 jar is removed). Two standing frames were coming out upside down. Immersive Portals' positive-X basis puts world-up on the portal's width axis, and `adjustRotationToConnect` then turns 180° around that horizontal axis, so an east-west frame rolls the view and the controls. South-facing frames happened to use world-up and only yawed. Vertical frames now keep world-up as height, flat frames use a fixed basis whose front is up, and the link uses Immersive Portals' own `computeDeltaTransformation` (a yaw when both frames stand). A standing frame linked to a flat one also turns 180° about world up, so walking off the floor into the standing frame stays upright. The default exit is upright, out the front of the destination, and the turn matches the two facings. A 3×5 still matches a 5×3, and nothing is scaled. **The 1.1.0 jar is required on clients.** The upright-link fix and the exit picker are in that jar; a client still on 1.0.0 will not match the server.
- **The linker picks the exit.** Sneak-scroll (scroll up next, scroll down previous) sets the mode for the next link and does not move the hotbar. The action bar and the tooltip say which: out the front, upright; out the back, upright; rolled 90°; rolled 180°; rolled 270°; flipped. Sneak-use on a linked frame cycles that link. Sneak-use in the air, or on a block that is not a link, still forgets the stored frame and keeps the mode on the item. The mode is stored on the link in the overworld saved data. Links from 1.0.0 come back as out the front once their portals load. Ships stay refused, and claims are unchanged.
- **Terrain next to a portal stays drawn.** `compatibilityRenderMode` in `config/immersive_portals.json` is false → true. The stencil portal renderer paints a full-screen fog triangle while drawing the other side, and it only stays inside the portal if the stencil test is still on. Voxy's LOD pass (`AbstractRenderPipeline.finish` and `transformBlitDepth`) turns that test off during the solid chunk pass, which is earlier in the frame, and Immersive Portals never turns it back on before the triangle. With the test off, the triangle covers the whole screen, including blocks next to the player, in any look direction that actually renders a portal. Compatibility mode draws the portal view into its own framebuffer and copies that onto the portal. `maxPortalLayer` is already 1, so this does not give up a nested view the pack was rendering. Sodium occlusion culling, fog occlusion, block-face culling, and the no-error GL context are unchanged. Set `compatibilityRenderMode` back to false if a portal view itself is wrong.
- **Angel flight turns off when the sugar runs out.** NeoOrigins 2.2.38 treats a missing `active` field as on, so Envy of Flight stayed in levitation after the sugar hit zero. The toggle now starts inactive. Sugar hitting zero, or sneaking, turns it off and drops the effect. **Bind NeoOrigins Skill 1 to F6.** That is the pack default for a new client (`key.neoorigins.skill_1` in `config/defaultoptions/keybindings.txt`), and it is the key Envy of Flight uses. An existing client keeps its old `options.txt`, so that bind has to be set by hand.
- **Overworld structures no longer generate, except the stronghold that reaches the End.** Structurify disables the vanilla overworld sets (villages, outposts, mansions, mineshafts, ancient cities, trial chambers, trail ruins, temples, monuments, shipwrecks, ruined portals, and the rest) and the modded ones that place in overworld biomes (Terralith, Modern Foundry's overworld islands, Cobblemon habitats and ruins, Explorify, Alex's Caves, Spore, and the others). YUNG's Better Strongholds stays on: that mod already blocks the vanilla stronghold type, and eyes of ender locate `betterstrongholds:stronghold`. Nether and End structures are unchanged, including the nether ruined portal and Modern Foundry's nether and end islands. `autisnautics:wafer_maze` and the molten calderas are unchanged. `generate-structures` stays true. Stellaris meteors are limited to moon biomes.

## [0.1.02]
- **First join gives a small kit.** `kubejs/server_scripts/startingitems.js` still gives the quest book once, under `received_starting_items`, and now also 10 Poke Balls, 16 coal blocks, and an Iron Adventurer's Harness.

## [0.1.01]
- **Abyss Creatures 0.2.4** (`.pakku/overrides/mods/abysscreatures-0.2.4-neoforge-1.21.1.jar`, both sides). The 0.2.3 jar is removed. Corpse anglers, ghidruth, and siamserpents were circling one point and not attacking. Most hostiles had no pursuit goal, only a short-range attack, and `NearestAttackableTargetGoal` only grew the search box by 4 blocks on Y, so a player above or below was missed. Idle `WaterStrollGoal` stops picking a new point once `noActionTime` passes 100, the last swim node stays, and the 0.2.3 heading hold circles that node. Schooling fish with no target cohered on a stationary centre and did the same. 0.2.4 rebuilds the decision and the swim. A hunt scans survival players who are in the water, inside the mob's follow range in 3D, with line of sight, every 10 ticks, and drops them when they leave the water, go creative, or leave range. A pursue goal steers until an existing attack is in range. Those attack goals, their animations, timings, damage, and effects are the ones already in the jar: gnasher bite, corpse angler dash, necroshell claw, fulgastra split, splitted fulgastra shock, mutavore tongue, ghidruth bite, tail, and charge, siamserpent slash, beam, and shot, and the spine worm grab. Gloomfish and lithoshrimp stay ambient. Splitted fulgastra still shocks and returns instead of chasing. The spine worm keeps its anchor and its reach chain and is not given the free pursue. Siamserpent and spine worm chains still step one block apart. Ghidruth is still one entity. The 0.2.3 heading gate stays in `Course`. `config/servercore/config.yml` and `config/doespotatotick-common.toml` are not edited.
- **Corpse angler lure.** In min01's Lovecraft: Beyond the Abyss (`1.20.1`, `CorpseAnglerEntity`), a natural spawn walks to the ground and buries once three solid blocks are under it, with the angler left out. There is no right-click. `hurt` starts the unburrow only while the burrow animation (state 3) is playing and the player's attack ray clips the model part `Bait` (the bulb on the illicium, `CorpseAnglerModel`). `CorpseAnglerAmbushGoal` then fires when a target is already set and within 2.5 blocks of the `Gnasher` model point. This port has no part builder, and the buried pose is the `BURROW` flag rather than animation state 3 (here unburrow is state 3 and the dash is state 1). The lure is a box in front of and above the body. A player attack whose look hits that box unburrows for the whole time the mob is buried. Standing within 2.5 blocks of the same box is the ambush. A body hit that misses the box still hurts and leaves it buried. While buried it holds position and does not roam. The dash after either trigger is the existing `DashGoal`.

## [0.1.00]
- **ServerCore activation range loads again.** `config/servercore/config.yml` named `minecraft:oak_boat` and the other per-wood boats and rafts. On 1.21.1 those are items. The boat entities are `minecraft:boat` and `minecraft:chest_boat`. ServerCore 1.5.19 rejects the file on an unknown id and falls back to its defaults, so the activation-range settings never applied. The list now uses the two real boat entities. The other entity ids and the Spore and Friends & Foes mob categories were checked against 1.21.1 and the pinned jars.
- **FTB Quests: machine quests are titled for the machine.** The Factory Guide node that asked for a Brass Machine is titled Brass Machine. The same pass retitles the Gold Machine, Zinc Machine, Lead Machines, Light Engineering, the controller, the enderium machine, the harvester, the stockpile switch, and the blaze cake, and drops the descriptions that talked about the quest instead of the item.
- **FTB Quests: descriptions say what the thing is for.** The repeated JEI, Ponder, and Akashic lines are gone from the primers and the Factory Guide. Each quest now says what the item or machine is and where it sits in the pack. The Create primer is laid out in lanes: materials and shafts at the start, then the press and the sheets, the andesite machines, copper and the electron tube, precision and the brass machines, trains, and logistics off on their own.
- **Mob AI throttling is loosened, and water mobs keep swimming.** ServerCore activation range stays on in `config/servercore/config.yml`. Full-speed range is animals and villagers 16→32 blocks, zombies 16→48, other monsters 32→48, the modded catch-all 24→40, and raiders and flying monsters 48→64. Outside that, inactive mobs tick every 10 ticks instead of 20, and animals wake every 30 seconds instead of 60. The default type, which is mostly items, moves 16→24 and still ticks every 20. Dynamic scaling still caps at 10 chunks and 100% mobcap, but it waits until 45 MSPT (was 35) and its floors are 6 chunks and 60% mobcap (were 2 chunks and 30%). Breeding caps stay at 32 within 64 blocks. Vertical activation range stays off, because this pack is tall. DoesPotatoTick stays on in `config/doespotatotick-common.toml`: horizontal tick distance 4→6 chunks and vertical 2→4. The ServerCore `water` activation type is excluded (`activation-range` -1, `tick-interval` 1), which is how 1.5.19 always-ticks every `WaterAnimal`: vanilla fish, squid, glow squid, dolphins, tadpoles, Aquaculture fish, Undergarden gwib and gwibling, the Deeper and Darker angler fish, and the Alex's Mobs and Alex's Caves fish that extend `WaterAnimal`. Abyss Creatures are `PathfinderMob` and `isPushedByFluid` is false, so the thirteen `abysscreatures` entity ids (gloomfish, lithoshrimp, gnasher, corpse angler, necroshell, fulgastra, splitted fulgastra, mutavore, spine worm head and body, siamserpent head and bone, ghidruth) are on the activation-range exclusion list, and the mod id `abysscreatures` is on DoesPotatoTick's always-tick mod list, with `aquaculture`. The same lists name the other swimmers that are not `WaterAnimal`: axolotl, turtle, guardian, elder guardian, Alex's Mobs whales, crocs, seals, anacondas and their parts, bone serpents, laviathans, skelewags, and the rest of that fluid set, Alex's Caves deep ones, mine guardian and its anchor, submarine and boats, Friends & Foes mauler, crab, and barnacle, the Quark crab and boats, and the Undergarden gloomper. Lithium's only set flag is `mixin.ai.poi=false`, which is not a distance throttle. Entity Culling is client-only in this pack. Let Me Despawn only changes whether a mob stays persistent.
- **Cobblemon wild density is halved again.** `config/cobblemon/main.json` `pokemonPerChunk` goes from 0.5 to 0.25. Commit `4ae2cdbb` already took it from 1.0 to 0.5 and `maximumSpawnsPerPass` from 8 to 4. The per-chunk cap is the population limit, so only that knob moves. Attempt interval, zone size, spacing, and spawns per pass stay where they are, so the rate is not halved a second time on top of the cap.

## [0.0.99]
- **Abyss Creatures 0.2.3** (`.pakku/overrides/mods/abysscreatures-0.2.3-neoforge-1.21.1.jar`, both sides). Schooling and swimming mobs were spinning in place. `BoidMoveControl.tick` and `SwimMoveControl.tick` took yaw from `atan2` whenever the steering vector was longer than `2.5e-7` in 3D, then copied that yaw onto the body and the head. A mostly vertical vector, fish stacked on the same spot, and a fish held in a water column all make the horizontal part noise, so the heading walked around at the turn rate. Yaw now comes from a smoothed horizontal direction and is left alone when that direction is shorter than `1e-4` or is a gap of under a block that is shorter than the vertical gap. The head is no longer overwritten by the move control. Neighbours closer than 0.35 blocks separate with a fixed push instead of a nudge scaled by the tiny gap. The movement runs on the logical server; the same jar still has to be on the client.
- Custom Voxy portal-LOD build **ipa10j** → **ipa10k** (`.pakku/overrides/mods/voxy-0.2.17-alpha-sodium08-portal-lods-ipa10k.jar`, client and server). Dedicated-server LOD streaming starts just outside each player's own view distance (clamped to the server view distance) and walks outward in a square ring, recentring when they move. Elytra, fast travel, teleports, and dimension changes pause that walk and drop queued packets that no longer apply. The shared send cap is 32 sections and 1 MiB per tick, with the same section cap per player. `server_terrain_sync_broadcast` is on, so the server streams those LODs. The near-ring dedup set is large enough that a dozen players do not immediately resend columns
- **Portal Linker** (`portal_linker` 1.0.0, `.pakku/overrides/mods/portallinker-1.0.0.jar`). A crying-obsidian frame (tag `portal_linker:portal_frames`, or `frameBlock` in `config/portal_linker-server.toml`) from 1×2 up to 32×32 interior, corners included, on any axis including flat. The Portal Linker item stores the first frame and links the second into a bi-way, bi-faced pair of breakable Immersive Portals. The two openings have to be the same size (a 3×5 matches a 5×3); nothing is scaled. Breaking any frame block removes both ends, including after a restart. Ship frames are refused. Open Parties and Claims is checked when that mod is loaded. The craft is ungated; set `GATE` in `kubejs/server_scripts/recipes/portal_linker.js` to take `portal_linker:portal_linker` out of the book. Catalyst cost is off.

## [0.0.98]
- **FTB Quests: Let it Walk has a primer.** Nineteen quests run from Klaxium, mixed in a Mechanical Mixer, out to the Walker Core. Sheets need the press, spikes need the saw, articulation and jet nozzles need the deployer, and the stabilization module needs a precision mechanism. Pilot controls need an electron tube. The chapter sits with the other Create primers. The mod's own recipes are unchanged by KubeJS.
- **FTB Quests: the Create primer follows the pack's recipes.** Sheets come from the press. Whisks, propellers, drill heads, and saw blades come from iron sheets. The fan, mixer, drill, and saw are Andesite Machines applied to those parts. The brass hand is a golden sheet, not a brass plate. Railway casings are a golden sheet and deepslate. Train controls, stations, signals, and schedules are Gold Machines and also wait on a reinforced mechanism, which is obsidian deployed and pressed onto a kinetic mechanism. Electron tubes are a spout of molten iron onto polished rose quartz. Precision mechanisms deploy two of those tubes. Brass machines wait on that mechanism and the Factory Guide brass machine. Logistics waits on the lead machine. Sturdy sheets stay out, because that recipe is removed. Crafts and Additions connectors depend on the zinc machine, and only the electric motor also needs the spool. The rolling mill needs a shaft and an Andesite Machine.

## [0.0.97]
- **FTB Quests: primer chapters fan out instead of stacking in one line.** Dependencies follow the real branches (Create kinetics, machines, trains, and logistics; Refined Storage disks, autocrafting, and wireless; and the same idea in the other primers). Entry quests sit at the centre. Branched chapters are radial. Astral Sorcery, NuclearCraft, and the Undergarden, which stay mostly one path, spiral outward. Nodes stay at least a slot and a half apart.

## [0.0.96]
- **FTB Quests: primer capstones were checked against the mod jars.** Create gains train track and the lead-machine logistics line, ending at the redstone requester. Refined Storage gains the disk ladder through 64k, importers and exporters, external storage, the pattern grid, and the wireless grid. Tide gains the smithing rods through netherite and the Midas rod. Cobblemon gains great, ultra, and master balls. Sophisticated Backpacks and Storage gain the stack, feeding, magnet, void, and tank upgrades the pack does not hide. Psi gains the psimetal ingot, the top CAD parts, and the exosuit. Immersive Engineering gains the steel component and the electronic components. Modern Foundry's tool station is the Tinker's Anvil, then the scorched anvil.
- **FTB Quests: the remaining primers now run to each mod's last machine.** Immersive Engineering ends at the arc furnace and the excavator, with the dynamo, water wheel, windmill, and thermoelectric generator left out and wires pressed rather than sawn. Immersive Petroleum ends at the distillation tower. The gas generator stays removed. Refined Storage ends at the disk drive: fluix casings, a controller that needs a calculation mechanism, and processors only from the wafer line. NuclearCraft ends at the solid-fuel fission reactor and the turbine. The voltaic pile stays removed. Modern Foundry, Ars Nouveau, Iron's Spells, Theurgy, Astral Sorcery, both Alex mods, Cobblemon, and the Undergarden each end on their own capstone.
- **FTB Quests: the Create primers now follow this pack's machines.** Create runs from the cogwheel out to the mechanical arm. Fans, press, mixer, drill, and saw are Andesite Machine applications. Copper, gold, and brass machines wait on those Factory Guide quests. The deployer waits on a brass hand. Crafts and Additions ends at the modular accumulator. The alternator and capacitor stay removed, and the tesla coil is a Zinc Machine on a lightning rod. Diesel ends at the huge engine. The lava ferment and the commented diesel script are not the live path. Enchantment Industry ends at the blaze enchanter, and the printer stays a Zinc Machine on a lapis block. Aeronautics ends at the smart propeller. Levitite mines with iron.
- **FTB Quests: the first primer questlines now run to each mod's last craft.** Farmer's Delight ends at the honey glazed ham, with bark, straw, canvas, compost, rich soil, the cabinet, the basket, and the rice bag along the way. Sophisticated Backpacks ends at the netherite backpack and Sophisticated Storage at the netherite chest, the controller, and the storage link. Copper storage stays hidden. Tide ends at the obsidian crate. ComputerCraft ends at the advanced turtle, and the digital adapter waits on the Factory Guide brass machine. Psi ends at ebony psimetal, built through the CAD assembler.
- **FTB Quests: rewards now follow the task.** The flat per-chapter stacks (16 andesite, 8 copper, 16 torches, and the rest) are replaced. Each primer and Factory Guide quest gives an ingredient, consumable, or complementary item for that task, with XP scaled by stage and whether the node is a hex. Books, tools, and builder's tea stay. No two of those quests share the same set of reward items. New rewards are not mechanisms, tier machines, processors, the Refined Storage controller, or a tesla coil.
- **FTB Quests: Factory Guide rewards stay on the quest, and the brass shortcut is gone.** Overview's brass-machinery node pays crushed raw zinc, so the alloy step stays in front of you. Brass ingots are off the precision-mechanism nodes and the numismatics cog. The Stage 2 brass-machine bonus that paid quartz-enriched iron now pays iron. Nether Quartz pays redstone and a little rose quartz. Gunpowder pays sulfur dust and saltpeter. Colored wool, carpet, and dye that were only there to make two rewards differ are replaced with an ingredient from that quest. Across the primers and the Factory Guide, 427 quests have 427 distinct reward item sets. Tesla coils, processors, rockets, and launch pads were not among the rewards.

## [0.0.95]
- **FTB Quests: "Crafts & Additions" was showing as invalid formatting.** Quest text treats `&` as a format code, and `&` followed by a space throws `Invalid formatting! You must escape whitespace after & with \&!`. The chapter title and the spool, small-connector, and rolling-mill lines now store the ampersand as `\&`. The other primer and Factory Guide strings were checked for the same `&`, `{substitute}`, and JSON-looking pitfalls. Barbed wire's own text was already fine.

## [0.0.94]
- **FTB Quests: Mod Primer text was written, but the game never showed it.** FTB Quests 2101.1.38 reads quest ids with `Long.parseLong(hex)`. Every primer id started with `E`, which is above `Long.MAX_VALUE`, so the loader threw, assigned a random id, and the `lang/en_us.snbt` keys no longer matched the nodes. Those ids are remapped by subtracting 8 from the first hex digit (`E` → `6`), including the chapter group. Titles, subtitles, and directions now load. Pack-specific steps are corrected where the old copy described a removed craft: andesite alloy is the 2x2 of algal bricks and andesite (the mixer is not the first alloy), Crafts & Additions connectors are Zinc Machine stonecuts, the steam vent is a Brass Machine cut, the propeller bearing is a Gold Machine cut, the spool is `createaddition:copper_spool`, and Blaze's Enchanting Handbook is a template, not a book you read. Two Create leaves were added: Algal Brick and Andesite Casing.
- **Quest rewards on the primers and the Factory Guide.** The 8-iron-nugget placeholder on primer quests is now a small stack of a relevant material (andesite, wool, copper, charcoal, clay, quartz, bread, torches, and so on) plus XP. Book and tool rewards were kept, with XP added. Factory Guide quests that had no reward (Overview, Stages 1–5, Stage 4b, Taking Flight) now give a stage-scaled item and XP. Gate items are not handed out: no mechanisms, no tier machines, no Refined Storage controller or processors, no tesla coil. Quests on that line that had no title or description (the wafer line, the reagent jars, the flight page, the orbit markers) now have both. Decorative `shape: none` nodes with no tasks were left alone.
- Custom Voxy portal-LOD build **ipa10i** → **ipa10j** (`.pakku/overrides/mods/voxy-0.2.17-alpha-sodium08-portal-lods-ipa10j.jar`, client and server). Model baking no longer crashes when a Regions Unexplored grass tint asks Voxy's fake world for a colour and the biome or colour resolver is missing: the tint falls back to plains, and a throwing colour provider is logged once per block and captured as no tint. An interrupted frame no longer leaves a timing sampler open, so the follow-up crash in `TimingStatistics` does not fire. Portal LOD behaviour is unchanged

## [0.0.93]
- **Akashic Tome no longer saves a book that contains itself.** `kubejs/server_scripts/universal_tome.js` drops a self-reference in `tool_content` and strips nested `tool_content` from stored books, on the player tick after a morph and when a tome is dropped. A cyclic stack was overflowing `ToolContentComponent.hashCode` and the player/slot encoder. A flat crafted or prefilled tome is left as it is.

## [0.0.92]
- FTB Quests: Mod Primers chapter group, one beginner chapter per major content mod. The first quest of each chapter gives that mod's guidebook, or the Ponder/JEI stand-in when the mod has no book. Starter-book configs stay off (Tide journal, Alex's Mobs giveBookOnStartup, Ars Nouveau spawnBook, NuclearCraft give_guidebook).
- **ServerCore mob scaling is on.** `dynamic`, `activation-range`, and `breeding-cap` are enabled in `config/servercore/config.yml`. Dynamic keeps the existing target of 35 MSPT and the existing ranges (chunk-tick and view/simulation 10 down to 2, mobcap percent 100 down to 30). Breeding caps stay at 32 villagers and 32 same-type animals within 64 blocks. Activation range stays horizontal (`use-vertical-range` remains false). Its exclusion list now names item frames, armor stands, boats, rafts, minecarts, rideable mobs, Create contraptions and seats, Aeronautics/Offroad/Simulated movers, Immersive Aircraft, Create Big Cannons carriages and pitch contraptions, and Cobblemon pokemon, boats, bobbers, and NPCs. Players were already exempt in ServerCore 1.5.19
- **DoesPotatoTick always-ticks the mods whose entities must keep moving.** `EntitiesOfTheModsThatWillAlwaysTick` adds `cobblemon`, `spore`, `aeronautics`, `simulated`, `offroad`, `sable`, `octolegs`, and `immersive_aircraft`. Sable ships are not entity types, and the Octo Legs override jar does not publish entity ids this config can name; the mod-id list is what keeps those namespaces ticking
- **Every loaded dimension gets the 50 km border.** `kubejs/server_scripts/worldborder_50km.js` walks all server levels, including ones loaded later, and sets diameter 50000 centered at 0,0 in that dimension's own block coordinates. Vanilla 1.21.1 only scales the border center, not the size, so the Nether stays ±25000 without multiplying by 8. One log line per dimension
- **Repeating data errors that live in pack data are fixed.** Blueprint's `modid:example` dimension data map and Create Enchantment Industry's `reliquary:xp_juice_still` fluid entry are filtered in Autisnautics Compat Filters. The experience map is replaced with Reliquary 2.0.85's fluid id `reliquary:xp_still` (20 units, still gated on Reliquary being loaded). Cobblemon 1.8.4 has a `water` spawn preset and no `underwater` or `illager_structures` presets: tympole and the submerged palpitoad now use `water`, and Audit Fixes adds the 1.8.0 illager-structure preset (pillager outpost, swamp hut, mansion, min Y 62) so Galarian Koffing and Weezing resolve. Accessories compat `addPocketSlot` is on, which is the switch that registers the generic `curio` slot as Accessories' pocket. NuclearCraft's Geiger counter and radiation badge are the items that asked for that slot
- **Paxi loads Autisnautics2 and Autisnautics Wafer.** Autisnautics2 (Regions Unexplored / Better Caves height shifts and the other misc fixes) loads after Skylands Over the Sea and before Autisnautics Density Ores. Autisnautics Wafer (the chapter-4 `autisnautics:wafer` dimension, coordinate scale 1) loads after Autisnautics Abyssal Stack. Compat Filters and Audit Fixes stay last. None of these packs share a data path
- **Almost Unified no longer prefers AE2.** `ae2` is removed from `mod_priorities` in `config/almostunified/unification/materials.json`

## [0.0.91]
- **Abyss Creatures 0.2.2** (private Deepsea adaptation of min01's Lovecraft: Beyond the Abyss creatures, GPL-3.0) restored to the pack via overrides (`.pakku/overrides/mods/abysscreatures-0.2.2-neoforge-1.21.1.jar`). Natural Ghidruth now despawn and free the dimension cap when no players are in Deepsea; summoned, egg, and name-tagged ones persist

## [0.0.90]
- **Adventurer's Harness 1.2 and Create: Adventurer's Harness 1.1** are now Pakku-managed CurseForge projects (`adventurers-harness` 1780287, `create-adventurers-harness` 1780307) instead of hand-shipped LFS override jars, so `pakku update` keeps them current. The old override jars (`adventurers_harness-1.1-NeoForge-1.21.1.jar`, `create_adventurers_harness-1.0-NeoForge-1.21.1.jar`) are removed from `.pakku/overrides/mods/`; the lockfile carries both new projects (the Create addon pulls in the base mod as a dependency) and the serverpack ships `adventurers_harness-1.2-Sable-NeoForge-1.21.1.jar` plus `create_adventurers_harness-1.1-NeoForge-1.21.1.jar`
- **Pakku updates (16)**: Collective 8.86, Corpse x Curios API Compat 4.2.1, Create Control Panels 0.2.4, CreativeCore 2.13.54, EMF Compat: Iron's Arms 'n Artifice 1.1.0, FancyMenu 3.10.0, JAOPCA 5.0.15.24, Let it Walk 0.1.5, Not Enough Recipe Book 0.6.2, Reliquary Reincarnations 2.0.85.1599, Sophisticated Core 1.5.33 / Storage 1.6.17, Starter Structure 6.0, TIS-3D 2.0.2, Titanium, Vista 5.6.8
- **Advanced Hook Launchers removed**: the project is cut from `pakku-lock.json` so Pakku cannot reinstall it, along with `config/adhooks-common.toml`, its keybinding lines in `config/defaultoptions/keybindings.txt`, the `starter_hooks` reward table, and the quest reference in `generic.snbt`. Nothing else required the launchers; ForgeEndertech stays
- **Create Deep Seas pressure disabled**: since the mod has no pressure-off switch, implosion, diver crush, and crack chance are all off and the depth cap is maxed in `config/create_submarine-server.toml`
- **Quest cleanup**: the Tips and Tricks branch is gone — the `lifesavers` and `metallurgy` chapters and their chapter group are deleted, with their lang keys in `config/ftbquests/quests/lang/en_us.snbt` and `kubejs/assets/ftbquests/lang/en_us.json`. The Calculation wafer line is linked from `stage_4.snbt`. Starter books are disabled (Tide, Alex's Mobs `giveBookOnStartup`, Ars Nouveau `spawnBook`, NuclearCraft guide)

## [0.0.89]
- Server-side `llmchat` mod: type `@bot <question>` in chat and the answer is broadcast to everyone. Any OpenAI-compatible endpoint works; the stack currently points at DeepSeek `deepseek-flash`. Hand-shipped jar `.pakku/overrides/mods/llmchat-1.0.0.jar`, config `config/llmchat-common.toml`, notes in `docs/llmchat.md`. The API key is deliberately not in the pack: `config/llmchat-common.toml` has no key field at all. The mod reads `LLMCHAT_API_KEY` from the server environment (systemd `EnvironmentFile=/etc/llmchat/env`, mode 600) or a key file outside the server dir, warns if that file is world-readable or inside the server folder, and only logs the last four characters. Nothing key-shaped ships in this repo or the server pack
- **Skin Restorer** (Suiranoil, MIT) applies player skins from a Minecraft username, Ely.by username, or any image URL at runtime (Steve/Alex models), on both sides — so skins work on the offline-mode server. Added via Pakku (`skinrestorer`, NeoForge 1.21.1)
- **Create: Lightworks 1.0.1** (`createlightworks-neoforge-1.21.1-1.0.1.jar`, CurseForge 1785136) adds functional Create lights that keep working on moving contraptions and vehicles: Searchlight and Floodlight with pan/tilt and Pan-Tilt Head mounting, Rotating Beacon, Warning Lights, Edge Lights, and vehicle Headlights plus Tail/Brake Lights. Dyeable, redstone-dimmable, Clipboard-copyable, with a Ponder scene per block
- The Remote Trading branch is gone from FTB Quests: the `market`, `professions` (Bulletin Board) and `shipments` chapters and the `Remote Trading` chapter group are deleted, along with their quest/task lang keys in `config/ftbquests/quests/lang/en_us.snbt` and the `cabin.*` keys in the six `kubejs/assets/ftbquests/lang/*.json` files. The dead commented gold-coin fortress-locator event at the top of `kubejs/server_scripts/quests.js` is removed too. No other chapter depended on the removed quests
- Local quest/config refresh merged against 0.0.88: generated configs and quest chapters were identical to upstream's refresh except for regenerated quest UUIDs (upstream's kept) and the Remote Trading deletion (kept)

## [0.0.88]
- **Octo Legs 0.7.5 hybrid** is the pack override (`.pakku/overrides/mods/octolegs-0.7.5+mc1.21.1.jar`). Terrain attitude is fitted from the plane through planted feet, ordinary hull support is contact-gated, and the gravity support polygon is disabled. Wall and steep-grade climbing keep grip through the crest; the step trigger and reach tolerance are 15% longer. The hybrid build also fixes stale leadership, empty-mount control clearing, swing completion, and thin-block footholds.
- **Octo Legs goggles** are split by block: a leg mount shows only that leg's tentacle, reach, mass, speed, efficiency, stress, mode, and stride; the controller shows the combined lift pool, ship mass, powered legs, planted feet, load, and pool stress. The tooltip builder no longer accumulates lines.
- **Octo Legs stress** is pool-based: every fitted leg contributes its mass capacity and stress impact; each mount reports `base stress × (ship mass / total lift capacity)` (capped at 4×), and the SU requirements are 8× the previous values.
- **Pack config refresh**: new/updated Ars Nouveau, Iron's Spellbooks, JAOPCA, Create Radar, Create Controlling, Create Ultimine, FTB Ultimine, NERB, Molten Sea, NoLijium, Nowheel, Voxy seedgen, Chunky, and Cobblemon dimension datapack configs; quest, Immersive Portals, submarine hull, NuclearCraft, and client config updates.
- **Repo hygiene**: runtime backups, heap dumps, and client state are ignored; the pack repo tracks only the pack overrides and configs

## [0.0.87]
- New client compat mods: `emf-compat-irons-artifice-neoforge-1.21.1-1.0.0.jar` (+ EMF Compat Core) fixes third-person gun poses from Iron's Arms 'n Artifice; `veil_bonk-1.21.1-0.3.2-neoforge.jar` applies the open Veil 4.5.2 bugfix PRs as mixins; `iris_bonk-1.21.1-0.1.3-neoforge.jar` keeps custom core shaders visible under Iris shaderpacks. All three are client-side
- Truly Modular (miapi + arsenal + archery + armory) now ships from our forks (`InvalidArgument3/Modular-Item-API`, `Arsenal`, `Archery`, `Armory`) through GitHub-release Pakku sources instead of Modrinth/CurseForge. The fork builds strip the pride skin sets and the supporter-only wizzard skin; summer skins stay. Fork builds are miapi 2.4.4, arsenal 2.4.2, archery/armory 2.2.2
- Dependency pins so `pakku update` cannot re-break them: `emf_compat_core_neoforge_1.21.1_2.3.2.jar` (artifice pins it exactly), `OctoLib-NEOFORGE-0.6.3+1.21.jar` (nerb needs `>=0.6.2`, and the old `octo-lib` slug is stale), `touch_n_motion_neoforge_1.21.1_1.0.4.jar` (1.0.5 needs core `>=2.4.0`, which fights the artifice pin; 1.0.4's floor is 2.3.0). All three carry `update_strategy: NONE`
- Pakku: ARR-licensed mods are marked `redistributable: true` in pakku.json so exports keep their jars (ars-nouveau, irons-spells-n-spellbooks, xaeros-minimap/world-map, cobblemotion, fresh-animations-extensions, fa-player-extension, yeetus-experimentus, client-tweaks, fusion-connected-textures, certain-questing-additions, sound, default-options among them)
- Bulk mod updates across the pack (MiAPI 2.4.2, JEI 19.70, KubeJS 2101.7.2-build.381, ExtraQuests 2.0, Sophisticated Storage 1.6.16, Quark 488, Create-family fixes, Cobblemon extras, Dungeons Delight 1.5.2, Reliquary 2.0.84 and ~40 more)

## [0.0.86]
- ServerCore mob categories use the Friends & Foes enum names `FRIENDSANDFOES_GLARES` and `FRIENDSANDFOES_RASCALS`. The Spore categories in that file already match `SPORE_INFECTED`, `SPORE_ORGANOIDS`, and `SPORE_EXPERIMENTS`
- Paxi datapack `Autisnautics Compat Filters` hides Copycats+ `physics_block_properties/copycat_catwalk.json` (the catwalk item places `copycats:copycat_board`, which already has the same Sable mass and volume) and Truly Modular Armory's debug `miapi/material_extensions/test.json` (no `key`, so it cannot resolve a material)
- Recipe-viewer hide scripts skip Ad Astra, Thermal, Ender IO, and Create Casing unless that mod is loaded. JAOPCA hides run only for items JAOPCA actually registered. Hides for mods that are installed, including Create Addition's own items, stay as they are
- Dimension stack order, top to bottom, is now overworld, deepsea, caves, abyss, otherside, undergarden, infernal, nether, molten depths, the end. Commit 795d2fd had already reordered `config/immersive_portals.json` and left the rift carves on the old pairing. The lithostitched masks, postgen spans, wall ids, and `rift_api.js` now follow the preset. Each boundary is still one disc on the upper floor and the same disc on the lower ceiling. Face windows from 0.0.85 stay, including the overworld water column and the deepsea ceiling. Abyss, Otherside, Infernal, and the Nether gained the portal Y that their slabs already used. Already generated chunks do not regenerate
- `autisnautics:molten_depths` is a continuous eleven-layer Modern Foundry sea from Y=-39 through Y=294, aluminum on top and osmium on the bottom, with no obsidian walls, basalt catwalks, or other separators. The obsidian caps and the rift clears stay Y=295..319 and Y=-64..-40. Companion mod `moltensea` 1.0.1 stops those metals from replacing each other; the 1.0.1 jar ships in `.pakku/overrides/mods/` (the IllegalClassLoadError fix moves its helpers out of the mixin package). Fog for the eleven metals is lengthened under `kubejs/assets`. Already generated molten depths chunks do not regenerate
- KubeJS recipe scripts no longer submit the ids that failed on the 9 Nov 2026 client log. `global.AutisnauticsRift` is published from `kubejs/startup_scripts/rift_api.js`, because a server script cannot assign `global` on KubeJS 2101. Postgen keeps the same span numbers, including the overworld water column and the deepsea ceiling
- Create Deco cast iron recipe ids point at industrial iron (`createdeco:industrial_iron_ingot`, `createdeco:industrial_iron_nugget`, `createdeco:industrial_iron_sheet`, block `create:industrial_iron_block`). Architect's Palette wither bone inputs use `modernfoundry:necrotic_bone`. The old Create Enchantment Industry disenchanter recipe is not registered. The color-substrate alchemy chain stays off because those ids collide with the live reagent grid
- `#forge:` item tags in the scripts now use the NeoForge `#c:` names (`slime_balls`, `foods/dough`, `glass_blocks`, `glass_panes`, `sands`, `glazed_terracottas`, `stripped_logs`, `rods/wooden`). `forge:chisels` stays, because that tag is defined by this pack. Lead casings stay on `immersiveengineering:plate_lead`. Project Red and Clockwork recipes stay behind item and mod checks
- Wafer Gate holds one ruined wafer in the new `autisnautics:wafer` dimension (Paxi datapack `Autisnautics Wafer`: 'Void wafer dimension for the chip-fab exorcism. Not part of the rift stack.'). Right-click the gate to enter that cell; death sends you back with your items, and the same wafer stays seated for another try. `kubejs/server_scripts/wafer_maze.js` carves a 17x17 maze per cell from a per-seed LCG. The gate item is a `wafer_gate` block with a 1-slot wafer inventory, `mineable/pickaxe`, `create:wrench_pickup`, light level 6
- The wafer lattice is now one persistent worldgen structure instead of per-visit carved cells: `wafer/maze.nbt` via structure `wafer_maze` / structure set `wafer_maze` / template pool `wafer_maze`. Chapter 4 chip-fab recipes switch the processor dice to follow whichever storage mod is loaded
- Plain rose quartz stays obtainable and abstruse has a live recipe again. The rose-quartz-to-polished output swap is limited to JAOPCA ids (`/^jaopca:/`), which an empty filter used to rewrite Create's own `create:rose_quartz` too, so quest `1861E583C9DAA0BA` could never see the plain item. The laser accelerators are spelled right, the abstruse mechanism is crafted without Thermal, and the stage-3 electrum quest points at Create Addition's ingot
- New `kubejs/server_scripts/rift_fresh_entity_guard.js` stops Immersive Portals looping on brand-new entities below a rift portal. Cause: the portal test runs over `level.getAllEntities()`, and before an entity's first tick its old position is still 0, so the eye-to-eye segment spans from (0, eye, 0) to the entity and crosses the portal plane (e.g. an item below the overworld rift water under `bottomY` -49). The guard seeds old position to the current position on spawn when it is unset, which is what vanilla does on first tick anyway. Rift crossing for items and mobs is unchanged
- Prism-style textures land for the machines and treasure pots across the pack (andesite, boron, brass, constantan, copper, enderium, gold, steel, zinc machines; lander deployer; navigation computer; small, tall, and quartz treasure pots; Cabin boron and constantan casings; refined and incomplete refined mechanism), with matching block and item models so they render placed and in hand
- Pack extras and pinned mods: `pakku-lock.json` is refreshed and the new mods pinned. Paxi datapack `Autisnautics Audit Fixes` holds the Cobblemon legendary orbs Eevee recipe (`eevee_cr` -> `cobblemon_legendary_orbs:eevee_summon_orb`), the Create Deco placard dye recipe (`dye_placard`), an `azure_ball` disable stub, and the Dungeons Delight 1.21 GLM conditions. Loot-modifier drops for brined flesh, gritty flesh, and sniffer shank, plus scavenging loot for gunk, rotten tripe, and slime noodles, ride along in the same datapack. Paxi datapack load order is updated

## [0.0.85]
- Overworld rift boundary 0_1 is 50 blocks taller. Density `max_exclusive` in `wrap_rift_0_1_minecraft_overworld.json` and `dry_active_minecraft_overworld.json` moves from -27 to **23**. `min_inclusive` stays -153. The clean column, placed at Y=-52, uses offsets -12 through 74, which is Y=-64 through Y=22 after the build-bottom clamp. The added band is Y=-27 through Y=22. The portal plane at Y=-49, the disc, and every other boundary stay as they are
- That overworld column is filled with water. Skylands sea level is 188, and the column top Y=22 is below it, so the whole opening is water. Generation places `rift_water_block`. Postgen and `/autisnautics_rift apply` do the same below `waterBelow` 188, and leave air at or above sea level. Other dimensions still clear to air. Already generated chunks are not swept; an existing air column needs `minecraft:air` in the apply allowlist. The 2048 cap stays, so a full column takes several preview and apply passes. Reverting these files does not put the old blocks back
- Deepsea ceiling of rift boundary 2_3 now reaches the top of that dimension. Density `max_exclusive` in `wrap_rift_2_3_oceanworld_deepsea.json` and the ceiling window of `dry_active_oceanworld_deepsea.json` moves from 302 to **320**. `min_inclusive` stays 275. The clean column covers Y=275 through Y=319. Deepsea `min_y` is -64 and height is 384, so Y=319 is the top block. That dimension has no bedrock roof. The deepsea floor at Y=-64, the portal plane at Y=300, and the disc are unchanged
- The other stack faces already include the floor or ceiling block of their dimension, and those windows stay as they are: Overworld Y=-64, Abyss Y=0 and Y=127, Otherside Y=0 and Y=127 (height 128), Caves Y=-48 and Y=127, Infernal Y=-48 and Y=63, Nether Y=0 and Y=255 (height 256), Undergarden Y=-64 and Y=127 (height 192), End Y=383 (Nullscape height 384)
- Already generated chunks do not change by themselves. `/autisnautics_rift` still caps one apply at 2048 blocks, so a full deepsea ceiling column may need another preview and apply. Reverting these files does not put removed blocks back

## [0.0.84]
- Overworld side of rift boundary 0_1 now reaches the build bottom. Density `min_inclusive` in `wrap_rift_0_1_minecraft_overworld.json` and `dry_active_minecraft_overworld.json` moves from -53 to **-153**. `max_exclusive` stays -27. The clean column for that row covers Y=-64 through -28. Nominal -153 is below the Overworld `min_y` of -64, and block placement stays clamped to -64. The Abyss slab, every other boundary, and the portal plane at Y=-49 are unchanged
- Postgen for that Overworld face uses `lo`/`clearLo` -153. Loops still clamp to the dimension minimum Y. The upper edge stays -27. The manual repair command is unchanged except a comment: the 2048 block cap stays, so a full column may need another preview and apply. Already generated columns do not change by themselves

## [0.0.83]
- Immersive Portals Overworld stack entry: `bottomY` -52 → **-49** in `config/immersive_portals.json` `dimStackPreset`. The Abyss entry is unchanged and still has no `topY` or `bottomY`. No carve, mask, radius, or roof rule was edited. This is the generation preset for a new stack link. Portals already saved in a world are not moved by this file

## [0.0.82]
- KubeJS server scripts load on this pack again. The item dump uses `JsonIO` instead of the missing `Utils.fileExists` and the blocked `java.nio.file.Files` API. Block loot is written with `ServerEvents.generateData` because `ServerEvents.blockLootTables` is not on this KubeJS build. Recipe callbacks stay bound to the recipe event, skip Thermal, Tinkers, and fluids that are not installed, and use `let` where Rhino would redeclare a `const` inside a loop
- Create 6 recipe JSON uses `id` and `count` results and `neoforge:single` fluid inputs. Tag counts are `3x #c:...` or repeated ingredients. The Create builder was turning some tags into fluid inputs with `amount: 1000`, so coke cake and the slab-to-plate cut are written as plain JSON. Lead casings use `immersiveengineering:plate_lead`. Chiseled copper and copper grates use the vanilla 1.21 items. The lapis printer uses `c:storage_blocks/lapis`. Sawdust uses `c:dusts/wood` (`immersiveengineering:dust_wood`)
- Project Red is not in the pack. The redstone relay and sequenced pulse generator overrides run only when `projectred_core:platformed_plate` exists, so Create Addition and Create Connected keep their own recipes. Platinum raw and ore processing is not registered: this pack has the lead-platinum alloy and `nuclearcraftneohaul:platinum_block`, not a raw platinum item or a platinum ore. The vanilla bundle is moved after the recovery compass instead of being added twice. No mod jars were added or removed
- Rift cleanup and the manual repair command sit on the floor/ceiling slab spans from `2be80e19` (one disc per cell, carve limited to the slab). Those `lo`/`hi` values are not widened back to the older full-height ranges, and fluid sealing stays inside that slab
- Rift exits are opened at generation for stack biomes that were missing from `#autisnautics:rift_all`: abyss `minecraft:deep_dark`, infernal and vanilla nether biomes, and the overworld and deepsea ocean, river, beach, and windswept biomes named in this repo's dimension files. The mask shape is unchanged. The late air feature still runs only where that boundary's sentinel is present, so bedrock and other solid caps inside the opening are removed during generation instead of waiting on a player visit. Nether and End build height are not defined in this repo, so their preset top planes are not retuned here
- Rift cleanup no longer drops a job when `getChunkNow` is briefly null. It retries, then parks the chunk and keeps the v4/v3 marker. The marker is removed only after a pass observes the exit band clear. The script still does not load or generate chunks
- Operators can preview one already loaded chunk with `/autisnautics_rift preview`. Applying a change requires a fresh token, an explicit block-id list, a cap, and the word `confirm`. Block entities are left in place. Nothing scans the world automatically. Reverting the scripts does not put removed blocks back

## [0.0.81]
- Add **No Height Temperature 1.0.0** (`noheighttemp-1.0.0-local.jar`, required on client and server). Disables height-based biome temperature cooling, fixing unwanted snow at the raised surface after the +125 ocean and sky-island shift. Biome temperatures and northern cold biomes remain unchanged; existing snow and ice are not removed
- Update shared client/server **Voxy** override from portal-LOD **ipa10h** to **ipa10i** (`0.2.17-alpha-sodium08-portal-lods-ipa10i`), matching the latest custom build installed in the client

## [0.0.80]
- Custom Voxy 0.2.17-alpha is now included on the server as well as the client. Distant Horizons server config removed (the mod is not in the pack)

## [0.0.79]
- Turn off the temporary origin-center rift disk. `config/paxi/datapacks/Autisnautics Abyssal Stack/data/autisnautics/worldgen/density_function/rift/center_trigger.json` is now constant `0`, so the dimension masks stay the seeded staggered boundaries. Already generated chunks are unchanged. New chunks no longer carve that 250 m center test (radius 125)
- Fix the live rift cleanup crash. KubeJS Rhino 2101.2.8 throws `TypeError: redeclaration of var previous` at `kubejs/server_scripts/rift_boundary_postgen.js:78` because a `const` inside a loop is initialized again on the next pass. The fresh-chunk neighbor scan died on the second column, so boundary cleanup never ran. The same `const` bindings in the recent-key trim, the overlapping-face check, and the server tick queue are now `let`. Cleanup behavior is unchanged. A running server needs a restart after the file is replaced so the old chunk listener is gone

## [0.0.78]
- KubeJS recipe scripts no longer crash the recipe callback when Thermal is absent (Proxy stub), when Create `.withChance()` is gone on 1.21, or when optional mods and items are missing (Tinkers, Create Deco cast iron nugget, Clockwork physics infuser, `substrate_red`, Create Enchantment Industry disenchanter, old NuclearCraft machine JSON skipped)
- Live silicon and Refined Storage recipes in `chapters.js` can register

## [0.0.77]
- add **Create Control Panels 0.2.3** (CurseForge `create-control-panels`, `create_controlling-neoforge-0.2.3-1.21.1.jar`, both sides). Needs Create 6.0.8 or newer; Create 6.0.10 is already in the pack

## [0.0.76]
- Remove **LittleTiles 1.6.0-pre237** (`littletiles`, Modrinth `RCRxC1tD`, `LittleTiles_BETA_v1.6.0-pre237_mc1.21.1.jar`, both sides) and its pakku side override. Drop `config/littletiles.json`, which is only that mod's config. CreativeCore stays: AmbientSounds and ItemPhysic still require it, and nothing else in the lock depends on LittleTiles
- Existing worlds keep their other blocks. LittleTiles tiles, doors, and structures already placed will not load and those blocks are lost when the chunks load. No other mods were updated

## [0.0.75]
- Publish the **Create: Radars** performance build `create_radar-5.0.3-perf-1.21.1.jar` (mod id `create_radar`, both sides, Git LFS `.pakku/overrides/mods/`). It was added after 0.0.74 without a version bump, so the 0.0.74 release server pack does not contain it. Needs Create 6.0.10 and Create Big Cannons 5.11.x, already in the pack
- Pakku packaging overrides, not a license change: set `redistributable: true` on server-side mods whose Modrinth license is All Rights Reserved (`LicenseRef-All-Rights-Reserved`) and that did not already have the override. Pakku's server pack bundles a project that has a CurseForge file even when redistribution is disabled, and otherwise skips the jar when `redistributable` is false ([project overrides](https://juraj-hrivnak.github.io/Pakku/overriding-projects-properties.html)). Modrinth no longer uses the license id `ARR`, which is the id Pakku 1.5.0 checks, so these entries keep the jars in the server pack if that check starts matching the current id. Client-only sides are unchanged. Added or updated: Almost Unified, Aquaculture 2, Architect's Palette, Autochef's Delight, Balm, Better Combat, Better Compatibility Checker, Brewin' And Chewin', Cobblemarks+, Cobblemon: Create Industries, Collective, Corpse, Crafting Tweaks, Crawl on Demand, Create: Copycats+, Create: Curios Jetpack & Backtank, Epic Knights, Explorify, Fungal Infection: Spore, Galosphere, Immersive Petroleum, Jade Addons, MRU, Macaw's Bridges, Not Enough Recipe Book, Passive Shield, OctoLib, Simple Voice Chat, Sophisticated Storage Create Integration, Starter Structure, Storage Labels, The Beyond, The Undergarden, Waystones, YUNG's Cave Biomes

## [0.0.74]
- Abyssal Stack: align permanent staggered rift footprints across every floor/ceiling boundary; add late top-layer cleanup and shared-mask runtime safety passes to remove bedrock, obsidian/replacement blocks and other solid caps inside rifts without opening boundaries outside them
- Keep the temporary center test enabled at **250 m diameter** (radius 125); its trigger is modular in `rift/center_trigger.json` and can be disabled by replacing that density function with `0.0` without removing the permanent staggered-rift fixes
- KubeJS boundary cleanup: cooperative **2 ms/tick target**, resumable within chunks/columns, cached footprint evaluations and all three safety passes; add low-rate `[RiftPerf]` queue/pass/MSPT diagnostics. Native engine calls can overrun the budget; this is not a hard latency guarantee
- Immersive Portals: enable server teleport logging, retaining portal performance settings and the nine-layer stack
- Update custom LFS overrides: **Octolegs 0.7.5** and **Voxy portal-LOD ipa10h**; retain the other five custom override jars
- Bundle both Adventurer's Harness jars as **both-side Git LFS overrides**; keep the four resolved platform additions and CreativeCore update exactly version/hash locked through Modrinth
- Update **CreativeCore 2.13.53**; add **LittleTiles 1.6.0-pre237**, **Adventurer's Harness 1.1**, **Create: Adventurer's Harness 1.0**, **Nearby Crafting 1.3.0**, **Recipe Book Access 1.4.0** (both sides), and **Nowheel 2.1.1** (client); remove **WorldEdit 7.3.8**
- Include Cobblemon boss addon/load order, Natural Temperature equatorial distance 25000, new harness/nearby-crafting common/server defaults and Undergarden JAOPCA materials
- Worldgen changes require a **new world or ungenerated chunks**: already-generated 1 km holes do not shrink. Fluids remain, including water sections and Nether lava

## [0.0.73]
- remove Touhou Little Maid, its configs, the "Mass Bullying" fairy quest, and the leftover AttributeFix, Jade, and Astral amulet entries that pointed at it

## [0.0.72]
- Immersive Portals: replace the 5-layer skyland stack with the **9-layer Abyssal Ascent** dim stack (top→bottom): overworld, `infinite_abyss:first_layer`, `deeperdarker:otherside`, `oceanworld:deepsea`, `dimension_of_caves:cave`, `infernalcross:dimension`, nether, `undergarden:undergarden`, end. Keep `maxPortalLayer` 1, `indirectLoadingRadiusCap` 3, `netherPortalMode` disabled, `endPortalMode` normal
- Paxi datapack **Autisnautics Abyssal Stack**: ported abyss/cave/infernal dims + Lithostitched boundary rifts; aquifers on for BC-carved layers; `fluid_level_floodedness: -1.0` on first_layer/cave/infernal; cave/infernal `min_y: -48` so ImmPtl floor bedrock matches `bottomY`
- add **Deeper and Darker 1.4.1** and **The Undergarden 0.9.6** (Modrinth, both sides) + first-launch common/Cristel configs
- `.gitignore`: allow `config/paxi/datapacks/**/data/` so Paxi datapack namespace folders stay trackable

## [0.0.71]
- replace the starter house with joshspaceboy's Skyview island (house and island only, airship left out). Empty cells are structure void so the paste does not carve a box out of the skylands. Spawn is on the island grass, and the island is lifted 64 blocks above the surface

## [0.0.70]
- force `redistributable: true` on the All Rights Reserved mods so the server pack actually contains them: Iron's Artifice, Iron's Lib, Create Aeronautics, Deep Seas, Walking Steel, Flight Control, Eco Stack Manager, KubeJS Diesel Generators, Natural Temperature, NeoOrigins, NuclearCraft Neohaul, Presence Footsteps

## [0.0.69]
- commit the leftover instance configs: C2ME drops the removed native-acceleration block, Jade plugin list, NuclearCraft overhaul coils, submarine hull block list (Mystcraft entries gone), JAOPCA blank lines, FTB quest formatting, plus first-launch AttributeFix, Hilt, Iron's Artifice, and Modern Foundry Cristel configs

## [0.0.68]
- Immersive Portals: default dimension stack for new worlds, top to bottom: skyland, overworld, `oceanworld:deepsea`, nether, end. `netherPortalMode` disabled so an 8:1 portal cannot skip the ocean. `maxPortalLayer` stays 1
- Paxi datapack **Autisnautics Ocean**: Abyssal Ascent deep sea (`oceanworld:deepsea`, water to y=300, floor portal at y=-64). Biomes: deep frozen ocean, warm ocean, deep ocean, Alex's Caves abyssal chasm
- add **The Beyond 1.0.1** (CurseForge/Modrinth, both sides) and **Isleweaver 0.0.3b** (Modrinth) so Nullscape can share the End


- track **Autisnautics Density Ores** Paxi datapack (folder was listed in `config/paxi/datapack_load_order.json` since 0.0.64 but never committed): density oregen + Cobblemon sky-island ores + **105 molten caldera** `placed_feature` / structure NBTs
- Skylands Over the Sea: shift all 8 `skylands_over_the_sea:y` windows in `density_function/islands/final.json` by **+125** (0.0.64 shipped the unshifted ranges); restore `"ore_veins_enabled": true` in Skylands `noise_settings/overworld.json`
- Autisnautics2: shift 23 Regions Unexplored Overworld cave-plant / crystal / redstone ceiling `placed_feature` heights by **+125** (`absolute` 256→381; `ore_redstone_large` 112→237)

## [0.0.66]
- use the **YUNG's Better Caves** fork `InvalidArgument3/YUNGs-Better-Caves` **3.1.7** (GitHub) instead of stock 3.1.6; restore `config/bettercaves/` and Autisnautics2 island cave carvers (`better_cave` / `surface_cave`)

## [0.0.65]
- drop stock **YUNG's Better Caves 3.1.6** and **Mystcraft Reborn** (plus their configs)
- Immersive Portals: cap `maxPortalLayer` 5→**1** and `indirectLoadingRadiusCap` 8→**3**

## [0.0.64]
- remove **World Preview NeoForged 1.3.1** (`world-preview-neoforged-(unofficial)`, client). Crashes Create World with C2ME when the Preview tab closes its dummy `ServerLevel` off-thread (`Async update chunks`)
- bump **Create Aeronautics: Octo Legs** 0.5.2 → **0.7.3** (both sides, `.pakku/overrides/mods/`, Git LFS); refresh `config/octolegs-server.toml` (`minFootDistance`)
- add **Modern Foundry 1.21.1-1.6.1** (TinkersConstruct Unofficial Port jar, both sides, `.pakku/overrides/mods/`, Git LFS). Hilt 1.13 is jar-in-jar. First-launch `config/modernfoundry-common.toml` / `modernfoundry-client.toml`
- add **EMF Compat: Better Combat 2.1.1** (Modrinth, client) + `config/emf_compat.json`
- add **Iron's Arms 'n Artifice 1.21.1-1.1.1** and **Iron's Lib 1.21.1-2.3.0** (Modrinth, both sides, not redistributed)
- KubeJS: levitite startup/tags (Rhino-safe ItemStack handling), oregen/`_helper` height + explicit-ore helpers, Simple Clouds init tweak, 50 km worldborder script
- track `config/cobbledlevels.json`; tune `config/cobblemon/main.json` spawn rates; update Skylands Over the Sea density/worldgen + Paxi datapack load order

## [0.0.63]
- remove **Create: Atmospherics 2.0.0-oceans** (`aeronautics-wind-and-weather`, both sides). Too heavy. Also drop `config/aeronauticswinds-common.toml` and the `aeronauticswinds:*` entries in `config/submarine_hull.json`

## [0.0.62]
- bump **Create Aeronautics: Octo Legs** 0.3.6 → **0.5.2** (both sides, `.pakku/overrides/mods/`, Git LFS): wall climb and wall-descend foothold fixes. Aim rises/drops with vertical motion; the step trigger uses horizontal and vertical separation from that aim so sneak-descend walks down the same face. Notes in `docs/octolegs-0.5.0-notes.md`, `0.5.1`, `0.5.2` (plus `docs/limb-systems-analysis.md`)
- refresh `config/vista-common.toml` for newer Vista schema (television / picture tape / mirror / wave gate / view finder sections)
- track first-launch configs for Create Atmospherics, Create Deep Seas, Extra Disks, Let it Walk, and ExtraQuests: `aeronauticswinds-common.toml`, `create_high_seas-server.toml`, `create_submarine-common.toml`, `create_submarine-server.toml`, `create_submarine-vortex.toml`, `submarine_hull.json`, `extradisks-server.toml`, `let_it_walk-server.toml`, `config/extraquests/`

## [0.0.61]
- re-add **iasodiumfix 1.0.0-local** (client only, `.pakku/client-overrides/mods/`, Git LFS). **Test fix** for parts of the world de-rendering near portals: Sodium 0.8 caches draw batches per region, and portal views could reuse the main view's (or another portal's) cached batches. The fix clears a region's cached batches whenever a different render pass (main view vs a specific portal and layer) draws it. IP: Aeronautics 2.8.17 already clears them when the render list changes, but its portal lists are per layer, so two portals on the same layer could still share stale batches. Checked against Sodium 0.8.13 and IP: Aeronautics 2.8.17. Remove the jar to revert
- remove Spatial GUI 1.10.1 (client only; YACL stays as other mods need it)

## [0.0.60]
- add **Create: Atmospherics 2.0.0-oceans** (CurseForge `aeronautics-wind-and-weather`, both sides): wind, sails, waves, and weather for Create. Needs Create 6.0.10 and Sable 2.0.x, already in the pack. All Rights Reserved, not redistributed
- add **Create: Deep Seas 3.4.7** (CurseForge, beta, both sides): submarines and boats on Create Aeronautics. Needs Create, Create Aeronautics, and Sable, already in the pack. All Rights Reserved, not redistributed
- remove Grassier Grass 1.4.5
- add **Create Aeronautics: Octo Legs 0.3.6** (`octolegs`, both sides): placeable tentacle legs for Create Aeronautics ships. Our own mod, not on Modrinth/CF; shipped via Git LFS as a manual override (`.pakku/overrides/mods/octolegs-0.3.6+mc1.21.1.jar`). Server config `config/octolegs-server.toml` included (also `legworks-server.toml` and `tentaworks-server.toml` for Landing Legs / Octo Arms)
- add **Let it Walk! 0.1.1** (CurseForge, beta, both sides): Create/Sable walking machines. Requires Create and Sable (both already in the pack)
- add Fancy World Animations [FWA] 1.3.4 (Modrinth, client)
- re-add **iavistacompat 1.0.0-local** (both sides), our Vista ↔ Immersive Portals: Aeronautics bridge: IP:A cancels vanilla chunk tracking, so Vista viewfinders far away showed no live feed; this feeds Vista's view zones into IP's per-player chunk loaders and cancels Vista's conflicting entity-tracking mixin. Shipped via Git LFS (`.pakku/overrides/mods/iavistacompat-1.0.0-local.jar`)
- Voxy portal-LOD build `ipa10` → **`ipa10f`** (client only, `.pakku/client-overrides/mods/`). **Test build**: intended to fix LOD flicker with IP:A portals, not yet confirmed in game. Kill switch unchanged: `-Dvoxy.portalLods=false`

## [0.0.59]
- **pack now requires Java 25** (client and server): Cobblemon 1.7.3 → 1.8.4, patched to run on Java 25 (Java 21 lock lifted; bundled GraalJS `Unsafe.ensureClassInitialized` call replaced). Not on Modrinth/CF, shipped from the repo via Git LFS as a manual override (`.pakku/overrides/mods/Cobblemon-neoforge-1.8.4+1.21.1-j25.jar`)
- Cobblemon add-ons for 1.8.4: MoreCobblemonTweaks 1.3.6, CobbledLevels 2.1.0, Create Industries 1.5.0, cobblemarks+ 1.2.2, Lootrmon 0.0.0.3, summon orbs 1.0.0 (cobblemon_summon_orbs build); CCC Myths & Legends compat → 2.21 mod version (CF) replacing the 1.7.3 datapack zip
- add **Immersive Portals: Aeronautics 2.8.17** (`ip_aeronautics`, bundles Immersive Portals core 6.0.7+ipa.2.8.17), our modified fork of Immersive Aeronautics / Immersive Portals for NeoForge, shipped via Git LFS as a manual override (`.pakku/overrides/mods/ip_aeronautics-2.8.17.jar`). It replaces the old portal mods: Immersive Aeronautics 1.1.4 and Create: Aeroportals 1.3.6 are removed, and the earlier local iasodiumfix / iavistacompat jars are dropped (iavistacompat came back in 0.0.60, iasodiumfix in 0.0.61). Incompatible with Create Transferables and Dimensional Threading (neither is in the pack)
- add Voxy 0.2.17-alpha-sodium08 **experimental portal-LOD build** (`ipa10`, built for IP: Aeronautics; Voxy LODs render inside same-dimension portal views; client only, via Git LFS in `.pakku/client-overrides/mods/`). Kill switch: add `-Dvoxy.portalLods=false` to JVM args
- add Cobblemon: Cobble it 1.0.0 (Modrinth, client)
- fix Cobblemotion 1.5.1 and Winterglide's Extra Animations 1.1 placement: now resource packs (`resourcepacks/`, client) instead of zips in `mods/`, plus their data halves as Paxi datapacks (`config/paxi/datapacks/`, both sides), matching the dev instance.
- resource packs on by default: Fresh Animations 1.11.2, FA+ Player 1.1, FA+ All Extensions 1.10.1, Cobblemotion 1.5.1 and Winterglide's Extra Animations 1.1 now auto-load via Paxi (`config/paxi/resourcepack_load_order.json` points at them in `resourcepacks/`, bottom→top: FA, FA+ Player, FA+ All Extensions, Cobblemotion, Winterglide). They are still downloaded from Modrinth by pakku, not committed (FA/FA+/Cobblemotion forbid redistribution). If you already enabled them by hand, untick the manual copies in the resource pack menu
- **storage swap: Applied Energistics 2 → Refined Storage.** ⚠️ **Existing worlds lose every AE2 block, item and everything stored in ME drives/cells. Empty your AE2 network before updating, or keep a world backup.** Removed: Applied Energistics 2 19.2.18, AE2 Wireless Terminals 19.5.1, AE2 Network Analyser 2.1.5, plus AE2-only libraries GuideME 21.1.20 and Glodium 2.2. Added: Refined Storage 2.0.9, RS JEI Integration 1.0.0, RS EMI Integration 1.0.0 (client), RS Curios Integration 1.0.0, Extra Disks 4.0.15 (beta)
- KubeJS/quests for the swap: AE2-specific recipes are skipped when AE2 is absent (presses/printed circuits, processor assembly, certus/fluix/sky stone mixing, entropy manipulator, matter ball/plastics, singularity → paint ball → chromatic compound, ender dust); silicon recipes now give `refinedstorage:silicon`, calculation mechanism uses RS silicon, flash drive uses RS improved processor, controller-gated recipes use the RS controller; Create's default rose quartz polishing returns. Stage 4 silicon/controller/processor quests and the overview icon point at RS items.
- chromatic compound without AE2: heated mixing of crushing wheel + 2 quartz enriched iron + ender pearl + red/yellow/green/blue/magenta dye → Chromatic Singularity, then an Item Drain turns it into chromatic compound + 250 mB lumisene. Refined radiance (light) and shadow steel (void) are obtainable again. Matter plastics now come from 9 paraffin wax (superheated compacting, Immersive Petroleum). Both are only active when AE2 is absent
- calculation tier now gates Refined Storage the way it gated AE2. Quartz no longer smelts into silicon (silicon compound only). Fluix casing is 1 quartz enriched iron + 1 RS machine casing, and the controller is that casing around a calculation mechanism. Deploying the controller makes the disk drive (onto an advanced processor), grid (improved processor), construction cores (glowstone, 4), destruction cores (quartz, 4), and the wireless transmitter (ender pearl). The 1k storage part and the pattern take a calculation mechanism. Importers, exporters, autocrafters, and external storage stay their normal crafts, so they wait on those cores. Superheated ore-dust melting uses paraffin wax in place of matter balls
- quests: the remaining ~30 quests that showed AE2 items now use RS/vanilla/Create items (certus → nether/rose quartz, paint balls → dyes, singularity → quartz enriched iron, ender dust → ender pearl, printed circuits → processor binding/raw RS processors, fluix → amethyst shard (alchemy) or quartz enriched iron (reward), matter ball → paraffin wax). Quests whose step no longer exists (sky stone mill, volatile sky solution, certus recharger, singularity reactor, entropy manipulator) keep their checkmark so the chain still progresses. English quest text updated; other languages still show the old AE2 wording
- aero_ik_legs not included (removed from our build); Create Aeronautics Landing Legs (legworks) stays
- CI: build checkout pulls Git LFS files so the manual override jars (`.pakku/overrides/mods`, `.pakku/client-overrides/mods`) land in the exported packs

## [0.0.58]
- Cobblemon 1.7.3 + addons: CobbledLevels 2.0.0, Legendary Birds 1.2 (2.0 needs Cobblemon ≥1.8.1), MoreCobblemonTweaks 1.3.3, cobblemarks+ 1.1, Create Industries 1.3.2, summon orbs, cobblemore lib, CobGyms 3.0.1, CCC Myths & Legends compat, Extra Move Anims, Lootrmon
- EMF 3.3.12 + ETF 7.2.7 + emf_compat_core 2.3.2
- Fresh Animations 1.11.2 + FA+ Player 1.1 + FA+ All Extensions 1.10.1; Cobblemotion 1.5.1; Winterglide Extra Animations
- Create Aeronautics Landing Legs (legworks) 1.0.0, Octo Arms 1.6.0, Spatial GUI 1.10.1, Touch'n Motion 1.0.4
- skipped: cobbleit (CF modpack, not a mod); voxy (Fabric-only, not on 1.21.1 NeoForge)

## [0.0.57]
- fix serverpack crashloop: forge-auto-install NeoForge pin tracks pakku-lock again (was stuck on 21.1.227)
- Aeronautics Camera Sync → BOTH so Player Tilt's required dep ships in the serverpack

## [0.0.56]
- add Vista
- drop Embers Questing (NPE on null recipe results at world load)
- FancyMenu: align title-screen side icons; enable modpack mode to lock layout editing

## [0.0.55]
- add Astral Sorcery 2.0.3 (alpha) + ObserverLib
- drop Infinite Railways / Railways Untold / Steam 'n' Rails (Skylands worldgen mismatch)
- pakku lock refresh: mod file bumps from sync; restore Yeetus Narratus + Piglin Proliferation after collateral rm

## [0.0.54]
- quest remap: Create / Taking Flight / Stellaris spine; hide dead CABIN economy + origin chapters; Thermal leftovers gated in KubeJS
- scrub leftover Tinkers IDs from hidden quests, market, reward tables, and matrix prose
- add Enigmatic Legacy Plus for Accursed One (cursed ring start + quest IDs); remove Researchd
- disable Seven Curses starter gear / Accursed origin ring give
- shift Ender Chest inventory button left onto Create goggles slot
- starter kit: Sophisticated Backpack + pocket lantern
- creative_tabs.js: stop KubeJS errors from missing cb_microblock / Supplementaries globe
- ignore runtime item/recipe dumps under docs/dumps/
- testing/: Prism CLI smoke-test scripts (launch-sp, ensure-test-world, log watch)

## [0.0.53]
- NeoForge 21.1.248 → 21.1.265 (Propellers+ needs ≥249)
- mass mod updates via pakku
- Create Aeronautics companions: avionics, propellers+, portals, logistics, flight control, camera sync, player tilt, toolgun, curios/jetpack bridges
- owo-lib 0.12.15.6: fix Accessories custom_payload kick on NeoForge ≥262
- pin JEI to 19.64.0.455 (19.70 beta VerifyError with EMI)
- fzzy_config: use real jar (Modrinth marked sources as primary)
- Regions Unexplored 0.6.3: drop Autisnautics2 placed features for removed blackstone_cluster / steppe_grass
- refresh generated configs after updates (serilum/almanac/letmedespawn migrations, aero defaults, etc.)

## [0.0.52]
- updates

## [0.0.51]
- fix AutisOrigins missing from NeoOrigins picker: add origin layer merge for all custom origins
- disable remaining NeoOrigins built-ins (golden_body, sword_immortal) so only AutisOrigins show

## [0.0.50]
- bunch of mod updates, i can increment thev ersion number by 8 because I feel like it

## [0.0.42]
- bunch of mod updates and cramming the kube scripts back together


## [0.0.41]
laser alchemy part 2
- laser alchemy: implement reagent manufacturing + blend analysis using oritech centrifuge
- _a2_generate.js: add intermediate lidless jar block, register legally distinct alchemical waste fluid
- add convenient automated recipe for supplementaries:jar
- generate.js: replace some old stuff, remove tags for reagent ingredients (broken?)

## [0.0.40]
laser alchemy part 1
- ported bonkers_chemistry using simulated:laser_pointer, implemented chaos transmutation
- add laser shifting, transmuting reagents in a limited, lossy way using colored lasers
- register items
- tooltips.js: reagent/catalyst tooltips

## [0.0.39]
- generate.js: fix all kubejs block models
- autisnautics2textures: temporary replacement for thermal models used in machines
- Unzip CABIN resourcepack & fix broken copper machine texture regression
- port tooltips.js
- create_hypertube.js: use kubejs rubber

## [0.0.38]
- the secret sixth level of parkour civilization

## [0.0.37]
- downgrade youkai's homecoming to match downgraded farmers delight (fixes emi crash)

## [0.0.36]
- worldgen: vanilla, terralith, regions_unexplored placed features now spawn on all island levels

## [0.0.35]
- beware of farmers delight 1.3, a bunch of tag shit changed so it was downgraded


## [0.0.34]
- update pakku jar
- add createslop resource packs to see how they look
- add neat photography mod
- orthinopter glider mod
- starter structure mod
- rm bettermodsbutton
- rm youkais delight due to farmers delight 1.3 causing a crash

## [0.0.33]
origins port part 1
- unzip originpack
- ported layer
- starting items are callback commands (neoorigins:starting_equipment doesnt work lol)
- replace lost icons, starting_equipment items
- attributeslib -> apothic_attributes
- rat: neoorigins substitute for origins:climbing
- alchemist: Port alchemical allocation, half-finished bombs port

- chapters: deepslate gen, register liquid soul

## [0.0.32]
- regexsearch release id thing

## [0.0.31]
- regexsearch patch

## [0.0.30]
- chapter 1: add cobblegen mod for andesite generation

## [0.0.29]
- chapter 1: kubejs water straining for sand/clay with farmersdelight:basket

## [0.0.28]
- updoot

## [0.0.27]
- version boomp

## [0.0.26]
- worldgen fixes, add origins mod, preparing for chapters
- oregen: remove oritech resource nodes, stellaris:steel_ore
- add neoorigins, disable base origins & classes in config, whitelist originpacks folder to build
- mod updates and config inits
- unzip a2 datapack and resourcepack; re-enable cave gen in skylands via datapack
- register kubejs:rubber replacement for thermal:rubber
- kubejs tree tapping for resin (thermal arboreal extractor replacement)
- add create: blazing hot

## [0.0.25]
- replace """""advanced"""" rocketry with stellaris (no relation)
- add dependencies
- include curseforge source for some mods

## [0.0.24]
- Add Advanced Rocketry 3 and Mystcraft Reborn for testing purposes

## [0.0.23]
- try to fix earlyload screen

## [0.0.22]
- custom iris .jar to fix absurd shader screen issue (I even submitted a PR wow)
- custom loading screen
- PIP tv camera

## [0.0.21]
- what's left of ores should now gen again

## [0.0.20]
- teach git to not ignore its responsibilities

## [0.0.19]
- Actually add Terralith + SOTS this time
- Add Citadel (Alex's dependency)

## [0.0.18]
- Update Terralith to 2.5.8 and port custom changes from 1.20.1
- Enable Skylands + Terralith
- A2_hide.js: comment/delete some dead mods
- oregen.js: prepare for oregen update

## [0.0.17]
- Add Alex's Caves and Alex's Mobs unofficial ports

## [0.0.16]
- really trying to avoid connector #2

## [0.0.15]
- really trying to avoid connector

## [0.0.14]
- rm sizechangepotions

## [0.0.13]
- rm ksyxis

## [0.0.12]
- rm teams offliner from server, client only mod

## [0.0.11]
- remove useless extraguages mod stopping me from launching

## [0.0.10]
- rip webdisplays you were annoying

## [0.0.9]
- script tweak

## [0.0.8]
- webdisplays trouble

## [0.0.7]
- linux server starter
- server startup scripts (`start_server.bat` and `start_server.sh`) now use a basic auto-restart loop
- server updates no longer overwrite host-local Java path/runtime config (`server_starter.conf` removed from managed `server_overrides`)

## [0.0.6]
- release test 6

## [0.0.5]
- release test 4

## [0.0.4]
- release test 3

## [0.0.3]
- release test 2

## [0.0.2]
- release test

## [0.0.1]
- rebase on to 1.21 for create aeronautics, many have died
