// #174: KANDELWICK disc ("Hidden Between Fluent Waters",
// create_high_seas:music_disc_hidden_between_fluent_waters) should grant
// Water Breathing to players within 8 blocks while it plays in a jukebox
// (Create: Deep Seas wiki: "every player within 8 blocks can breathe
// underwater"). The upstream 3.4.7 jar ships that logic
// (FluentWatersJukebox), but it does not fire in this pack, and no pack
// config toggles it. This mirrors the upstream behaviour pack-side:
// every second, a non-spectator player within 8 blocks of a jukebox
// playing that disc gets Water Breathing I for 100 ticks (refreshed
// while the disc plays, ambient + show-icon like upstream).
const $KandelwickJukeboxBE = Java.loadClass('net.minecraft.world.level.block.entity.JukeboxBlockEntity')
const $KandelwickBlocks = Java.loadClass('net.minecraft.world.level.block.Blocks')
const $KandelwickMobEffects = Java.loadClass('net.minecraft.world.effect.MobEffects')
const $KandelwickEffectInstance = Java.loadClass('net.minecraft.world.effect.MobEffectInstance')
const $KandelwickBlockPos = Java.loadClass('net.minecraft.core.BlockPos')
const $KandelwickBuiltInRegistries = Java.loadClass('net.minecraft.core.registries.BuiltInRegistries')
const $KandelwickResourceLocation = Java.loadClass('net.minecraft.resources.ResourceLocation')

const KANDELWICK_DISC = 'create_high_seas:music_disc_hidden_between_fluent_waters'
const KANDELWICK_RADIUS = 8
let kandelwickTick = 0
let kandelwickDiscItem = null

function kandelwickItem() {
    if (kandelwickDiscItem != null) return kandelwickDiscItem
    try {
        let rl = $KandelwickResourceLocation.parse(KANDELWICK_DISC)
        let item = $KandelwickBuiltInRegistries.ITEM.get(rl)
        if (item != null) kandelwickDiscItem = item
    } catch (err) {
        console.log('[kandelwick-jukebox] disc lookup failed: ' + err)
    }
    return kandelwickDiscItem
}

function kandelwickHearsDisc(level, player) {
    let disc = kandelwickItem()
    if (disc == null) return false
    let px = Math.floor(player.getX())
    let py = Math.floor(player.getY())
    let pz = Math.floor(player.getZ())
    let jukebox = $KandelwickBlocks.JUKEBOX
    for (let x = px - KANDELWICK_RADIUS; x <= px + KANDELWICK_RADIUS; x++) {
        for (let y = py - KANDELWICK_RADIUS; y <= py + KANDELWICK_RADIUS; y++) {
            for (let z = pz - KANDELWICK_RADIUS; z <= pz + KANDELWICK_RADIUS; z++) {
                let dx = x - px, dy = y - py, dz = z - pz
                if (dx * dx + dy * dy + dz * dz > KANDELWICK_RADIUS * KANDELWICK_RADIUS) continue
                let pos = new $KandelwickBlockPos(x, y, z)
                let state = level.getBlockState(pos)
                // Explicit-signature call: plain state.is(Block) is ambiguous
                // with is(TagKey) under Rhino.
                if (state == null || !state['is(net.minecraft.world.level.block.Block)'](jukebox)) continue
                let be = level.getBlockEntity(pos)
                if (!(be instanceof $KandelwickJukeboxBE)) continue
                let songPlayer = be.getSongPlayer()
                if (songPlayer == null || !songPlayer.isPlaying()) continue
                // JukeboxSongPlayer's record accessor differs across builds
                // (getTheItem / getItem / getRecordStack); try each.
                let record = null
                try { record = songPlayer.getTheItem() } catch (e1) { /* next */ }
                if (record == null) { try { record = songPlayer.getItem() } catch (e2) { /* next */ } }
                if (record == null) { try { record = songPlayer.getRecordStack() } catch (e3) { /* next */ } }
                if (record != null && record['is(net.minecraft.world.item.Item)'](disc)) return true
            }
        }
    }
    return false
}

ServerEvents.tick(event => {
    kandelwickTick++
    if (kandelwickTick % 20 !== 0) return
    try {
        let server = event.server
        if (server == null) return
        // server.getPlayerList().getPlayers() is the pattern dev_bridge.js
        // uses; level.players() does not survive the KubeJS level wrapper.
        server.getPlayerList().getPlayers().forEach(player => {
            try {
                if (player.isSpectator()) return
                if (kandelwickHearsDisc(player.level, player)) {
                    player.addEffect(new $KandelwickEffectInstance($KandelwickMobEffects.WATER_BREATHING, 100, 0, true, true))
                }
            } catch (err) {
                console.log('[kandelwick-jukebox] player check failed: ' + err)
            }
        })
    } catch (err) {
        console.log('[kandelwick-jukebox] tick failed: ' + err)
    }
})

ServerEvents.loaded(event => {
    console.info('[Autisnautics] KANDELWICK disc jukebox grants Water Breathing within 8 blocks while playing (#174).')
})
