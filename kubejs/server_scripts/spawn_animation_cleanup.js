// Restore mobs left inside Spawn Animations when its mod is removed. Runs only
// when a tagged entity joins a loaded chunk; untagged entities need no work.
EntityEvents.spawned(event => {
    let entity = event.getEntity()
    let tags = entity.getTags()
    let pending = ['ts.sa.to_hide', 'ts.sa.to_verify', 'ts.sa.verify', 'ts.sa.hidden', 'ts.sa.protected', 'ts.sa.ehs.saved', 'ts.sa.ehs.pehkui.shrunk', 'ts.sa.ehs.shrunk']
    if (!pending.some(tag => tags.contains(tag))) return

    let server = entity.server
    server.scheduleInTicks(1, () => {
        if (entity.isRemoved()) return
        let id = String(entity.getStringUUID ? entity.getStringUUID() : entity.getUuid())
        let dispatcher = server.getCommands().getDispatcher()
        let source = server.createCommandSourceStack().withSuppressedOutput()
        let run = command => {
            try {
                return dispatcher.execute(`execute as ${id} at @s run ${command}`, source)
            } catch (e) {
                return 0
            }
        }
        // 1.21.1 stores the original equipment in nested containers in ArmorItems[0].
        // Leave the saved tag in place if the expected format is absent.
        if (tags.contains('ts.sa.ehs.saved')) {
            let valid = run('execute if data entity @s ArmorItems[0].components."minecraft:container"[6].item.components."minecraft:custom_data"{TsSaveFormat:1}')
            for (let i = 0; i < 6 && valid; i++) {
                valid = run(`execute if data entity @s ArmorItems[0].components."minecraft:container"[${i}].item.id`)
            }
            if (valid) {
                run('data modify storage autisnautics:spawn_cleanup items set from entity @s ArmorItems[0].components."minecraft:container"')
                run('data modify storage autisnautics:spawn_cleanup armor set value [{},{},{},{}]')
                run('data modify storage autisnautics:spawn_cleanup hands set value [{},{}]')
                for (let i = 0; i < 6; i++) {
                    let slot = i < 4 ? `armor[${i}]` : `hands[${i - 4}]`
                    run(`data modify storage autisnautics:spawn_cleanup ${slot} set from storage autisnautics:spawn_cleanup items[${i}].item.components."minecraft:container"[0].item`)
                }
                run('data modify entity @s ArmorItems set from storage autisnautics:spawn_cleanup armor')
                run('data modify entity @s HandItems set from storage autisnautics:spawn_cleanup hands')
                run('tag @s remove ts.sa.ehs.saved')
            } else {
                console.warn(`[spawn-cleanup] Unknown saved equipment format on ${id}; retaining its saved data`)
            }
        }
        if (tags.contains('ts.sa.verify')) run('execute if score @s ts.sa.e.y matches -2147483648..2147483647 store result entity @s Pos[1] double 0.01 run scoreboard players get @s ts.sa.e.y')
        run('effect clear @s minecraft:invisibility')
        run('execute if score @s ts.sa.e.nbt.Inv matches 0 run data merge entity @s {Invulnerable:0b}')
        run('execute if score @s ts.sa.e.nbt.Sil matches 0 run data merge entity @s {Silent:0b}')
        run('execute if score @s ts.sa.e.nbt.CrCh matches 1 run data merge entity @s {powered:1b}')
        if (tags.contains('ts.sa.ehs.pehkui.shrunk')) {
            run('scale delay set pehkui:model_width 10 @s')
            run('scale delay set pehkui:model_height 10 @s')
            run('scale easing set pehkui:model_width pehkui:quadratic_in_out @s')
            run('scale easing set pehkui:model_height pehkui:quadratic_in_out @s')
            run('scale set pehkui:model_width 1 @s')
            run('scale set pehkui:model_height 1 @s')
            if (tags.contains('ts.sa.ehs.pehkui.hitbox')) run('scale reset pehkui:hitbox_height @s')
        }
        if (tags.contains('ts.sa.ehs.shrunk')) run('attribute @s minecraft:generic.scale modifier remove spawnanimations.ehs.scale')
        for (let tag of pending) if (tag != 'ts.sa.ehs.saved') run(`tag @s remove ${tag}`)
        run('tag @s remove ts.sa.ehs.pehkui.hitbox')
    })
})
