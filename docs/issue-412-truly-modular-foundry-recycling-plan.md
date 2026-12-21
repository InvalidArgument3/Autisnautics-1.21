# Issue #412: Truly Modular smelting in Modern Foundry

Owner policy (item 554): use the Truly Modular item's head/primary material; skip wood-like heads; metals melt into the matching Modern Foundry molten fluid in a smeltery; fail closed when no clean fluid exists.

## Implementation

Companion mod: `companion-mods/modern-foundry-miapi-melting` (mod id `modernfoundrymiapi`, jar `.pakku/overrides/mods/modernfoundrymiapi-1.0.0.jar`).

- `dev.wyseman.modernfoundrymiapi.MiapiFoundryMeltingRecipe` implements `modernmods.modernfoundry.library.recipe.melting.IMeltingRecipe` and is registered under `modernfoundrymiapi:truly_modular_melting` by `ModernFoundryMiapiCompat` via `SimpleRecipeSerializer`.
- `src/main/resources/data/modernfoundrymiapi/recipe/truly_modular_melting.json` loads the recipe into the `modernfoundry:melting` recipe type (`IMeltingRecipe.getType()` -> `TinkerRecipeTypes.MELTING`), so Modern Foundry's normal `MeltingModule` / `MeltingModuleInventory` path (smeltery, foundry, melter) finds it with `RecipeManager.getRecipeFor`.
- No Modern Foundry jar edit and no KubeJS recipe enumeration is needed.

## Material and output derivation

1. Eligible item: `ModularItem.isModularItem(stack)` and `ModularItem.isModularItemNoComponent(stack)` (rejects visual-only/broken `miapi:modular_broken_item`), not in `miapi:forbidden`, count == 1, not fully damaged, and no non-empty `miapi:stack_storage`, `mi:inventory`, or `mi:gun_magazine`.
2. Walk `ItemModule.getModules(stack).getFlatList()` (max 256 nodes). Pick the first matching primary tag group in order: `head` (blades, tool heads, gauntlets, held heads), `arrow_head`, `bow_arms`, `crossbow_arms`, `helmet`. Handles, guards, pommels, cosmetics, trims, and attachments are ignored.
3. For each selected primary module resolve `MaterialProperty.getMaterial(instance)` and `AllowedMaterial.getMaterialCost(instance)`. All selected heads must agree on one metal material and have positive finite cost (total capped at 16 units). Non-metal materials, wood, composites/component sentinel materials, unknown/empty materials, and mixed head materials fail closed.
4. Resolve the Modern Foundry molten fluid:
   - explicit aliases for shipped MIAPI metals (`miapi:metal/iron|copper|gold|netherite` -> `modernfoundry:molten_*`),
   - otherwise match the MIAPI material's stated ingredient items against `MaterialRecipeCache.getAllRecipes()` to get one Modern Foundry material, then `MaterialCastingLookup.getCastingFluids` or the `modernfoundry:molten_<path>` convention,
   - otherwise fall back to `modernfoundry:molten_<last path segment>`.
   The resulting fluid must be registered and in `#modernfoundry:tooltips/metal`; temperature comes from the material casting recipe or `IMeltingRecipe.getTemperature(fluid)`.
5. Output amount = `round(casting fluid unit amount * summed head cost)` (90 mb per material unit for metals), scaled by remaining durability using Modern Foundry's `damagable_melting` conventions (`unit_size = unitAmount / 9`, rounded to the nugget unit when above it, minimum one unit unless fully damaged). Time uses `IMeltingRecipe.calcTimeForAmount(temperature, amount)`.

## Edge cases and dupe safety

- Mixed-material heads fail closed; only head/primary modules contribute, not every module.
- Wood/non-metal/unknown/composite/component materials fail closed; no wood output.
- Broken/visual-only, forbidden, stacked (count > 1), fully damaged, and inventory/storage-containing items are rejected before output.
- Output is bounded by summed head `allowed_material.cost` and reduced by durability; the item is consumed only by Modern Foundry's normal smelting module after the fluid fits in the tank.
- Recipe resolves lazily on the server when matching/assembling and guards `ReloadEvents.isInReload()`; no material state is cached at recipe load time.
- Vanilla and Modern Foundry items still use their existing melting recipes; the custom recipe only matches eligible MIAPI modular items.

## Tests

`companion-mods/modern-foundry-miapi-melting` builds with `gradlew build` and runs headless `gradlew runGameTestServer` against the local pack jars (Modern Foundry, extracted Hilt, MIAPI, Truly Modular, Architectury). The 8 GameTests cover iron sword head -> 180 mb molten iron at 800 K, summed same-material tool heads, wood/diamond/mixed-head rejection, visual-only/stored/stacked rejection, durability scaling + vanilla iron regression, arrow head by `arrow_head`, netherite explicit fluid mapping, and a full `SmelteryBlockEntity` melting inventory/tank cycle.
