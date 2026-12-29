// Bound loaded wild Subterranodons in the cave dimension, including egg
// hatchlings and mobs loaded from disk. Player-owned or named mobs are spared.
const CAVE_SUBTERRANODON_LIMIT = 30
const $CaveEntityRegistries = Java.loadClass('net.minecraft.core.registries.BuiltInRegistries')
function isCaveDimension(level) {
    let dim = level && level.dimension
    let key = (dim && typeof dim.location === 'function') ? dim.location() : dim
    return String(key) == 'dimension_of_caves:cave'
}
function wildCaveSubterranodon(mob) {
    let type = (mob.type !== undefined && mob.type !== null) ? mob.type : $CaveEntityRegistries.ENTITY_TYPE.getKey(mob.getType())
    return String(type) == 'alexscaves:subterranodon' &&
        !mob.isRemoved() && !mob.isTame() && !mob.hasCustomName() &&
        !mob.isLeashed() && !mob.isVehicle() && !mob.isPassenger()
}
EntityEvents.spawned('alexscaves:subterranodon', event => {
    let entity = event.getEntity()
    let level = entity.level
    if (!isCaveDimension(level)) return
    entity.server.scheduleInTicks(1, () => {
        if (!wildCaveSubterranodon(entity)) return
        let count = 0
        for (let mob of level.getAllEntities()) {
            if (wildCaveSubterranodon(mob)) count++
        }
        if (count > CAVE_SUBTERRANODON_LIMIT) entity.discard()
    })
})

// Animals normally persist, so retire wild mobs beyond the normal 128-block
// despawn distance. Check only while a non-spectator is in this dimension.
let caveSubterranodonTick = 0
ServerEvents.tick(event => {
    if (++caveSubterranodonTick % 200 != 0) return
    let level = event.server.getLevel('dimension_of_caves:cave')
    if (!level) return
    let players = event.server.getPlayerList().getPlayers()
    let nearbyPlayers = []
    for (let i = 0; i < players.size(); i++) {
        let player = players.get(i)
        if (!player.isSpectator() && isCaveDimension(player.level)) nearbyPlayers.push(player)
    }
    if (nearbyPlayers.length == 0) return
    // Collect first: discard() edits the map behind getAllEntities(), which makes
    // its live iterator return null or skip mobs.
    let distant = []
    for (let mob of level.getAllEntities()) {
        if (wildCaveSubterranodon(mob) && nearbyPlayers.every(player => mob.distanceToSqr(player) > 128 * 128)) distant.push(mob)
    }
    distant.forEach(mob => mob.discard())
})
