// priority: 2

// Alternative Klaxium Alloy (let_it_walk:klaxium_ingot) mixing recipe using
// Clay blocks in place of Soul Sand.
// Use raw custom JSON: the create.mixing builder emits tag ingredients with
// amount:1000, which Create's serializer counts as fluid inputs (4 > 2).
// Plain tag objects parse as item ingredients; the fluid uses the neoforge:single
// shape the builder itself emits.
if (Platform.isLoaded("let_it_walk") && Platform.isLoaded("create")) {
    ServerEvents.recipes(event => {
        event.custom({
            "type": "create:mixing",
            "ingredients": [
                { "tag": "c:ingots/iron" },
                { "tag": "c:ingots/copper" },
                { "tag": "c:ingots/copper" },
                { "item": "minecraft:clay" },
                { "item": "minecraft:clay" },
                { "type": "neoforge:single", "fluid": "minecraft:lava", "amount": 100 }
            ],
            "results": [
                { "id": "let_it_walk:klaxium_ingot" }
            ]
        }).id("kubejs:klaxium_ingot_from_clay")
    })
}
