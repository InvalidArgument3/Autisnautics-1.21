# Autisnautics Combat Toggle

Adds one keybind, **Toggle Better Combat / Vanilla Combat** (Controls -> Combat Toggle), that switches the local
player between Better Combat and vanilla combat. It is unbound by default. Toggling shows
`Combat: Better Combat` / `Combat: Vanilla` on the action bar, and the choice is saved client-side in
`config/autisnautics_combat_toggle-client.toml` (`betterCombatEnabled`, default `true`).

Required on **both** client and server (the state packet is not optional, so a client without the mod
cannot join a server that has it). Requires Better Combat 2.4.0+ (`bettercombat`).

## Why a new mod

Existing 1.21.1 NeoForge add-ons were checked (Better Combat Disabler 1.1.0, Better Combat Toggler 1.2.1, Better
Selective Combat 1.2.2). None fits: Disabler and Toggler bind `K` by default (the pack already uses `K` for FTB
Quests), Disabler does not remember the choice, and the Toggler's server packet carries a client-supplied player UUID
that the handler trusts, so one client can flip another player's mode.

## How it works

Better Combat has a client master switch (`BetterCombatClientMod.ENABLED`) that its attack / mining / use-item hooks
check first, but several of its behaviours reach the vanilla attack path regardless of that switch. All of them go
through `PlayerAttackHelper`, which this mod mixes into on both sides:

| Better Combat behaviour | Mixin / hook | In vanilla mode |
|---|---|---|
| combo attack hand, off-hand swings; also what stops vanilla sweeping (`allow_vanilla_sweeping: false`) | `PlayerAttackHelper.getCurrentAttack` -> `null` | vanilla attack, vanilla sweeping edge |
| weapon reach added to `entityInteractionRange` (client targeting **and** server interact-range validation) | `getRangeWithWeapon` -> vanilla range | vanilla reach |
| dual wielding (attack speed bonus), off-hand attack selection, two-handed check | `isDualWielding`, `shouldAttackWithOffHand`, `isTwoHandedWielding` -> `false` | vanilla checks |
| idle weapon pose | `poseForPlayer` -> empty pose | no pose |
| two-handed weapon hiding the real offhand slot | `Player.getItemBySlot` (`@WrapMethod`, priority 1500) | returns `inventory.offhand.get(0)` directly |
| weapon range tooltip lines | `WeaponAttributeTooltip.modifyTooltip` (client, HEAD cancel) | hidden |
| Better Combat attack packet (BC reach, multi-target sweep, `allow_fast_attacks` hit throttle bypass) | `ServerNetwork.handleAttackRequest` / `handleAttackAnimation` cancelled | dropped |
| softened cooldown reset after cancelling mining | `MultiPlayerGameMode.stopDestroyBlock` (TAIL) | full vanilla reset |
| Better Combat re-enables itself on each server config sync | `ClientNetwork.handleConfigSync` (TAIL) re-applies the choice to `ENABLED` | keeps the choice |
| stuck swing / leftover attack state on toggle, respawn, login, logout | `BetterCombatClientState` + client tick watchdog | resets `ongoingSwing`, `upswingStack`, `isHoldingAttackInput`, `isHarvesting`, `targetsInReach`, `comboReset`, `missTime`, `comboCount`; invokes `cancelWeaponSwing()` when connected |

The client sends its mode to the server on login and on every toggle. The server stores it per connection (keyed by
the sending player, never by anything in the packet), mirrors it into bit `2` (`0x04`) of Better Combat's synced
`CombatFlags` byte (bits `0` = `TAG_DISABLED` and `1` = `API_DISABLED` are reserved by Better Combat, and bit `0` is
overwritten each server tick from entity tags), resets the attack cooldown and combo count when the mode changes (so
toggling cannot dodge the swing timer), re-syncs the flag on respawn and dimension change, and clears it on logout.
Client side, the local player's state is immediately authoritative while remote players read the synced `0x04` flag.
A player the server has no state for counts as Better Combat, which is Better Combat's own default.

Exploit check: a client that claims "vanilla" cannot send Better Combat attacks (cancelled server side) and gets vanilla
reach on the server; a client that claims "Better Combat" gets exactly what Better Combat gives anyone. A modified
client can always pick either mode, so nothing is gained by lying about it.

## Build

```
cd companion-mods/bettercombat-toggle
./gradlew build                      # jar in build/libs/
./gradlew build -PbetterCombatJar=/path/to/bettercombat-neoforge-2.4.0+1.21.1.jar   # if the jar is not found
```

Copy the jar to `.pakku/overrides/mods/` (Git LFS) so it ships to both client and server.
