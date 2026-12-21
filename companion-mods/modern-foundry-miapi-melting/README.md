# Modern Foundry MIAPI Melting

Build with Java 21 and `./gradlew build` (`gradlew.bat build` on Windows). The jar is `build/libs/modernfoundrymiapi-1.0.0.jar`. The pack uses the copy in `.pakku/overrides/mods/`. Install the same jar on the client and dedicated server.

Truly Modular items normally have no Modern Foundry melting recipe because their material lives in the MIAPI `miapi:item_module` component, not in Tinkers NBT or a single item ID. This companion mod registers a Modern Foundry `IMeltingRecipe` (`modernfoundrymiapi:truly_modular_melting`) that the existing smeltery/foundry melting inventory finds for Truly Modular items.

Policy:

- Traverse the whole module tree and count every material-bearing module (`allowed_material` cost > 0): heads, blades, handles, guards, pommels, arrow parts, armor parts, etc. Modules without `allowed_material` or `miapi:empty` are skipped.
- Wood and other non-metal materials are excluded from molten output as before; a metal part with no clean Modern Foundry fluid fails the whole item closed.
- All counted metal parts are grouped by their resolved Modern Foundry molten fluid. Output for each fluid is `90 mb x summed material cost` (per material unit), rounded, scaled down by durability using Modern Foundry's `damagable_melting` conventions, and bounded by the counted cost. The primary (largest, deterministic tie-break) fluid is `getOutput`; the other fluids are emitted in the same melt.
- Modern Foundry's smeltery/foundry `SmelteryTank` can hold multiple fluids, so a narrow mixin (`MeltingModuleInventoryMixin`) routes this recipe's full fluid set through `MeltingModuleInventory.tryFillTank` transactionally: all fluids must fit before anything is filled or the item is consumed. The foundry subclass path (`ByproductMeltingModuleInventory`) is handled once, with no byproduct duplication. The single-tank Melter refuses multi-fluid items without consuming them; single-fluid items work there normally.
- Item count must be 1. Broken/visual-only items, forbidden items, items with stored stacks/inventories/gun magazines, and fully damaged items are rejected. Mixed head/metal materials are no longer rejected: each counted metal part contributes its own fluid.

Test with `./gradlew runGameTestServer` (`gradlew.bat runGameTestServer`). The 10 GameTests use the local pack jars (Foundry, extracted Hilt, MIAPI, Truly Modular, Architectury) and verify recipe registration, all-parts iron sword output (360 mb), tool head summing, mixed iron/copper/gold sword multi-fluid output, wood/non-metal skipping, broken/storage/stacked rejection, durability scaling, arrow head, netherite mapping, vanilla iron regression, the smeltery multi-fluid tank cycle, and no duplicate byproducts through the foundry path.
