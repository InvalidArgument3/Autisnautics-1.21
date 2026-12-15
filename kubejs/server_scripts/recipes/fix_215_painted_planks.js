// priority: 0

// #215: Regions Unexplored painted planks (and their slabs/stairs) ship with no recipe
// for the planks themselves. Add: 8 planks + 1 dye -> 8 painted planks (vanilla-style dyeing).
ServerEvents.recipes(event => {
    const colors = [
        "white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
        "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black",
    ]

    for (const color of colors) {
        event.shaped(
            Item.of(`regions_unexplored:${color}_painted_planks`, 8),
            ["PPP", "PDP", "PPP"],
            { P: "#minecraft:planks", D: `minecraft:${color}_dye` }
        ).id(`kubejs:painted_planks/${color}`)
    }
})
