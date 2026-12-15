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
const $KandelwickMobEffects = Java.loadClass('net.minecraft.world.effect.MobEffects')
const $KandelwickEffectInstance = Java.loadClass('net.minecraft.world.effect.MobEffectInstance')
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

// #242: the original 17x17x17 sphere scan did ~2,145 getBlockState calls per
// player per second through Rhino (~6% of the server tick). Jukeboxes are block
// entities, so instead walk only the already-loaded chunks overlapping the
// radius (at most 4 for r=8) and test their JukeboxBlockEntity instances.
function kandelwickHearsDisc(level, player) {
    let disc = kandelwickItem()
    if (disc == null) return false
    let px = Math.floor(player.getX())
    let py = Math.floor(player.getY())
    let pz = Math.floor(player.getZ())
    let r2 = KANDELWICK_RADIUS * KANDELWICK_RADIUS
    let cache = level.getChunkSource()
    for (let cx = (px - KANDELWICK_RADIUS) >> 4; cx <= (px + KANDELWICK_RADIUS) >> 4; cx++) {
        for (let cz = (pz - KANDELWICK_RADIUS) >> 4; cz <= (pz + KANDELWICK_RADIUS) >> 4; cz++) {
            let chunk = cache.getChunkNow(cx, cz)
            if (chunk == null) continue
            let bes = chunk.getBlockEntities()
            if (bes == null || bes.isEmpty()) continue
            let it = bes.values().iterator()
            while (it.hasNext()) {
                let be = it.next()
                if (!(be instanceof $KandelwickJukeboxBE)) continue
                let bp = be.getBlockPos()
                let dx = bp.getX() - px, dy = bp.getY() - py, dz = bp.getZ() - pz
                if (dx * dx + dy * dy + dz * dz > r2) continue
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
