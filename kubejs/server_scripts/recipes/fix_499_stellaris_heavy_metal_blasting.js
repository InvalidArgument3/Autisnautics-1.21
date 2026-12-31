// #499: Epic Knights (magistuarmory) blasts minecraft:iron_ingot directly into
// magistuarmory:steel_ingot (unified to immersiveengineering:ingot_steel), which
// conflicts with stellaris:misc/heavy_metal_ingot_from_blasting and bypasses
// Immersive Engineering's Blast Furnace steel progression.
ServerEvents.recipes(event => {
    event.remove({ id: 'magistuarmory:furnace/steel_ingot_blasting' })
})
