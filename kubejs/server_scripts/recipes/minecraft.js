ServerEvents.recipes(event => {
    event.shaped("minecraft:bundle", [
        "S",
        "L"
    ], {
        S: "minecraft:string",
        L: "minecraft:leather",
    })

    // #35: 9x charcoal should craft quark:charcoal_block (furnace/harness fuel), not chisel:charcoal/raw
    event.remove({ id: "chisel:charcoal/raw" })

    // #96: Supplementaries' sand -> suspicious_sand custom recipe matches any one
    // sand plus one other item, so paper+sand hits both it and Create sandpaper.
    // Keep suspicious gravel/bricks; only the sand variant conflicts.
    event.remove({ id: "supplementaries:sus_sand" })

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
