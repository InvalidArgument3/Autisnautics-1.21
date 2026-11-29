# M&A enchantment inventory

Extracted from `EnchantmentInit` by `scripts/enchantment_inventory.py`. In 1.20.1 these were
code-registered `Enchantment` instances; 1.21.1 wants one JSON per id under
`data/mna/enchantment/`, so this is the input for generating them.

| id | field | class | rarity | weight | min_cost | max_cost |
| --- | --- | --- | --- | --- | --- | --- |
| `mna:aura-bulwark` | BULWARK | Aura | UNCOMMON | 5 | 11 | 31 |
| `mna:aura-depths` | WATER_BREATHING | Aura | COMMON | 10 | 1 | 21 |
| `mna:aura-healing` | HEALING | Aura | EPIC | 1 | 31 | 51 |
| `mna:aura-jumping` | JUMPING | Aura | COMMON | 10 | 1 | 21 |
| `mna:aura-mining` | MINING_BOOST | Aura | UNCOMMON | 5 | 11 | 31 |
| `mna:aura-pilgrim` | PILGRIM | Aura | EPIC | 1 | 31 | 51 |
| `mna:aura-repair` | REPAIR | Aura | EPIC | 1 | 31 | 51 |
| `mna:aura-running` | RUNNING | Aura | COMMON | 10 | 1 | 21 |
| `mna:bouncing` | BOUNCING | Bouncing | COMMON | 10 | 1 | 21 |
| `mna:cloudstep` | CLOUDSTEP | Cloudstep | COMMON | 10 | 1 | 21 |
| `mna:transitorystep` | TRANSITORY_STEP | TransitoryStep | RARE | 2 | 21 | 41 |

11 enchantments.

Still needed per entry: `supported_items` tag and `slots` (from the class's
`EnchantmentCategory` in its constructor), `max_level`, and the `description` key
(`enchantment.mna.<id with _>`), plus removing the code registration so the registry holds
the datapack entries instead.
