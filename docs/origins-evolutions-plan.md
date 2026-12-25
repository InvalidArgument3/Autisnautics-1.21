# AutisOrigins 3-Tier Evolution Plan (Issue #455)

Drafted for owner approval in response to GitHub issue [#455](https://github.com/InvalidArgument3/Autisnautics-1.21/issues/455) (*"Origins Evolutions are still MiA"*).

## How It Plugs Into NeoOrigins

- **Config (already enabled):** `config/neoorigins/gameplay.toml` already enables `[evolution]`:
  - `enabled = true`
  - `tier_1_kills = 1000` (Evolved)
  - `tier_2_kills = 5000` (Ascended)
  - `tier_3_kills = 10000` (Apex)
  - `message_interval = 100`
  - An Orb of Origin resets the player back to base tier.
- **Classic mode:** `config/neoorigins/content.toml` has `classic_mode = false`, so Essence Evolution is not suppressed.
- **Why evolutions are currently MiA:** All built-in NeoOrigins origins and classes are disabled in `content.toml`, and `config/originpacks/AutisOrigins/data/autisorigins/` contains only `origins/`, `powers/`, and `tags/` — zero evolution definitions or tier upgrades for any of the 14 custom origins.
- **Datapack wiring:** Add evolution tier definitions and new `autisorigins:*` tier powers under `config/originpacks/AutisOrigins/data/autisorigins/` matching NeoOrigins' Essence Evolution JSON schema (to be verified against the installed NeoOrigins jar before implementation). Keep existing base origin IDs untouched so current players keep their origin and begin tracking kills seamlessly.
- **Existing quest overlap:** `config/ftbquests/quests/chapters/daemon.snbt` currently grants `autisorigins:strong_flesh` via `/power grant @p autisorigins:strong_flesh`. Keep that quest reward working alongside Daemon's kill-based evolution (avoid duplicating the same effect at Tier 1).

## 3-Tier Evolution Plan (All 14 Origins)

| Origin | Impact | Tier 1 — Evolved (1,000 kills) | Tier 2 — Ascended (5,000 kills) | Tier 3 — Apex (10,000 kills) | Drawback / Tradeoff |
|---|---:|---|---|---|---|
| **`accursed_one`** | 3 | **Hardened Spite:** +15% bonus damage while below 50% HP | **Damned Vigor:** +2 max hearts + slightly reduced `cursed_hunger` drain | **Soulforged Wrath:** Brief lifesteal/fury burst on kill | Still carries `brittle_soul` and Seven Curses; no passive regen advantage outside combat |
| **`alchemist`** | 2 | **Swift Distillation:** Faster `bomb_supply_refill` cadence | **Volatile Mix:** Bombs apply mild poison/weakness splash | **Master Elixir:** Shorter bomb cooldown + brief haste after potion use | Slight self-hazard / splash caution in close quarters |
| **`angel`** | 3 | **Lighter Step:** Lower sugar drain rate while sprinting/gliding | **Keen Swoop:** Longer/faster `swoop` impulse with shorter cooldown | **Cherub's Ascent:** Brief controlled upward burst/glide extension | Harsher withdrawal slowness when sugar bar hits empty |
| **`autist`** | 0 | **Packrat Utility:** +0.5 block reach | **Steady Hands:** +15% mining speed | **Shitshack Architect:** +1.0 block reach total + slight fall-damage cushion | None (preserves Impact 0 generalist baseline) |
| **`blobbian`** | 2 | **Dense Gel:** +15% knockback resistance | **Viscous Core:** +25% knockback resistance, +2 max health | **King Blob:** +40% knockback resistance, +6 max health, +2 armor | Remains slow on land (`slow`) and `brainless` |
| **`cactoid`** | 1 | **Sharper Spines:** Higher `thorns` reflection damage | **Sun-Baked:** Mild regeneration boost in bright sunlight | **Briar Burst:** Chance to counter-bleed/poison melee attackers | Remains vulnerable to fire / flame attacks |
| **`clockwork`** | 2 | **Riveted Casing:** +2 bonus armor | **Refined Gears:** Metal ingots/nuggets heal +25% more | **Overdrive:** Active short burst of attack & move speed | Slightly increased fire/lightning weakness during combat |
| **`daemon`** | 2 | **Compiled Kernel:** Faster `danmaku_emulator` recharge | **Clean Memory:** Stronger `daemon_mind` resistance to debuffs | **Root Process:** Brief burst damage/cast speed after active skill | Relies on coffee / upkeep; `weak_flesh` stays relevant unless cleared via quest |
| **`duckborn`** | 1 | **Strong Stroke:** Faster swimming with `webbed_feet` | **Crusader's Bill:** +20% bonus damage vs. undead | **Marsh Ace:** Short water-launch dash + enhanced `slow_falling` control | Mild dry-heat/desert disadvantage |
| **`haniwa`** | 2 | **Resonant Kiln:** Larger `hanny_flash` radius | **Fired Glaze:** Reduced `shatter_prone` penalty | **Grand Relic:** Shorter `hanny_flash` cooldown + brief knockback wave | Heavy blunt hits still punish `cracked_glaze` |
| **`hedgehog`** | 2 | **Turbo Spin:** Higher `gotta_go_fast` top speed / smoother `spin_jump` | **Quill Guard:** Small contact damage on spin-jump landing | **Supersonic Dash:** Brief horizontal burst on Skill cooldown | Water remains strongly lethal (`thin_quills` / sink penalty) |
| **`khajiit`** | 1 | **Velvet Paws:** Slightly higher `sprint_jump` + quieter movement | **Razor Claws:** Higher unarmed/claw crit bonus | **Moonlit Pounce:** Short lunge burst with brief speed boost | Moon sugar withdrawal remains noticeable if neglected |
| **`rat`** | 3 | **Quick Gnaw:** Faster block-gnawing / mining speed with `rat_teeth` | **Wallrunner:** Faster `climbing` speed + slightly longer leap | **Scurry:** Short escape speed + resistance burst when low HP | Keeps tiny frame / low max HP fragility |
| **`snail`** | 3 | **Hardy Shell:** Stronger armor bonus inside `snail_shell` | **Faster Rot:** Slightly accelerated `ether_disease` mutation roll cadence | **Apex Mollusk:** +2 max hearts + brief shell-bunker damage reduction | Keeps `snails_pace` and severe salt weakness (stays faithful to the meme) |

### Apex Keeps Ascended Bonuses

Each tier replaces the powers of the tier before it, so evolving must never be a downgrade: for every effect (attribute or damage type), Apex is at least as strong as Ascended. Where Apex has no higher value of its own, it carries the Ascended value over:

| Origin | Bonus kept at Apex |
|---|---|
| `alchemist`, `angel` | +10% attack speed |
| `khajiit` | -50% fall damage |
| `duckborn` | +10% outgoing damage |
| `haniwa` | +15% knockback resistance |
| `rat` | +30% mining speed, +0.05 jump strength |

The other eight origins already met this rule. `blobbian` has no fall damage bonus at any tier: `bouncy` already prevents fall damage unless sneaking, so its tiers raise knockback resistance instead. A bonus is never listed twice for the same effect: the higher value replaces the lower one.

## Next Steps (After Approval)

1. Verify the exact NeoOrigins Essence Evolution JSON schema in the installed NeoOrigins jar.
2. Add the evolution tier definitions and new powers under `config/originpacks/AutisOrigins/data/autisorigins/`.
3. Add English lang entries in `kubejs/assets/autisorigins/lang/en_us.json`.
4. Verify with `testing/test-origins.py` and in-game testing on THEWORKSTATIONTM.
