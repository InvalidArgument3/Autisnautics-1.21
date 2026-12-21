// #402: give the Command Staff its own shape instead of the shovel column.
ServerEvents.recipes(event => {
    event.remove({ id: "autisnautics_npc:command_staff" })
    event.shaped("autisnautics_npc:command_staff", [
        " G ",
        "GSG",
        " S "
    ], {
        G: "minecraft:gold_ingot",
        S: "minecraft:stick"
    }).id("kubejs:command_staff")
})
