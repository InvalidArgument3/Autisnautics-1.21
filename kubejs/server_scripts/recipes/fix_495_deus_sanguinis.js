// #495: Neo Vitae blood orb tiers are 0-indexed (0..5, with neovitae:blood_orb_transcendent at tier 5).
// neovitae:alchemytable/deus_sanguinis_tome mistakenly requires upgradeLevel 6, making it uncraftable.
ServerEvents.recipes(event => {
    if (!Platform.isLoaded("neovitae")) return

    event.remove({ id: "neovitae:alchemytable/deus_sanguinis_tome" })

    event.custom({
        type: "neovitae:alchemytable",
        input: [
            { item: "neovitae:prismatic_spiritus_gem" },
            { item: "neovitae:hellforged_block" },
            { item: "neovitae:tabula_aetherea" },
            { item: "minecraft:nether_star" },
            { item: "minecraft:netherite_block" },
            { item: "minecraft:totem_of_undying" }
        ],
        output: {
            components: {
                "neovitae:upgrade_tome_data": {
                    exp: 1.0,
                    upgrade: "neovitae:deus_sanguinis"
                }
            },
            count: 1,
            id: "neovitae:upgrade_tome"
        },
        syphon: 1000000,
        ticks: 200,
        upgradeLevel: 5
    }).id("neovitae:alchemytable/deus_sanguinis_tome")
})
