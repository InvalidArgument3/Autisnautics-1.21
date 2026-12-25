;(() => {
    const $EntityJoinLevelEvent = Java.loadClass('net.neoforged.neoforge.event.entity.EntityJoinLevelEvent')

    NativeEvents.onEvent($EntityJoinLevelEvent, event => {
        if (String(event.getLevel().dimension) !== 'autisnautics:sky_islands') return
        if (String(event.getEntity().getType()).startsWith('spore:')) {
            event.setCanceled(true)
        }
    })
})()
