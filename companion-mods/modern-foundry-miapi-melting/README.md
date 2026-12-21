# Modern Foundry MIAPI Melting

Build with Java 21 and `./gradlew build` (`gradlew.bat build` on Windows). The jar is `build/libs/modernfoundrymiapi-1.0.0.jar`. The pack uses the copy in `.pakku/overrides/mods/`. Install the same jar on the client and dedicated server.

Truly Modular items normally have no Modern Foundry melting recipe because their material lives in the MIAPI `miapi:item_module` component, not in Tinkers NBT or a single item ID. This companion mod registers a Modern Foundry `IMeltingRecipe` (`modernfoundrymiapi:truly_modular_melting`) that the existing smeltery/foundry melting inventory finds for Truly Modular items.

Policy:

- Only head/primary modules are considered, in this order: `head` (blades, tool heads, gauntlets, held heads), `arrow_head`, `bow_arms`, `crossbow_arms`, `helmet`. Other modules (handles, guards, pommels, cosmetics, trim, attachments) do not contribute.
- All selected head modules must resolve to one metal material; mixed head materials, non-metal materials, wood, composites/component materials, and unknown/missing materials fail closed.
- The output is the Modern Foundry molten metal fluid matching the material, discovered from Modern Foundry's material/casting registries (explicit aliases for shipped MIAPI metals, otherwise material-item matching, then the `modernfoundry:molten_<name>` convention). The fluid must be in `#modernfoundry:tooltips/metal`. A material with no such fluid is not melted.
- Output amount is `90 mb x head material cost` (from MIAPI `allowed_material.cost`), rounded, then scaled down by durability like Modern Foundry's `damagable_melting` recipes and floored to the 10 mb nugget unit where applicable.
- Item count must be 1. Broken/visual-only items, forbidden items, items with stored stacks/inventories/gun magazines, and fully damaged items are rejected. Melting consumes the item through Modern Foundry's normal smelting module only after the fluid can fit in the tank.

Test with `./gradlew runGameTestServer` (`gradlew.bat runGameTestServer`). The GameTests use the local pack jars (Foundry, extracted Hilt, MIAPI, Truly Modular, Architectury) and verify recipe registration, head-material selection, wood/non-metal/ambiguous rejection, storage/broken/stacked rejection, durability scaling, netherite mapping, the vanilla iron path, and a full `SmelteryBlockEntity` melting inventory/tank cycle.
