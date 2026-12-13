// priority: 0

// #183: Gliders (vc_gliders) tag themselves into curios:cape / trinkets:chest/cape
// in addition to back/glider, but the glider does not activate when equipped in
// the cape slot. Remove gliders from cape slot tags so they only equip into the
// working back/glider slots.
ServerEvents.tags("item", event => {
    const gliders = [
        "#vc_gliders:gliders",
        "vc_gliders:paraglider_wood",
        "vc_gliders:paraglider_iron",
        "vc_gliders:paraglider_gold",
        "vc_gliders:paraglider_diamond",
        "vc_gliders:paraglider_netherite",
    ]
    for (const tag of ["curios:cape", "accessories:cape", "trinkets:chest/cape"]) {
        for (const item of gliders) {
            event.remove(tag, item)
        }
    }
})
