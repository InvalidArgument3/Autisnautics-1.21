ServerEvents.recipes(event => {
    // #330: Allow converting Regions Unexplored saguaro cactus into regular cactus.
    event.shapeless("minecraft:cactus", [
        "regions_unexplored:saguaro_cactus"
    ]).id("kubejs:cactus_from_saguaro_cactus")

    // #230: Blackwood has no matching variant bookshelf.
    event.shaped("minecraft:bookshelf", [
        "PPP",
        "BBB",
        "PPP"
    ], {
        P: "regions_unexplored:blackwood_planks",
        B: "minecraft:book"
    }).id("kubejs:blackwood_bookshelf")

    // #111: Utilitarian adds "3 <wood> logs -> wood slabs" shaped recipes. Quark's
    // Slabs To Blocks recipe crawl keys slab -> the ingredient of any 3-in-a-row
    // slab recipe, so those recipes turned "2 spruce slabs -> 1 spruce log" (hidden
    // special recipe, not in JEI). Removing them lets the vanilla planks -> slabs
    // recipe drive the mapping again, so slabs only turn back into planks.
    let dupeWoods = ["oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry", "crimson", "warped", "bamboo"]
    dupeWoods.forEach(wood => {
        event.remove({ id: "utilitarian:utility/" + wood + "_logs_to_slabs" })
    })

    event.shaped("minecraft:bundle", [
        "S",
        "L"
    ], {
        S: "minecraft:string",
        L: "minecraft:leather",
    })

    // #35: 9x charcoal should craft quark:charcoal_block (furnace/harness fuel), not chisel:charcoal/raw
    event.remove({ id: "chisel:charcoal/raw" })

    // #79: regions_unexplored:raw_redstone_block is tagged as an ore, so the IE
    // crusher's generic c:ores/redstone recipe applies to it. Four redstone craft
    // one raw block, so cap the crush output at four (net neutral) instead of six.
    event.remove({ id: "immersiveengineering:crusher/ore_redstone" })
    event.custom({
        type: "immersiveengineering:crusher",
        energy: 6000,
        input: { tag: "c:ores/redstone" },
        result: { basePredicate: { item: "minecraft:redstone" }, count: 4 }
    }).id("immersiveengineering:crusher/ore_redstone")

    // #51: make Create & Engineer's Delight wheat flour interchangeable in all recipes
    event.replaceInput({ mod: "tmted" }, "tmted:wheat_flour", "#c:flours/wheat")
    event.remove({ id: "tmted:bottling/bottling_wheat_dough" })
    event.custom({
        type: "immersiveengineering:bottling_machine",
        fluid: { amount: 250, fluid: "minecraft:water" },
        input: { tag: "c:flours/wheat" },
        results: [{ id: "farmersdelight:wheat_dough" }]
    }).id("tmted:bottling/bottling_wheat_dough")
    event.remove({ id: "tmted:fermenter/ethanol_from_wheat_flour" })
    event.custom({
        type: "immersiveengineering:fermenter",
        energy: 6400,
        fluid: { amount: 80, id: "immersiveengineering:ethanol" },
        input: { tag: "c:flours/wheat" }
    }).id("tmted:fermenter/ethanol_from_wheat_flour")
})
