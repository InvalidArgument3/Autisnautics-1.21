// #560: NuclearCraft Neohaul's alloy furnace has no brass recipe by default.
ServerEvents.recipes(event => {
    if (!Platform.isLoaded("nuclearcraftneohaul") || !Item.exists("create:brass_ingot")) return

    event.custom({
        type: "nuclearcraftneohaul:alloy_furnace_recipe",
        itemIngredients: [
            {
                count: 1,
                ingredient: [
                    { tag: "c:ingots/copper" },
                    { tag: "c:dusts/copper" }
                ]
            },
            {
                count: 1,
                ingredient: [
                    { tag: "c:ingots/zinc" },
                    { tag: "c:dusts/zinc" }
                ]
            }
        ],
        itemProducts: [
            {
                count: 2,
                ingredient: {
                    item: "create:brass_ingot"
                }
            }
        ],
        powerModifier: 1.0,
        radiation: 0.0,
        timeModifier: 1.0
    }).id("kubejs:nuclearcraft_alloy_furnace/brass_ingot")
})
