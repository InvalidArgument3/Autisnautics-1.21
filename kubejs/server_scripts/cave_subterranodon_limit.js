// Bound loaded wild Subterranodons in the cave dimension, including egg
// hatchlings and mobs loaded from disk. Player-owned or named mobs are spared.
const CAVE_SUBTERRANODON_LIMIT = 30
EntityEvents.spawned('alexscaves:subterranodon', event => {
    let entity = event.getEntity()
    let level = entity.level
    if (String(level.dimension) != 'dimension_of_caves:cave') return
    entity.server.scheduleInTicks(1, () => {
        if (entity.isRemoved() || entity.isTame() || entity.hasCustomName()) return
        let count = 0
        for (let mob of level.getAllEntities()) {
            if (String(mob.getType()) == String(entity.getType()) && !mob.isRemoved() && !mob.isTame() && !mob.hasCustomName()) count++
        }
        if (count > CAVE_SUBTERRANODON_LIMIT) entity.discard()
    })
})
