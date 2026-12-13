// priority: 0

// #211 / #212: Concentrated raw Iron, Copper, and Gold (found as rare loot/veins)
// yielded only 1 crushed ore in the Create Crushing Wheel vs ~3.25 from regular ores.
// Buff concentrated raw Iron/Copper/Gold to 5 crushed per raw ore (and 45 per raw block).
ServerEvents.recipes(event => {
    const metals = [
        { name: "iron", xp: 1 },
        { name: "copper", xp: 1 },
        { name: "gold", xp: 2 },
    ]

    for (const { name, xp } of metals) {
        event.remove({ id: `create:crushing/raw_${name}` })
        event.remove({ id: `create:crushing/raw_${name}_block` })

        event.custom({
            type: "create:crushing",
            ingredients: [{ tag: `c:raw_materials/${name}` }],
            processing_time: 400,
            results: [
                { id: `create:crushed_raw_${name}`, count: 5 },
                { id: "create:experience_nugget", count: xp, chance: 0.75 },
            ],
        }).id(`kubejs:crushing/concentrated_raw_${name}`)

        event.custom({
            type: "create:crushing",
            ingredients: [{ tag: `c:storage_blocks/raw_${name}` }],
            processing_time: 400,
            results: [
                { id: `create:crushed_raw_${name}`, count: 45 },
                { id: "create:experience_nugget", count: xp * 9, chance: 0.75 },
            ],
        }).id(`kubejs:crushing/concentrated_raw_${name}_block`)
    }
})
