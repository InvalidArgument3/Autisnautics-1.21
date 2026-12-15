// priority: 0

ServerEvents.recipes(event => {
    // #184: duplicate plate -> wire recipes.
    // One iron/copper/gold plate input had up to five competing wire recipes:
    //   powergrid:recipe/cutting/{copper,gold,iron}_wire_cutting (create:cutting, x4 powergrid wire)
    //   createdieselgenerators:compat/createaddition/{copper,gold,iron}_wire (CDG wire_cutting, x1)
    //   createdieselgenerators:compat/immersiveengineering/copper_wire (CDG wire_cutting, x1 IE wire)
    //   createdieselgenerators:compat/electroenergetics/{copper,iron}_wire (CDG wire_cutting, x3)
    //   createaddition rolling of the plate (createaddition:*_plate -> *_wire)
    // All outputs sit in the same c:wires/<metal> tags, so EMI showed the same
    // input producing a pile of near-identical wire recipes and a mechanical
    // saw/wire mill had no unambiguous choice.
    // Fix: keep Powergrid cutting as the single canonical plate -> wire path
    // for copper/gold/iron (it is the power system the pack actually wires up,
    // and the x4 yield matches IE wirecoil expectations via c:wires/*).
    // Remove only the CDG compat wire_cutting duplicates for those three
    // metals. Aluminum/steel/electrum IE wires stay: Powergrid has no
    // equivalent wire type for them. CreateAddition rolling is left alone:
    // it is a distinct machine/process, not the reported IE-compat duplicate.
    const dupes = [
        "createdieselgenerators:compat/createaddition/copper_wire",
        "createdieselgenerators:compat/createaddition/gold_wire",
        "createdieselgenerators:compat/createaddition/iron_wire",
        "createdieselgenerators:compat/immersiveengineering/copper_wire",
        "createdieselgenerators:compat/electroenergetics/copper_wire",
        "createdieselgenerators:compat/electroenergetics/iron_wire",
        // Create's own IE compat saw recipe (2 IE copper wires per plate) vs
        // powergrid:cutting/copper_wire_cutting (4 per plate), reported in #184.
        "create:cutting/compat/immersiveengineering/wire_copper",
    ]
    dupes.forEach(id => event.remove({ id }))
})
