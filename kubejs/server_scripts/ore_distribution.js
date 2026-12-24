// /oredistribution [radiusChunks] - debug command to report local ore counts
// across loaded chunks centered on the caller's position.
// Usage:
//   /oredistribution        (default radiusChunks = 1, i.e. 3x3 chunks)
//   /oredistribution <0..4> (scans (2r+1)x(2r+1) chunks)

const $ODComponent = Java.loadClass('net.minecraft.network.chat.Component')
const $ODBuiltInRegistries = Java.loadClass('net.minecraft.core.registries.BuiltInRegistries')
const $ODRegistries = Java.loadClass('net.minecraft.core.registries.Registries')
const $ODResourceLocation = Java.loadClass('net.minecraft.resources.ResourceLocation')
const $ODTagKey = Java.loadClass('net.minecraft.tags.TagKey')
const $ODMutableBlockPos = Java.loadClass('net.minecraft.core.BlockPos$MutableBlockPos')
const $ODIntegerArgumentType = Java.loadClass('com.mojang.brigadier.arguments.IntegerArgumentType')

const OD_ORES_TAG = $ODTagKey.create($ODRegistries.BLOCK, $ODResourceLocation.parse('c:ores'))
const OD_DEFAULT_RADIUS = 1
const OD_MAX_RADIUS = 4
const OD_MAX_RESULTS = 20

function runOreDistribution(ctx, radiusChunks) {
    try {
        let src = ctx.source
        let level = src.getLevel()
        let pos = src.getPosition()
        let centerChunkX = Math.floor(pos.x()) >> 4
        let centerChunkZ = Math.floor(pos.z()) >> 4

        let minY = level.getMinBuildHeight()
        let maxY = level.getMaxBuildHeight() - 1
        let mpos = new $ODMutableBlockPos()

        let counts = {}
        let minYs = {}
        let maxYs = {}
        let totalOres = 0
        let chunksScanned = 0
        let chunksSkipped = 0

        for (let cx = centerChunkX - radiusChunks; cx <= centerChunkX + radiusChunks; cx++) {
            for (let cz = centerChunkZ - radiusChunks; cz <= centerChunkZ + radiusChunks; cz++) {
                if (!level.hasChunk(cx, cz)) {
                    chunksSkipped++
                    continue
                }
                let chunk = level.getChunk(cx, cz)
                let startX = cx << 4
                let startZ = cz << 4
                chunksScanned++

                for (let x = 0; x < 16; x++) {
                    for (let z = 0; z < 16; z++) {
                        for (let y = minY; y <= maxY; y++) {
                            mpos.set(startX + x, y, startZ + z)
                            let state = chunk.getBlockState(mpos)
                            if (!state.is(OD_ORES_TAG)) continue

                            let key = String($ODBuiltInRegistries.BLOCK.getKey(state.getBlock()))
                            if (counts[key] === undefined) {
                                counts[key] = 0
                                minYs[key] = y
                                maxYs[key] = y
                            }
                            counts[key]++
                            if (y < minYs[key]) minYs[key] = y
                            if (y > maxYs[key]) maxYs[key] = y
                            totalOres++
                        }
                    }
                }
            }
        }

        let entries = Object.keys(counts).map(function (k) {
            return { id: k, count: counts[k], minY: minYs[k], maxY: maxYs[k] }
        })
        entries.sort(function (a, b) {
            return b.count - a.count
        })

        let dimId = String(level.dimension().location())
        let header = '[oredistribution] ' + dimId + ' | center chunk (' + centerChunkX + ', ' + centerChunkZ + ')' +
            ' | radius ' + radiusChunks + ' (' + chunksScanned + ' loaded' +
            (chunksSkipped > 0 ? ', ' + chunksSkipped + ' unloaded skipped' : '') + ')' +
            ' | total #c:ores: ' + totalOres
        src.sendSuccess(() => $ODComponent.literal(header), false)

        if (entries.length === 0) {
            src.sendSuccess(() => $ODComponent.literal('  No #c:ores blocks found in scanned area.'), false)
            return 1
        }

        let limit = Math.min(entries.length, OD_MAX_RESULTS)
        for (let i = 0; i < limit; i++) {
            let e = entries[i]
            let pct = totalOres > 0 ? ((e.count * 100) / totalOres).toFixed(1) : '0.0'
            let line = '  ' + e.id + ': ' + e.count + ' (' + pct + '%, y=' + e.minY + '..' + e.maxY + ')'
            src.sendSuccess(() => $ODComponent.literal(line), false)
        }
        if (entries.length > OD_MAX_RESULTS) {
            let more = '  ... and ' + (entries.length - OD_MAX_RESULTS) + ' more ore types.'
            src.sendSuccess(() => $ODComponent.literal(more), false)
        }

        return 1
    } catch (err) {
        console.error('[oredistribution] failed: ' + err)
        ctx.source.sendFailure($ODComponent.literal('[oredistribution] failed: ' + err))
        return 0
    }
}

ServerEvents.commandRegistry(event => {
    const { commands: Commands } = event
    event.register(
        Commands.literal('oredistribution')
            .requires(src => src.hasPermission(2))
            .executes(ctx => runOreDistribution(ctx, OD_DEFAULT_RADIUS))
            .then(
                Commands.argument('radiusChunks', $ODIntegerArgumentType.integer(0, OD_MAX_RADIUS))
                    .executes(ctx => runOreDistribution(ctx, $ODIntegerArgumentType.getInteger(ctx, 'radiusChunks')))
            )
    )
})
