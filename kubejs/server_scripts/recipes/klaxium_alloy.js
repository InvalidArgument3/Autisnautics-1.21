// priority: 2

// Alternative Klaxium Alloy (let_it_walk:klaxium_ingot) mixing recipe using
// Clay blocks in place of Soul Sand.
if (Platform.isLoaded("let_it_walk") && Platform.isLoaded("create")) {
    ServerEvents.recipes(event => {
        event.recipes.create.mixing("let_it_walk:klaxium_ingot", [
            "#c:ingots/iron",
            "#c:ingots/copper",
            "#c:ingots/copper",
            "minecraft:clay",
            "minecraft:clay",
            Fluid.sizedIngredientOf("minecraft:lava", 100)
        ]).id("kubejs:klaxium_ingot_from_clay")
    })
}
