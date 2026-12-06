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
})
