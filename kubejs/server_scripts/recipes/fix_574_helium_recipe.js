// #574: NuclearCraft Neohaul 0.10.10 has no Helium Collector or primary helium
// production recipe, which blocks liquid_helium (supercooler) and cryotheum
// (fluid enricher). Allow centrifuging collected nitrogen gas into helium.
ServerEvents.recipes(event => {
    if (!Platform.isLoaded("nuclearcraftneohaul")) return

    event.custom({
        type: "nuclearcraftneohaul:centrifuge_recipe",
        fluidIngredients: [
            {
                amount: 1000,
                ingredient: {
                    tag: "c:nitrogen"
                }
            }
        ],
        fluidProducts: [
            {
                amount: 1000,
                ingredient: {
                    fluid: "nuclearcraftneohaul:helium"
                }
            }
        ],
        powerModifier: 1.0,
        radiation: 0.0,
        timeModifier: 1.0
    }).id("kubejs:nuclearcraft_centrifuge/helium_from_nitrogen")
})
