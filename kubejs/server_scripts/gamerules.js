// Default pack gamerules applied when a server/world loads.
ServerEvents.loaded(event => {
    let GameRules = Java.loadClass('net.minecraft.world.level.GameRules')
    let rule = event.server.getGameRules().getRule(GameRules.RULE_ANNOUNCE_ADVANCEMENTS)
    if (rule.get()) {
        rule.set(false, event.server)
        console.info('[Autisnautics] Disabled announceAdvancements gamerule.')
    }
})
