# Issue #412: Truly Modular smelting in Modern Foundry

Owner policy (item 554): count all material-bearing parts of the Truly Modular item for recycling; exclude wood/non-metal from fluid output; metals melt into their matching Modern Foundry molten fluid in a smeltery; fail closed when a counted metal has no clean fluid.

## Implementation

Companion mod: `companion-mods/modern-foundry-miapi-melting` (mod id `modernfoundrymiapi`, jar `.pakku/overrides/mods/modernfoundrymiapi-1.0.0.jar`).

- `dev.wyseman.modernfoundrymiapi.MiapiFoundryMeltingRecipe` implements `modernmods.modernfoundry.library.recipe.melting.IMeltingRecipe` and is registered under `modernfoundrymiapi:truly_modular_melting` by `ModernFoundryMiapiCompat` via `SimpleRecipeSerializer`.
- `src/main/resources/data/modernfoundrymiapi/recipe/truly_modular_melting.json` loads the recipe into the `modernfoundry:melting` recipe type (`IMeltingRecipe.getType()` -> `TinkerRecipeTypes.MELTING`), so Modern Foundry's normal `MeltingModule` / `MeltingModuleInventory` path finds it with `RecipeManager.getRecipeFor`.
- `dev.wyseman.modernfoundrymiapi.mixin.MeltingModuleInventoryMixin` intercepts `MeltingModuleInventory.tryFillTank` only when the recipe is this companion recipe and calls `fillAllFluids`, which checks tank space and fills the primary fluid plus all secondary fluids atomically for `SmelteryTank`. The foundry subclass's `handleByproducts` then adds nothing (no duplicates). Modern Foundry's smeltery and foundry both use `SmelteryTank`, which supports multiple fluids; the single-tank Melter rejects mixed-fluid items without consuming them.

## Material and output derivation

1. Eligible item: `ModularItem.isModularItem(stack)` and `ModularItem.isModularItemNoComponent(stack)` (rejects visual-only/broken `miapi:modular_broken_item`), not in `miapi:forbidden`, count == 1, not fully damaged, and no non-empty `miapi:stack_storage`, `mi:inventory`, or `mi:gun_magazine`.
2. Walk `ItemModule.getModules(stack).getFlatList()` (max 256 nodes). Every module with `AllowedMaterial.property` present is material-bearing; its cost is `AllowedMaterial.getMaterialCost(instance)` (must be positive/finite). Total counted cost is capped at 64 units.
3. Resolve each material-bearing module's `MaterialProperty.getMaterial(instance)`. Null/composite/component/sentinel materials fail closed. Non-metal materials (wood, stone, crystal, fabric, etc.) are skipped as before. Each metal material resolves to a Modern Foundry molten fluid; any metal that cannot resolve a clean fluid fails the whole item closed so no counted value is lost.
4. Resolve the Modern Foundry molten fluid:
   - explicit aliases for shipped MIAPI metals (`miapi:metal/iron|copper|gold|netherite` -> `modernfoundry:molten_*`),
   - otherwise match the MIAPI material's stated ingredient items against `MaterialRecipeCache.getAllRecipes()` to get one Modern Foundry material, then `MaterialCastingLookup.getCastingFluids` or the `modernfoundry:molten_<path>` convention,
   - otherwise fall back to `modernfoundry:molten_<last path segment>`.
   The resulting fluid must be registered and in `#modernfoundry:tooltips/metal`; temperature is the casting recipe temperature or `IMeltingRecipe.getTemperature(fluid)`.
5. Group all counted metal costs by resolved fluid (merging materials that resolve to the same molten fluid). For each fluid: `round(casting fluid unit amount * summed cost)` (90 mb per material unit for metals), scaled down by remaining durability using Modern Foundry's `damagable_melting` conventions and bounded by raw amount. Outputs are ordered by amount descending then fluid ID (primary first, then secondary fluids); recipe temperature is the hottest counted fluid; time uses `IMeltingRecipe.calcTimeForAmount(hottestTemperature, totalOutputAmount)`.

## Edge cases and dupe safety

- Mixed-material tools emit one molten fluid per distinct counted metal, all in one melt; values are summed per fluid, not lost or duplicated.
- Wood/non-metal parts are skipped per owner policy; if no counted metal remains the item does not melt.
- Null/composite/component/unknown material-bearing modules fail closed rather than silently losing material.
- Broken/visual-only, forbidden, stacked (count > 1), fully damaged, and inventory/storage-containing items are rejected before output.
- Output is bounded by summed module `allowed_material.cost` and reduced by durability; the item is consumed only after the full fluid set fits in the tank (atomic fill/rollback on `SmelteryTank`), and Foundry's byproduct subclass path does not duplicate fluids.
- Recipe resolves lazily on the server when matching/assembling and guards `ReloadEvents.isInReload()`; no material state is cached at recipe load time.
- Vanilla and Modern Foundry items still use their existing melting recipes; the custom recipe only matches eligible MIAPI modular items.

## Tests

`companion-mods/modern-foundry-miapi-melting` builds with `gradlew build` and runs headless `gradlew runGameTestServer` against the local pack jars (Modern Foundry, extracted Hilt, MIAPI, Truly Modular, Architectury). The 10 GameTests cover iron sword all-parts output (360 mb) at 800 K, same-material tool head summing, mixed iron/copper/gold multi-fluid output, wood/diamond skipping and wood-only/non-metal-only rejection, visual-only/stored/stacked rejection, durability scaling + vanilla iron regression, arrow head output, netherite mapping, and full `SmelteryBlockEntity` and `FoundryBlockEntity` mixed-fluid tank cycles with no duplicate byproducts.
