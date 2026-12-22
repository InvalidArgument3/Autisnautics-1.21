# Boss Bar Guard

Client-only NeoForge 1.21.1 `lowcodefml` mixin companion mod that prevents
`NullPointerException` disconnects in `BossHealthOverlay$1.updateProgress`
(`BossHealthOverlay.java:130`) when handling `clientbound/minecraft:boss_event`.

## Root Cause

1. `infernalmobs` (`OverlayBossBar$InfernalMobsHealthBarGuiOverlay.render`)
   reflects `BossHealthOverlay.events` into `vanillaBossEventsMap`, keys its
   client-side crosshair bar by `entity.getUUID()`, and calls
   `vanillaBossEventsMap.remove(retainedTarget.getUUID())` when the crosshair
   moves off the mob or the 3s retain timer expires.
2. Bosses whose server-side `BossEvent` uses `entity.getUUID()` as the boss-bar
   UUID (such as Iron's Spellbooks `FireBossEntity` / Tyros and `DeadKingBoss`)
   are eligible to spawn as Infernal Mobs and do not set `playBossMusic`.
   Looking at one overwrites its `LerpingBossEvent`, and looking away deletes
   it from `BossHealthOverlay.events` while the server still tracks the player.
3. On the next server health update, the server sends
   `ClientboundBossEventPacket` (`UpdateProgressOperation`) for that UUID.
   Vanilla `BossHealthOverlay$1.updateProgress` dereferences `events.get(id)`
   without a null check and throws `NullPointerException`, disconnecting the
   client with `Network Protocol Error`.

## Fix

- `InfernalOverlayBossBarMixin`: redirects `LivingEntity.getUUID()` inside
  `OverlayBossBar$InfernalMobsHealthBarGuiOverlay.render` to a deterministic
  synthetic UUID (`BossBarGuardPolicy.infernalBarKey`), so Infernal Mobs never
  collides with or deletes server-owned boss bars. Skipped cleanly via
  `BossBarGuardMixinPlugin` if `infernalmobs` is absent.
- `BossHealthOverlayHandlerMixin` + `BossHealthOverlayAccessor`: guards
  `updateProgress`, `updateName`, `updateStyle`, and `updateProperties` on
  `BossHealthOverlay$1` so any missing-UUID update packet logs a deduplicated
  warning instead of disconnecting the client.

## Build & Verify

```bash
bash companion-mods/bossbar-guard/build.sh
```

Writes `.pakku/client-overrides/mods/bossbarguard-1.0.0.jar`, runs
`BossBarGuardPolicyTest`, and runs `MixinAudit` against Mojmap MC 1.21.1 and
`infernalmobs-1.21.1.3NF.jar`.
