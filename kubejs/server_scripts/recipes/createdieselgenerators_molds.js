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

    // #182: colliding sawmill (mechanical saw) mold recipes.
    // CDG ships four create:cutting recipes with the IDENTICAL input
    // c:plates/iron -> createdieselgenerators:mold differentiated only by the
    // mold_type component (bar/bowl/chain/lines). A mechanical saw on a belt
    // cannot distinguish them: feeding an iron plate matched all four and the
    // saw produced whichever converted first, and EMI listed four identical
    // sawmill entries for one input. The same iron-plate input is also the
    // first step of CDG engine-part assembly work, so a stray saw conversion
    // ate plate stock meant for engines.
    // Fix: remove all four cutting recipes and give every mold type the same
    // unambiguous crafting-table equivalent already used for chain (#153),
    // with distinct patterns so each mold_type stays player-selectable.
    // BlazingHot sturdy/clay/porcelain molds are separate items/recipes and
    // are untouched; CDG compression_molding engine recipes keep working
    // because the mold items (with components) are unchanged.
    ;["createdieselgenerators:cutting/bar_mold",
        "createdieselgenerators:cutting/bowl_mold",
        "createdieselgenerators:cutting/chain_mold",
        "createdieselgenerators:cutting/lines_mold"].forEach(id => event.remove({ id }))

    const moldPatterns = {
        bar:   ["II", "I "],
        bowl:  ["I I", " I "],
        lines: ["III"],
    }
    Object.entries(moldPatterns).forEach(([type, pattern]) => {
        event.custom({
            type: "minecraft:crafting_shaped",
            pattern,
            key: { I: { tag: "c:plates/iron" } },
            result: {
                id: "createdieselgenerators:mold",
                count: 1,
                components: { "createdieselgenerators:mold_type": `createdieselgenerators:${type}` }
            }
        }).id(`kubejs:createdieselgenerators/${type}_mold`)
    })
})
