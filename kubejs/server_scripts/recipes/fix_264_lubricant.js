// priority: 0

// #264: Create-only processing of Immersive Petroleum lubricant.
// (#267 gasoline superheating is createaddition/recipe/liquid_burning/gasoline.json and
// #278 fluid-fuel buckets in the portable engine is neoforge/data_maps/item/furnace_fuels.json,
// both in the Autisnautics2 datapack.)
ServerEvents.recipes(event => {
    // The CDG refinery emits Immersive Petroleum lubricant as a byproduct, but
    // only IE/IP machines could process it. Create route (simpler, but lossier than
    // the IP hydrotreater: 1000 mB lubricant -> ~640 mB diesel, ~0.6 wax, ~3.6 sulfur).
    // Lubricant -> Sulfurized Diesel + Paraffin Wax
    event.recipes.create.mixing([
        Fluid.of("immersivepetroleum:diesel_sulfur", 800),
        CreateItem.of("immersivepetroleum:paraffin_wax", 0.75)
    ], [
        Fluid.sizedIngredientOf("immersivepetroleum:lubricant", 1000),
        Fluid.sizedIngredientOf("minecraft:water", 500)
    ]).heated().id("kubejs:petroleum/lubricant_to_sulfurized_diesel")
    // Sulfurized Diesel -> CDG Diesel + Sulfur
    event.recipes.create.mixing([
        Fluid.of("createdieselgenerators:diesel", 800),
        Item.of("immersiveengineering:dust_sulfur", 3),
        CreateItem.of("immersiveengineering:dust_sulfur", 0.75)
    ], [
        Fluid.sizedIngredientOf("immersivepetroleum:diesel_sulfur", 1000),
        Fluid.sizedIngredientOf("minecraft:water", 500)
    ]).heated().id("kubejs:petroleum/sulfurized_diesel_to_diesel")
})
