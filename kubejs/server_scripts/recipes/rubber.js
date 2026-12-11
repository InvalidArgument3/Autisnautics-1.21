// priority: 2
// Restored for #171: raw rubber -> rubber chain was lost in the chapter
// overhaul. Items are registered in startup_scripts/_a2_generate.js.
ServerEvents.recipes(event => {
    // Compacting 4 vines or flowers in a basin with 1000 mB water.
    event.recipes.create.compacting("kubejs:raw_rubber", [
        SizedIngredient.of("minecraft:vine", 4),
        Fluid.sizedIngredientOf("minecraft:water", 1000)
    ]).id("kubejs:compacting/raw_rubber_from_vines")
    event.recipes.create.compacting("kubejs:raw_rubber", [
        SizedIngredient.of("#minecraft:flowers", 4),
        Fluid.sizedIngredientOf("minecraft:water", 1000)
    ]).id("kubejs:compacting/raw_rubber_from_flowers")
    // Washing resin clumps yields raw rubber.
    event.recipes.create.splashing("kubejs:raw_rubber", "minecraft:resin_clump")
    event.smelting("kubejs:rubber", "kubejs:raw_rubber").xp(0).cookingTime(200)
    event.blasting("kubejs:rubber", "kubejs:raw_rubber").xp(0).cookingTime(100)
})
