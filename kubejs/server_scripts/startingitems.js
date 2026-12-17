/**
 * One-time give of items to new players
 */

function isNpcBot(player) {
    try {
        if (player.getTags().contains('autisnautics_npc:bot')) return true
        return player.getGameProfile().getProperties().containsKey('autisnautics_npc:bot')
    } catch (e) {
        return false
    }
}

PlayerEvents.loggedIn(event => {
    if (isNpcBot(event.player)) return
    // Use persistent data instead of Game Stages for better reliability
    let data = event.player.persistentData
    if (!data.getBoolean("received_starting_items")) {
        data.putBoolean("received_starting_items", true)
        // Quest book stays its own item. Mod guidebooks are the Akashic Tome
        // from universal_tome.js, on a separate once-per-player flag.
        event.player.give("ftbquests:book")
        event.player.give("10x cobblemon:poke_ball")
        event.player.give("16x minecraft:coal_block")
        event.player.give("adventurers_harness_portals:copper_harness")
        event.player.give("sophisticatedbackpacks:backpack")

        // Modern Foundry 1.6.1 drops loose Materials and You copies into the hotbar
        // on first spawn. shouldSpawnWithTinkersBook=false does nothing in this
        // build: no class in the jar reads that option. Wait for the grant, then
        // strip the loose copies. The guide stays in the Akashic Tome.
        event.server.scheduleInTicks(60, () => {
            event.player.runCommandSilent("clear @s modernfoundry:materials_and_you")
        })
    }
})
