// priority: 0

ServerEvents.recipes(event => {
    // #153: CDG's chain mold is only obtainable from a Create mechanical saw
    // cutting an iron plate (createdieselgenerators:cutting/chain_mold, result
    // is the mold item carrying the createdieselgenerators:mold_type=chain
    // component). The recipe loads and c:plates/iron is populated, but players
    // cannot hand-craft the mold and EMI/JEI lookup by the mold item does not
    // surface the component variant. Add a crafting-table equivalent with the
    // identical output (item + mold_type component) so it is craftable.
    event.custom({
        type: "minecraft:crafting_shaped",
        pattern: ["I"],
        key: {
            I: { tag: "c:plates/iron" }
        },
        result: {
            id: "createdieselgenerators:mold",
            count: 1,
            components: {
                "createdieselgenerators:mold_type": "createdieselgenerators:chain"
            }
        }
    }).id("kubejs:createdieselgenerators/chain_mold")
})
