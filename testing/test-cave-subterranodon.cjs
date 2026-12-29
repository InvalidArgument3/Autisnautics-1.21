const assert = require('node:assert/strict')
const fs = require('node:fs')
const vm = require('node:vm')
let callback
let tick
vm.runInNewContext(fs.readFileSync('kubejs/server_scripts/cave_subterranodon_limit.js', 'utf8'), {
    Java: { loadClass: () => ({ ENTITY_TYPE: { getKey: type => type } }) },
    ServerEvents: { tick: handler => { tick = handler } },
    EntityEvents: { spawned: (type, handler) => { assert.equal(type, 'alexscaves:subterranodon'); callback = handler } }
})
function scenario(wildCount, tame, named, dimension) {
    const tasks = []
    const level = { dimension, getAllEntities: () => mobs }
    const makeMob = (t, n) => ({
        level, server: { scheduleInTicks: (delay, task) => tasks.push(task) },
        getType: () => 'alexscaves:subterranodon', isRemoved() { return !!this.removed },
        isTame: () => t, hasCustomName: () => n, isLeashed: () => false,
        isVehicle: () => false, isPassenger: () => false, discard() { this.removed = true }
    })
    const mobs = Array.from({ length: wildCount }, () => makeMob(false, false))
    const subject = makeMob(tame, named)
    mobs.push(subject)
    callback({ getEntity: () => subject })
    tasks.forEach(task => task())
    return !!subject.removed
}
assert.equal(scenario(29, false, false, 'dimension_of_caves:cave'), false)
assert.equal(scenario(30, false, false, 'dimension_of_caves:cave'), true)
assert.equal(scenario(30, true, false, 'dimension_of_caves:cave'), false)
assert.equal(scenario(30, false, true, 'dimension_of_caves:cave'), false)
assert.equal(scenario(30, false, false, 'minecraft:overworld'), false)
let removed = false
const distant = {
    getType: () => 'alexscaves:subterranodon', isRemoved: () => false,
    isTame: () => false, hasCustomName: () => false, isLeashed: () => false,
    isVehicle: () => false, isPassenger: () => false, distanceToSqr: () => 129 * 129,
    discard: () => { assert.equal(iterating, false, 'discarded during entity iteration'); removed = true }
}
const player = { isSpectator: () => false, level: { dimension: 'dimension_of_caves:cave' } }
const server = {
    getLevel: () => ({ getAllEntities: function* () { iterating = true; yield distant; iterating = false } }),
    getPlayerList: () => ({ getPlayers: () => ({ size: () => 1, get: () => player }) })
}
for (let i = 0; i < 200; i++) tick({ server })
assert.equal(removed, true)
console.log('Subterranodon limit scenarios passed')
