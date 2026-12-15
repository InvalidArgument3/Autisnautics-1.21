// #174: KANDELWICK disc ("Hidden Between Fluent Waters",
// create_high_seas:music_disc_hidden_between_fluent_waters): every player within
// 8 blocks of a jukebox playing it can breathe underwater (Create: Deep Seas
// wiki), on land or aboard a Sable ship.
//
// The upstream 3.4.7 jar already does this (FluentWatersJukebox, a server-tick
// listener registered for every dist). Verified in-game on 2026-12-15: with this
// script removed, Water Breathing still arrives near a world jukebox, a
// jukebox on a Sable ship and in oceanworld:deepsea. So this script is only a
// watchdog:
//  * It finds players near a playing KANDELWICK jukebox using the same rules as
//    upstream (jukebox centre within 8 blocks of the player's position).
//  * If such a player has no Water Breathing, upstream failed: grant it here
//    and log a warning, so a broken upstream is visible instead of silent.
// Earlier versions (#176, #259) read the record from the JukeboxSongPlayer
// (getTheItem/getItem/getRecordStack), none of which exist on 1.21.1, inside
// empty catches, so they never matched anything. The record is on
// JukeboxBlockEntity.getTheItem().
//
// Cost: once per second per player, the block entities of the (at most 4)
// loaded chunks around the player are walked, plus the plots of Sable ships
// within 128 blocks. No per-block scan (#242).
const $KandelwickJukeboxBE = Java.loadClass('net.minecraft.world.level.block.entity.JukeboxBlockEntity')
const $KandelwickMobEffects = Java.loadClass('net.minecraft.world.effect.MobEffects')
const $KandelwickEffectInstance = Java.loadClass('net.minecraft.world.effect.MobEffectInstance')
const $KandelwickBuiltInRegistries = Java.loadClass('net.minecraft.core.registries.BuiltInRegistries')
const $KandelwickResourceLocation = Java.loadClass('net.minecraft.resources.ResourceLocation')
const $KandelwickChunkPos = Java.loadClass('net.minecraft.world.level.ChunkPos')
const $KandelwickVec3 = Java.loadClass('net.minecraft.world.phys.Vec3')
const $KandelwickVector3d = Java.loadClass('org.joml.Vector3d')
const KANDELWICK_SABLE = Platform.isLoaded('sable')

const KANDELWICK_DISC = 'create_high_seas:music_disc_hidden_between_fluent_waters'
const KANDELWICK_RADIUS = 8
const KANDELWICK_SHIP_REACH_SQR = 128 * 128
const KANDELWICK_EFFECT_TICKS = 100
const KANDELWICK_WARN_EVERY_MS = 60000
const KANDELWICK_MISSED_CHECKS = 2
let kandelwickTick = 0
let kandelwickDiscItem = null
let kandelwickApiChecked = false
let kandelwickLastWarn = {}
let kandelwickMissed = {}

function kandelwickWarn(key, msg) {
    let now = Date.now()
    if (kandelwickLastWarn[key] != null && now - kandelwickLastWarn[key] < KANDELWICK_WARN_EVERY_MS) return
    kandelwickLastWarn[key] = now
    console.warn('[kandelwick-jukebox] ' + msg)
}

function kandelwickItem() {
    if (kandelwickDiscItem != null) return kandelwickDiscItem
    let item = $KandelwickBuiltInRegistries.ITEM.get($KandelwickResourceLocation.parse(KANDELWICK_DISC))
    // Registry.get falls back to air for an unknown id.
    if (item == null || String(item) !== KANDELWICK_DISC) {
        throw new Error('disc item ' + KANDELWICK_DISC + ' is not registered')
    }
    kandelwickDiscItem = item
    return item
}

// True if be is a jukebox playing the KANDELWICK disc whose centre is within
// 8 blocks of (x, y, z). Both must be in the same coordinate space.
function kandelwickJukeboxHits(be, disc, x, y, z) {
    if (!(be instanceof $KandelwickJukeboxBE)) return false
    if (!kandelwickApiChecked) {
        kandelwickApiChecked = true
        if (typeof be.getTheItem !== 'function' || typeof be.getSongPlayer !== 'function') {
            console.error('[kandelwick-jukebox] JukeboxBlockEntity has no getTheItem/getSongPlayer; this script cannot work on this build')
        }
    }
    let songPlayer = be.getSongPlayer()
    if (songPlayer == null || !songPlayer.isPlaying()) return false
    let stack = be.getTheItem()
    if (stack == null || !stack['is(net.minecraft.world.item.Item)'](disc)) return false
    let bp = be.getBlockPos()
    let dx = bp.getX() + 0.5 - x, dy = bp.getY() + 0.5 - y, dz = bp.getZ() + 0.5 - z
    return dx * dx + dy * dy + dz * dz <= KANDELWICK_RADIUS * KANDELWICK_RADIUS
}

// Walk block entities of the chunks overlapping the radius around (x, y, z).
// getChunk(cx, cz) returns a LevelChunk or null; minCx..maxCz may be clamped.
function kandelwickScanChunks(getChunk, disc, x, y, z, minCx, maxCx, minCz, maxCz) {
    for (let cx = minCx; cx <= maxCx; cx++) {
        for (let cz = minCz; cz <= maxCz; cz++) {
            let chunk = getChunk(cx, cz)
            if (chunk == null) continue
            let bes = chunk.getBlockEntities()
            if (bes == null || bes.isEmpty()) continue
            let it = bes.values().iterator()
            while (it.hasNext()) {
                if (kandelwickJukeboxHits(it.next(), disc, x, y, z)) return true
            }
        }
    }
    return false
}

function kandelwickHearsDisc(level, player) {
    let disc = kandelwickItem()
    let px = player.getX(), py = player.getY(), pz = player.getZ()
    let r = KANDELWICK_RADIUS
    let cache = level.getChunkSource()
    let minCx = Math.floor(px - r) >> 4, maxCx = Math.floor(px + r) >> 4
    let minCz = Math.floor(pz - r) >> 4, maxCz = Math.floor(pz + r) >> 4
    if (kandelwickScanChunks(function (cx, cz) { return cache.getChunkNow(cx, cz) },
        disc, px, py, pz, minCx, maxCx, minCz, maxCz)) return true

    // Sable ship: its blocks live in a plot far from the world position, so map
    // the player into the ship's plot space and scan the plot's own chunks.
    // Sable's SubLevelContainer.getContainer(Level) is not callable from Rhino on a
    // dedicated server (its ClientLevel overload hides the whole method), so use
    // the mixin accessor that backs it.
    if (!KANDELWICK_SABLE) return false
    let container = level['sable$getPlotContainer']()
    if (container == null) return false
    let ships = container.getAllSubLevels()
    for (let i = 0; i < ships.size(); i++) {
        let ship = ships.get(i)
        let plot = ship.getPlot()
        if (ship.isRemoved() || plot == null) continue
        let pos = ship.logicalPose().position()
        let sx = pos.x() - px, sy = pos.y() - py, sz = pos.z() - pz
        if (sx * sx + sy * sy + sz * sz > KANDELWICK_SHIP_REACH_SQR) continue
        let local = ship.logicalPose()['transformPositionInverse(org.joml.Vector3d)'](new $KandelwickVector3d(px, py, pz))
        let bb = plot.getBoundingBox()
        if (bb == null) continue
        let lx = local.x, ly = local.y, lz = local.z
        let found = kandelwickScanChunks(function (cx, cz) { return plot.getChunk(plot.toLocal(new $KandelwickChunkPos(cx, cz))) },
            disc, lx, ly, lz,
            Math.max(Math.floor(lx - r) >> 4, bb.minX() >> 4), Math.min(Math.floor(lx + r) >> 4, bb.maxX() >> 4),
            Math.max(Math.floor(lz - r) >> 4, bb.minZ() >> 4), Math.min(Math.floor(lz + r) >> 4, bb.maxZ() >> 4))
        if (found) return true
    }
    return false
}

ServerEvents.tick(event => {
    kandelwickTick++
    if (kandelwickTick % 20 !== 0) return
    // server.getPlayerList().getPlayers() is the pattern dev_bridge.js uses;
    // level.players() does not survive the KubeJS level wrapper.
    let players = event.server.getPlayerList().getPlayers()
    for (let i = 0; i < players.size(); i++) {
        let player = players.get(i)
        try {
            let who = String(player.getGameProfile().getName())
            if (player.isSpectator() || !kandelwickHearsDisc(player.level, player) ||
                player.hasEffect($KandelwickMobEffects.WATER_BREATHING)) {
                delete kandelwickMissed[who]
                continue
            }
            // Upstream refreshes on its own 20-tick phase, so give it one full
            // second before deciding it has failed.
            kandelwickMissed[who] = (kandelwickMissed[who] || 0) + 1
            if (kandelwickMissed[who] < KANDELWICK_MISSED_CHECKS) continue
            kandelwickWarn('grant:' + player.getGameProfile().getName(),
                'upstream FluentWatersJukebox did not give Water Breathing to ' + player.getGameProfile().getName() +
                ' near a playing KANDELWICK disc; granting it from the pack script')
            player.addEffect(new $KandelwickEffectInstance($KandelwickMobEffects.WATER_BREATHING, KANDELWICK_EFFECT_TICKS, 0, true, true))
        } catch (err) {
            kandelwickWarn('fail:' + err, 'check failed for ' + player.getGameProfile().getName() + ': ' + err +
                (err.stack ? '\n' + err.stack : ''))
        }
    }
})

ServerEvents.loaded(event => {
    console.info('[Autisnautics] KANDELWICK disc jukebox watchdog active: upstream grants Water Breathing within 8 blocks, this script backs it up and warns if upstream fails (#174).')
})
