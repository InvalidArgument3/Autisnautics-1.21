// priority: 1
// AE2 removed (swapped to Refined Storage): only run when AE2 is installed
if (Platform.isLoaded("ae2")) ServerEvents.recipes(event => {
    // restored original: event.remove({ output: "ae2:vibration_chamber" })

    // restored original: event.remove({ id: "ae2:transform/flawed_budding_quartz" })
    // restored original: event.remove({ id: "ae2:transform/chipped_budding_quartz" })
    // restored original: event.remove({ id: "ae2:transform/damaged_budding_quartz" })

    // Craftable Sky Stone from Obsidian + Certus Quartz
    event.shaped("4x ae2:sky_stone_block", [
        " O ",
        "OCO",
        " O "
    ], {
        O: "minecraft:obsidian",
        C: "ae2:certus_quartz_crystal"
    }).id("kubejs:ae2_sky_stone_from_obsidian_certus")
})
