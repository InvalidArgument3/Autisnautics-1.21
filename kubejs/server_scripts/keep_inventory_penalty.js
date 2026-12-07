// Configures Keep Inventory Penalty (keepinventorypenalty 3.0.0) for 100% XP loss on death.
//
// Why this lives in KubeJS instead of config/ or defaultconfigs/:
// 1. KeepInventoryPenalty's ConfigManager hardcodes <world>/keepInventoryPenaltyConfig.json
//    (LevelResource.ROOT) and ignores config/ and defaultconfigs/, writing penaltyPercentage=0.5
//    on loadLevel if the world file does not exist yet. ServerEvents.loaded runs after loadLevel
//    so updating ConfigManager here persists penaltyPercentage=1.0 into the world folder for both
//    CT109 and newly created singleplayer worlds (and survives /reload).
// 2. ServerPlayerMixin only calls ServerPlayer.setExperienceLevels(0), leaving partial XP bar
//    progress (experienceProgress) and totalExperience untouched. Clearing them on death clone
//    ensures a true 100% XP wipe on respawn.

const $KipGameRules = Java.loadClass('net.minecraft.world.level.GameRules')
const $KipServerPlayer = Java.loadClass('net.minecraft.server.level.ServerPlayer')
const $KipPlayerCloneEvent = Java.loadClass('net.neoforged.neoforge.event.entity.player.PlayerEvent$Clone')

let $KipConfigManager = null
try {
    $KipConfigManager = Java.loadClass('com.fabforreal.keepinventorypenalty.config.ConfigManager')
} catch (e) {
    console.warn('[keep_inventory_penalty] KeepInventoryPenalty mod not present; skipping config bootstrap.')
}

ServerEvents.loaded(event => {
    if ($KipConfigManager == null) return
    try {
        let cfg = $KipConfigManager.GetConfig()
        if (cfg == null) return

        let changed = false
        if (!cfg.penaltyEnabled) {
            cfg.penaltyEnabled = true
            changed = true
        }
        if (Math.abs(Number(cfg.penaltyPercentage) - 1.0) > 1e-4) {
            cfg.penaltyPercentage = 1.0
            changed = true
        }
        if (cfg.randomPenaltyEnabled) {
            cfg.randomPenaltyEnabled = false
            changed = true
        }

        if (changed) {
            $KipConfigManager.SaveConfig(event.server, cfg)
            console.info('[Autisnautics] Configured Keep Inventory Penalty to 100% XP loss (penaltyPercentage=1.0).')
        }
    } catch (e) {
        console.error('[keep_inventory_penalty] Failed to configure ConfigManager: ' + e)
    }
})

NativeEvents.onEvent($KipPlayerCloneEvent, event => {
    if ($KipConfigManager == null) return
    try {
        if (!event.isWasDeath()) return
        let player = event.getEntity()
        if (!(player instanceof $KipServerPlayer)) return
        if (player.isSpectator()) return
        if (!player.level.getGameRules().getBoolean($KipGameRules.RULE_KEEPINVENTORY)) return

        let cfg = $KipConfigManager.GetConfig()
        if (cfg == null || !cfg.penaltyEnabled || cfg.randomPenaltyEnabled) return
        if (Number(cfg.penaltyPercentage) < 1.0 - 1e-4) return

        player.totalExperience = 0
        player.setExperienceLevels(0)
        player.setExperiencePoints(0)
    } catch (e) {
        console.error('[keep_inventory_penalty] PlayerCloneEvent error: ' + e)
    }
})
