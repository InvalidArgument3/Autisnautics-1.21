// priority: 0

// #384: allow dyeing moss blocks into Deeper and Darker's blue-green blooming moss block
// using the vanilla 8-around-1 dyeing pattern (like stained glass).
ServerEvents.recipes(event => {
    event.shaped(Item.of("deeperdarker:blooming_moss_block", 8), [
        "MMM",
        "MDM",
        "MMM"
    ], {
        M: "minecraft:moss_block",
        D: "minecraft:cyan_dye"
    }).id("kubejs:dyeable_moss/blooming_moss_block")
})
