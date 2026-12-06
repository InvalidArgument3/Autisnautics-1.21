// Retrogen boosted Lead & Gold sky-island veins into already-generated Overworld chunks.
// Calls the exact same PlacedFeatures from "Autisnautics Density Ores" via Minecraft's
// native PlacedFeature.placeWithBiomeCheck + ChunkGenerator pipeline.
// Persists a 1-byte marker per chunk in chunk NBT so each chunk runs at most once.
let autisOreRetrogen = null
;(function () {
    const RETROGEN_KEY = 'autis_retrogen_basic_metals_v2'
    const CHUNKS_PER_TICK = 2
    const FEATURE_IDS = [
        'autisnautics:ore/lead_galena_3',
        'autisnautics:ore/lead_galena_4',
        'autisnautics:ore/silver_3',
        'autisnautics:ore/silver_4',
        'autisnautics:ore/tin_cassiterite_3',
        'autisnautics:ore/tin_cassiterite_4',
        'autisnautics:ore/gold_3',
        'autisnautics:ore/gold_4',
        'autisnautics:ore/gold_5'
    ]

    const $ChunkDataLoad = Java.loadClass('net.neoforged.neoforge.event.level.ChunkDataEvent$Load')
    const $ChunkDataSave = Java.loadClass('net.neoforged.neoforge.event.level.ChunkDataEvent$Save')
    const $ChunkLoad = Java.loadClass('net.neoforged.neoforge.event.level.ChunkEvent$Load')
    const $ServerLevel = Java.loadClass('net.minecraft.server.level.ServerLevel')
    const $LevelChunk = Java.loadClass('net.minecraft.world.level.chunk.LevelChunk')
    const $Registries = Java.loadClass('net.minecraft.core.registries.Registries')
    const $ResourceLocation = Java.loadClass('net.minecraft.resources.ResourceLocation')
    const $BlockPos = Java.loadClass('net.minecraft.core.BlockPos')
    const $ChunkPos = Java.loadClass('net.minecraft.world.level.ChunkPos')
    const $WorldgenRandom = Java.loadClass('net.minecraft.world.level.levelgen.WorldgenRandom')
    const $LegacyRandomSource = Java.loadClass('net.minecraft.world.level.levelgen.LegacyRandomSource')
    const $ChunkPacket = Java.loadClass('net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket')
    const $ConcurrentHashMap = Java.loadClass('java.util.concurrent.ConcurrentHashMap')

    const doneChunks = $ConcurrentHashMap.newKeySet()
    const pendingKeys = $ConcurrentHashMap.newKeySet()
    const queue = []
    let cachedFeatures = null
    let stats = { processed: 0, placedChunks: 0, skippedNew: 0, errors: 0 }

    function isOverworld(event) {
        let lvl = event.getLevel()
        if (lvl == null) {
            let c = event.getChunk()
            if (c instanceof $LevelChunk) lvl = c.getLevel()
        }
        return (lvl instanceof $ServerLevel) && String(lvl.dimension) === 'minecraft:overworld'
    }

    function keyOf(cx, cz) {
        return cx + ',' + cz
    }

    function resolveFeatures(level) {
        if (cachedFeatures != null) return cachedFeatures
        let reg = level.registryAccess().registryOrThrow($Registries.PLACED_FEATURE)
        let list = []
        for (let i = 0; i < FEATURE_IDS.length; i++) {
            let pf = reg.get($ResourceLocation.parse(FEATURE_IDS[i]))
            if (pf != null) list.push({ id: FEATURE_IDS[i], feature: pf })
            else console.warn('[OreRetrogen] Missing placed_feature: ' + FEATURE_IDS[i])
        }
        cachedFeatures = list
        return cachedFeatures
    }

    function retrogenChunk(level, cx, cz) {
        let key = keyOf(cx, cz)
        if (doneChunks.contains(key)) return { skipped: true, placed: false }
        let cs = level.getChunkSource()
        if (!cs.hasChunk(cx, cz)) return { skipped: true, placed: false }
        let features = resolveFeatures(level)
        if (features.length === 0) return { skipped: true, placed: false }

        let gen = cs.getGenerator()
        let origin = new $BlockPos(cx << 4, 0, cz << 4)
        let rand = new $WorldgenRandom(new $LegacyRandomSource(0))
        let decSeed = rand.setDecorationSeed(level.getSeed(), cx << 4, cz << 4)
        let placedAny = false

        for (let i = 0; i < features.length; i++) {
            rand.setFeatureSeed(decSeed, i, 77)
            if (features[i].feature.placeWithBiomeCheck(level, gen, rand, origin)) {
                placedAny = true
            }
        }

        doneChunks.add(key)
        stats.processed++

        for (let dx = -1; dx <= 1; dx++) {
            for (let dz = -1; dz <= 1; dz++) {
                if (cs.hasChunk(cx + dx, cz + dz)) {
                    let nc = level.getChunk(cx + dx, cz + dz)
                    if (nc != null) nc.setUnsaved(true)
                }
            }
        }

        if (placedAny) {
            stats.placedChunks++
            try {
                let chunk = level.getChunk(cx, cz)
                let players = cs.chunkMap.getPlayers(new $ChunkPos(cx, cz), false)
                if (!players.isEmpty()) {
                    let pkt = new $ChunkPacket(chunk, level.getLightEngine(), null, null)
                    for (let pi = 0; pi < players.size(); pi++) {
                        players.get(pi).connection.send(pkt)
                    }
                }
            } catch (eSync) {
                console.warn('[OreRetrogen] chunk sync warn (' + key + '): ' + eSync)
            }
        }
        return { skipped: false, placed: placedAny }
    }

    NativeEvents.onEvent($ChunkDataLoad, event => {
        try {
            if (!isOverworld(event)) return
            let pos = event.getChunk().getPos()
            let key = keyOf(pos.x, pos.z)
            if (event.getData().getBoolean(RETROGEN_KEY)) {
                doneChunks.add(key)
            } else if (String(event.getType()) === 'LEVELCHUNK') {
                pendingKeys.add(key)
            }
        } catch (err) {
            stats.errors++
            console.warn('[OreRetrogen] ChunkDataLoad err: ' + err)
        }
    })

    NativeEvents.onEvent($ChunkDataSave, event => {
        try {
            if (!isOverworld(event)) return
            let pos = event.getChunk().getPos()
            if (doneChunks.contains(keyOf(pos.x, pos.z))) {
                event.getData().putBoolean(RETROGEN_KEY, true)
            }
        } catch (err) {
            stats.errors++
            console.warn('[OreRetrogen] ChunkDataSave err: ' + err)
        }
    })

    NativeEvents.onEvent($ChunkLoad, event => {
        try {
            if (!isOverworld(event)) return
            let chunk = event.getChunk()
            if (!(chunk instanceof $LevelChunk)) return
            let pos = chunk.getPos()
            let key = keyOf(pos.x, pos.z)
            if (event.isNewChunk()) {
                doneChunks.add(key)
                pendingKeys.remove(key)
                chunk.setUnsaved(true)
                stats.skippedNew++
                return
            }
            if (pendingKeys.remove(key) && !doneChunks.contains(key)) {
                queue.push({ cx: pos.x, cz: pos.z, key: key, tries: 0 })
            }
        } catch (err) {
            stats.errors++
            console.warn('[OreRetrogen] ChunkLoad err: ' + err)
        }
    })

    ServerEvents.tick(event => {
        if (queue.length === 0) return
        let level = event.server.overworld()
        if (level == null) return
        let cs = level.getChunkSource()
        let budget = CHUNKS_PER_TICK
        let deferred = []

        while (budget > 0 && queue.length > 0) {
            let item = queue.shift()
            if (doneChunks.contains(item.key)) continue
            if (!cs.hasChunk(item.cx, item.cz)) continue

            let neighborsReady = true
            for (let dx = -1; dx <= 1 && neighborsReady; dx++) {
                for (let dz = -1; dz <= 1; dz++) {
                    if (!cs.hasChunk(item.cx + dx, item.cz + dz)) {
                        neighborsReady = false
                        break
                    }
                }
            }
            if (!neighborsReady) {
                if (item.tries < 40) {
                    item.tries++
                    deferred.push(item)
                }
                continue
            }

            try {
                retrogenChunk(level, item.cx, item.cz)
            } catch (err) {
                stats.errors++
                console.warn('[OreRetrogen] place err (' + item.key + '): ' + err)
            }
            budget--
        }

        for (let di = 0; di < deferred.length; di++) {
            queue.push(deferred[di])
        }
    })

    autisOreRetrogen = {
        stats: () => ({
            processed: stats.processed,
            placedChunks: stats.placedChunks,
            skippedNew: stats.skippedNew,
            errors: stats.errors,
            queued: queue.length,
            doneCount: doneChunks.size()
        }),
        forceChunk: (level, cx, cz) => {
            doneChunks.remove(keyOf(cx, cz))
            return retrogenChunk(level, cx, cz)
        },
        isDone: (cx, cz) => doneChunks.contains(keyOf(cx, cz))
    }
})()
