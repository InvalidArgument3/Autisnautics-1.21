# Harness 1.4 upgrade validation

The pack pins Adventurer's Harness 1.4 and bundles custom companion 1.7.0. All nine custom harnesses are provided by `companion-mods/adventurers-harness-portals`; the third-party Create Adventurer's Harness 1.2 remains installed during these checks.

## Compatibility changes

- Update the inventory constructor injection for 1.4's additional block-row argument.
- Retarget custom mount/fold and Blaze symmetry hooks to the new renderer and active-arm helper.
- Remove the old custom scaling hooks: 1.4 now scales its frame, mesh, claws and held items natively.
- Override only the effective Overdrive setting on dedicated servers and published LAN worlds. Server activation is rejected, and existing Overdrive is stopped on the next player tick after publishing. Private single-player retains its configured behavior.
- Hide disabled Overdrive in the client's Powers radial submenu; keep Inject Stimulants. Server enforcement also covers direct power requests.

## Reproduce the targeted runtime checks

Build with Java 21 after fetching the pinned dependencies:

```sh
./companion-mods/adventurers-harness-portals/gradlew \
  -p companion-mods/adventurers-harness-portals build harnessSmokeJar
JAVAP=/path/to/jdk/bin/javap python testing/version-reconciliation/check-harness-constructor.py \
  mods/adventurers_harness-1.4-NeoForge-1.21.1.jar
```

`build/libs/autis-harness-smoke-1.7.0.jar` is an **opt-in test fixture**, separate from the shipped companion. Install it only in a disposable copy of the full pack. It changes the test player's equipment, game mode and size; never install it on production or in a real save. It is excluded from every exported pack.

On dedicated-server startup, it checks all nine item registrations, worn-harness lookup, inventory construction and block rows; Copper tool-slot restrictions; Blaze cannon-slot filtering; and server rejection of Overdrive with a valid warrior set even when the raw config is true. Look for `HARNESS_SMOKE SERVER PASS`.

On an isolated client in a disposable single-player world, it cycles every custom harness through sizes 1.0, 0.5 and 2.0, first/third-person rendering and opening its inventory. It also checks the Powers submenu and saves nine normal-size screenshots. The final LAN-policy check activates Overdrive privately, temporarily sets the integrated server's published-state field, ticks the player and checks cancellation plus rejection. It restores that field and config afterward; no LAN socket is opened. Look for `HARNESS_SMOKE RADIAL PASS`, `CLIENT PASS` and `LAN STATE PASS`.

## Recorded results

- Java 21 Gradle build and constructor descriptor check: PASS.
- Pakku exports and archive inspection: PASS (`export-results.json`). The bundled companion bytes match the tested build; no stale companion or test fixture is included.
- Full dedicated-server smoke and targeted fixture: PASS (`server-result.json`), 184 seconds (final packaged jar). Minecraft 1.21.1, NeoForge 21.1.265, Java 25, 6 GiB heap, four processors; isolated fresh world, loopback port 25599. Reached Done, saved a fresh `level.dat`, answered console commands and stopped with exit 0. No crash/mixin/registry/KubeJS failures in the smoke categories.

- Full-client runtime checks: PASS (`client-result.json`, `client-checks.txt`). All 27 harness/scale combinations opened their inventory and exercised first/third-person rendering; radial-menu and private-to-published Overdrive checks passed. Java 25 with 12 GiB heap. The initial 6 GiB client heap filled during recipe indexing; restarting the disposable instance with 12 GiB resolved that test-environment bottleneck.
- Visually inspected normal-size [Greatwood](screenshots/greatwood.png) and [Blaze with cannon](screenshots/blaze.png) renders. Initial Copper/Diamond screenshots were obscured by first-join setup dialogs; their later scale cases ran after those dialogs closed. Screenshots are visual sanity checks, not pixel assertions.

## Boundaries

The full pack still emits unrelated warnings described in [the earlier reconciliation run](../version-reconciliation/README.md), plus existing client recipe/optional-compatibility warnings. In particular, Immersive Portals/Voxy logs an optional `MixinVoxyRenderSystem_OwnHeightRange` redirect warning; it does not prevent this client from continuing startup. Passing these checks does not prove every combat, portal or moving-ship interaction. The LAN check exercises actual integrated-server policy through its published state, not a second physical client joining a LAN session.

The existing Modrinth export omits nonredistributable CurseForge-only dependencies, including base Harness and the Create addon; that export is not a complete standalone installation. The CurseForge manifest and serverpack include the requested base version.

Production and the main local instance are untouched. Client checks use a separate disposable Prism instance.
