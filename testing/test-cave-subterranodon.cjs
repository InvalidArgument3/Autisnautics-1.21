const assert = require('node:assert/strict')
const fs = require('node:fs')
const vm = require('node:vm')
let callback
vm.runInNewContext(fs.readFileSync('kubejs/server_scripts/cave_subterranodon_limit.js', 'utf8'), {
    EntityEvents: { spawned: (type, handler) => { assert.equal(type, 'alexscaves:subterranodon'); callback = handler } }
})
function scenario(wildCount, tame, named, dimension) {
    const tasks = []
    const level = { dimension, getAllEntities: () => mobs }
    const makeMob = (t, n) => ({
        level, server: { scheduleInTicks: (delay, task) => tasks.push(task) },
        getType: () => 'entity.alexscaves.subterranodon', isRemoved() { return !!this.removed },
        isTame: () => t, hasCustomName: () => n, discard() { this.removed = true }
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
console.log('Subterranodon limit scenarios passed')
