// Suppress Cobblemon's first-join "Check out the starters!" and party-switch tutorial toasts.
// Does not lock starter selection; players can still press Right Arrow (or ~ -> Cobblemon) anytime.
const $CobblemonMain = Java.loadClass('com.cobblemon.mod.common.Cobblemon')
const $CobblemonStoreTypes = Java.loadClass('com.cobblemon.mod.common.api.storage.player.PlayerInstancedDataStoreTypes')

PlayerEvents.loggedIn(event => {
    try {
        let player = event.player
        let mgr = $CobblemonMain.INSTANCE.getPlayerDataManager()
        let data = mgr.getGenericData(player.getUUID())
        if (!data.getStarterPrompted() || !data.getPartySelectTutorialDone()) {
            data.setStarterPrompted(true)
            data.setPartySelectTutorialDone(true)
            mgr.saveSingle(data, $CobblemonStoreTypes.INSTANCE.getGENERAL())
            data.sendToPlayer(player)
        }
    } catch (e) {
        console.warn('[Autisnautics] Failed to suppress Cobblemon starter prompt: ' + e)
    }
})
