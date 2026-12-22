// #402: match the staff sprite with a diagonal handle, gold fitting, and diamond tip.
ServerEvents.recipes(event => {
    event.remove({ id: "autisnautics_npc:command_staff" })
    event.shaped("autisnautics_npc:command_staff", [
        "  D",
        " G ",
        "S  "
    ], {
        D: "minecraft:diamond",
        G: "minecraft:gold_ingot",
        S: "minecraft:stick"
    }).id("kubejs:command_staff")
})
