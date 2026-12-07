// Default pack gamerules applied when a server/world loads.
ServerEvents.loaded(event => {
    let GameRules = Java.loadClass('net.minecraft.world.level.GameRules')
    let rules = event.server.getGameRules()

    let announce = rules.getRule(GameRules.RULE_ANNOUNCE_ADVANCEMENTS)
    if (announce.get()) {
        announce.set(false, event.server)
        console.info('[Autisnautics] Disabled announceAdvancements gamerule.')
    }

    let keepInv = rules.getRule(GameRules.RULE_KEEPINVENTORY)
    if (!keepInv.get()) {
        keepInv.set(true, event.server)
        console.info('[Autisnautics] Enabled keepInventory gamerule.')
    }
})
