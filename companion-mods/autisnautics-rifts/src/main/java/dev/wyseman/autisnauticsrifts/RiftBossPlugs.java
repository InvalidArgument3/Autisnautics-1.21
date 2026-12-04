package dev.wyseman.autisnauticsrifts;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Toggleable, Cataclysm-aware boss plug system for dimensional floor rifts.
 *
 * When enabled in RiftConfig and L_Ender's Cataclysm is installed:
 * - Floor rifts for boundaries 1_2 through 7_8 (Deep Sea down to The Nether) are sealed
 *   at the bottom with an indestructible bedrock plug and capped with the corresponding
 *   Cataclysm boss structure centered directly on the rift disc.
 * - Structure placement is time-sliced (chunk-by-chunk across ticks) and water-filled
 *   rifts (Deep Sea) automatically submerge and waterlog all air inside the structure.
 * - Defeating the mapped Cataclysm boss near a sealed rift unseals it and rapidly
 *   clears the entire structure and full rift disc chunk-by-chunk via direct section writes.
 */
public final class RiftBossPlugs {
    private static final Logger LOGGER = LoggerFactory.getLogger("AutisnauticsRifts");
    private static final long PLACE_BUDGET_NS = 5_000_000L;
    private static final long CLEAR_BUDGET_NS = 8_000_000L;
    public static final int SEAL_LAYERS = 3;

    public record PlugSpec(
        String boundary,
        ResourceLocation structureId,
        ResourceLocation bossEntityId,
        String bossName
    ) {}

    private static final Map<String, PlugSpec> BY_BOUNDARY = Map.of(
        "1_2", new PlugSpec("1_2", ResourceLocation.parse("cataclysm:sunken_city"), ResourceLocation.parse("cataclysm:the_leviathan"), "The Leviathan"),
        "2_3", new PlugSpec("2_3", ResourceLocation.parse("cataclysm:ancient_factory"), ResourceLocation.parse("cataclysm:the_harbinger"), "The Harbinger"),
        "3_4", new PlugSpec("3_4", ResourceLocation.parse("cataclysm:ruined_citadel"), ResourceLocation.parse("cataclysm:ender_guardian"), "Ender Guardian"),
        "4_5", new PlugSpec("4_5", ResourceLocation.parse("cataclysm:frosted_prison"), ResourceLocation.parse("cataclysm:maledictus"), "Maledictus"),
        "5_6", new PlugSpec("5_6", ResourceLocation.parse("cataclysm:cursed_pyramid"), ResourceLocation.parse("cataclysm:ancient_remnant"), "Ancient Remnant"),
        "6_7", new PlugSpec("6_7", ResourceLocation.parse("cataclysm:soul_black_smith"), ResourceLocation.parse("cataclysm:netherite_monstrosity"), "Netherite Monstrosity"),
        "7_8", new PlugSpec("7_8", ResourceLocation.parse("cataclysm:burning_arena"), ResourceLocation.parse("cataclysm:ignis"), "Ignis")
    );

    private static final Map<ResourceLocation, PlugSpec> BY_BOSS = new HashMap<>();
    static {
        for (PlugSpec spec : BY_BOUNDARY.values()) {
            BY_BOSS.put(spec.bossEntityId(), spec);
        }
    }

    private record PendingPlace(ServerLevel level, RiftBoundary.Face face, PlugSpec spec, BlockPos center) {}

    private static final Deque<PendingPlace> PLAN_QUEUE = new ArrayDeque<>();
    private static final Set<String> PLAN_ENQUEUED = new HashSet<>();
    private static final Deque<PlaceJob> PLACE_JOBS = new ArrayDeque<>();
    private static final Deque<ClearJob> CLEAR_QUEUE = new ArrayDeque<>();
    private static final Set<String> CLEAR_ACTIVE = new HashSet<>();
    private static int tickCounter = 0;

    private RiftBossPlugs() {}

    public static boolean isActive() {
        return RiftConfig.CATACLYSM_BOSS_PLUGS.get() && ModList.get().isLoaded("cataclysm");
    }

    @Nullable
    public static PlugSpec specForFace(RiftBoundary.Face face) {
        if (!isActive() || face == null || face.isCeiling() || face.isAbyssShaft() || !face.enabled()) {
            return null;
        }
        return BY_BOUNDARY.get(face.boundary());
    }

    @Nullable
    public static BlockPos resolveRiftCenter(ServerLevel level, RiftBoundary.Face face, int x, int z) {
        RiftTarget target = RiftLocator.findNearestRift(level, new BlockPos(x, face.anchorY(), z), false);
        if (!target.found()) {
            return null;
        }
        return new BlockPos(target.targetX(), face.anchorY(), target.targetZ());
    }

    public static boolean isSealed(ServerLevel level, RiftBoundary.Face face, int x, int z) {
        if (specForFace(face) == null) {
            return false;
        }
        BlockPos center = resolveRiftCenter(level, face, x, z);
        if (center == null) {
            return false;
        }
        String key = RiftSealSavedData.keyOf(face.boundary(), center.getX(), center.getZ());
        return !RiftSealSavedData.get(level).isUnsealed(key);
    }

    public static void maybeSchedulePlug(ServerLevel level, RiftBoundary.Face face, int chunkX, int chunkZ) {
        PlugSpec spec = specForFace(face);
        if (spec == null) return;
        int midX = chunkX * 16 + 8;
        int midZ = chunkZ * 16 + 8;
        BlockPos center = resolveRiftCenter(level, face, midX, midZ);
        if (center == null) return;
        int centerCx = SectionPos.blockToSectionCoord(center.getX());
        int centerCz = SectionPos.blockToSectionCoord(center.getZ());
        if (Math.abs(centerCx - chunkX) > 2 || Math.abs(centerCz - chunkZ) > 2) {
            return;
        }
        String key = RiftSealSavedData.keyOf(face.boundary(), center.getX(), center.getZ());
        RiftSealSavedData seals = RiftSealSavedData.get(level);
        if (seals.isUnsealed(key) || seals.isPlaced(key)) {
            return;
        }
        String queueKey = level.dimension().location() + "|" + key;
        if (PLAN_ENQUEUED.add(queueKey)) {
            PLAN_QUEUE.addLast(new PendingPlace(level, face, spec, center));
        }
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        if (!isActive()) return;

        // 1. Periodically check near players for any sealed rifts whose plug hasn't been planned yet
        if (++tickCounter % 40 == 0) {
            for (ServerLevel level : event.getServer().getAllLevels()) {
                RiftBoundary.Face floor = RiftBoundary.resolveFace(level, false);
                PlugSpec spec = specForFace(floor);
                if (spec == null) continue;
                for (ServerPlayer player : level.players()) {
                    BlockPos p = player.blockPosition();
                    BlockPos center = resolveRiftCenter(level, floor, p.getX(), p.getZ());
                    if (center == null) continue;
                    long dx = center.getX() - p.getX();
                    long dz = center.getZ() - p.getZ();
                    if (dx * dx + dz * dz <= 192L * 192L) {
                        String key = RiftSealSavedData.keyOf(floor.boundary(), center.getX(), center.getZ());
                        RiftSealSavedData seals = RiftSealSavedData.get(level);
                        if (!seals.isUnsealed(key) && !seals.isPlaced(key)) {
                            String qk = level.dimension().location() + "|" + key;
                            if (PLAN_ENQUEUED.add(qk)) {
                                PLAN_QUEUE.addLast(new PendingPlace(level, floor, spec, center));
                            }
                        }
                    }
                }
            }
        }

        // 2. Plan at most one structure start per tick (fast: no chunk gen)
        PendingPlace next = PLAN_QUEUE.pollFirst();
        if (next != null) {
            String key = RiftSealSavedData.keyOf(next.face().boundary(), next.center().getX(), next.center().getZ());
            String qk = next.level().dimension().location() + "|" + key;
            PLAN_ENQUEUED.remove(qk);
            RiftSealSavedData seals = RiftSealSavedData.get(next.level());
            if (!seals.isUnsealed(key) && !seals.isPlaced(key)) {
                placePlugStructure(next.level(), next.face(), next.spec(), next.center());
            }
        }

        // 3. Time-slice chunk placement for planned plug structures (max 5ms/tick)
        if (!PLACE_JOBS.isEmpty()) {
            long placeDeadline = System.nanoTime() + PLACE_BUDGET_NS;
            while (!PLACE_JOBS.isEmpty() && System.nanoTime() < placeDeadline) {
                PlaceJob job = PLACE_JOBS.peekFirst();
                if (job.step(placeDeadline)) {
                    PLACE_JOBS.pollFirst();
                    LOGGER.info("[RiftBossPlugs] Finished placing {} plug for boundary {} at ({}, {}) ({} chunks)",
                        job.spec.structureId(), job.face.boundary(), job.center.getX(), job.center.getZ(), job.chunksPlaced);
                } else {
                    break;
                }
            }
        }

        // 4. Time-slice active full-clear jobs (max 8ms/tick, direct section writes)
        if (!CLEAR_QUEUE.isEmpty()) {
            long clearDeadline = System.nanoTime() + CLEAR_BUDGET_NS;
            while (!CLEAR_QUEUE.isEmpty() && System.nanoTime() < clearDeadline) {
                ClearJob job = CLEAR_QUEUE.peekFirst();
                if (job.step(clearDeadline)) {
                    CLEAR_QUEUE.pollFirst();
                    CLEAR_ACTIVE.remove(job.activeKey);
                    LOGGER.info("[RiftBossPlugs] Completed full clear of {} at ({}, {}) — {} chunks, {} blocks cleared",
                        job.face.boundary(), job.center.getX(), job.center.getZ(), job.chunksCleared, job.clearedBlocks);
                    broadcastToDimension(job.level, Component.literal(
                        "The " + job.face.neighborName() + " Rift at (" + job.center.getX() + ", " + job.center.getZ() + ") is now completely open!"
                    ).withStyle(ChatFormatting.AQUA));
                } else {
                    break;
                }
            }
        }
    }

    @Nullable
    public static BoundingBox placePlugStructure(ServerLevel level, RiftBoundary.Face face, PlugSpec spec, BlockPos center) {
        String key = RiftSealSavedData.keyOf(face.boundary(), center.getX(), center.getZ());
        RiftSealSavedData seals = RiftSealSavedData.get(level);
        if (seals.isUnsealed(key)) {
            return null;
        }
        var structRegistry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        Structure structure = structRegistry.get(spec.structureId());
        if (structure == null) {
            LOGGER.warn("[RiftBossPlugs] Structure {} not found in registry; cannot plug rift {}", spec.structureId(), key);
            return null;
        }

        ChunkGenerator chunkGen = level.getChunkSource().getGenerator();
        ChunkPos centerChunk = new ChunkPos(center);
        StructureStart start = structure.generate(
            level.registryAccess(),
            chunkGen,
            chunkGen.getBiomeSource(),
            level.getChunkSource().randomState(),
            level.getStructureManager(),
            level.getSeed(),
            centerChunk,
            0,
            level,
            holder -> true
        );
        if (!start.isValid() || start.getPieces().isEmpty()) {
            LOGGER.warn("[RiftBossPlugs] Structure {} generated empty start at {}", spec.structureId(), center);
            return null;
        }

        BoundingBox raw = computePiecesBox(start);
        int rawMidX = (raw.minX() + raw.maxX()) / 2;
        int rawMidZ = (raw.minZ() + raw.maxZ()) / 2;
        int dx = center.getX() - rawMidX;
        int dz = center.getZ() - rawMidZ;
        int targetMinY = Math.max(face.lo() + SEAL_LAYERS, level.getMinBuildHeight() + SEAL_LAYERS);
        int dy = targetMinY - raw.minY();
        int maxAllowedY = level.getMaxBuildHeight() - 4;
        if (raw.maxY() + dy > maxAllowedY) {
            dy = maxAllowedY - raw.maxY();
        }

        for (StructurePiece piece : start.getPieces()) {
            piece.move(dx, dy, dz);
        }
        BoundingBox placedBox = computePiecesBox(start);
        seals.recordPlaced(key, face.boundary(), center.getX(), center.getZ(), placedBox);

        String jobKey = level.dimension().location() + "|" + key;
        PLACE_JOBS.addLast(new PlaceJob(jobKey, level, face, spec, center, start, chunkGen, placedBox));
        LOGGER.info("[RiftBossPlugs] Scheduled time-sliced {} plug for boundary {} at ({}, {}) box={}",
            spec.structureId(), face.boundary(), center.getX(), center.getZ(), placedBox);
        return placedBox;
    }

    private static BoundingBox computePiecesBox(StructureStart start) {
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (StructurePiece p : start.getPieces()) {
            BoundingBox b = p.getBoundingBox();
            if (b.minX() < minX) minX = b.minX();
            if (b.minY() < minY) minY = b.minY();
            if (b.minZ() < minZ) minZ = b.minZ();
            if (b.maxX() > maxX) maxX = b.maxX();
            if (b.maxY() > maxY) maxY = b.maxY();
            if (b.maxZ() > maxZ) maxZ = b.maxZ();
        }
        return new BoundingBox(minX, minY, minZ, maxX, maxY, maxZ);
    }

    private static void postProcessPlugChunk(ServerLevel level, LevelChunk chunk, RiftBoundary.Face face, DensityFunction density, BoundingBox box, int cx, int cz) {
        int minY = level.getMinBuildHeight();
        int maxY = level.getMaxBuildHeight();
        int lo = Math.max(face.lo(), minY);
        int sealTop = Math.min(lo + SEAL_LAYERS, maxY);
        int bx = cx * 16;
        int bz = cz * 16;
        boolean modified = false;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        // 1. Submerge air & waterlog blocks inside the structure box for water-filled dimensions (Deep Sea)
        if (face.fillType() == RiftBoundary.FillType.WATER) {
            int subLo = Math.max(box.minY(), minY);
            int subHi = Math.min(box.maxY() + 1, maxY);
            BlockState water = Blocks.WATER.defaultBlockState();
            for (int y = subLo; y < subHi; y++) {
                LevelChunkSection section = chunk.getSection(chunk.getSectionIndex(y));
                int ly = y & 15;
                for (int lx = 0; lx < 16; lx++) {
                    int x = bx + lx;
                    if (x < box.minX() || x > box.maxX()) continue;
                    for (int lz = 0; lz < 16; lz++) {
                        int z = bz + lz;
                        if (z < box.minZ() || z > box.maxZ()) continue;
                        BlockState cur = section.getBlockState(lx, ly, lz);
                        if (cur.isAir()) {
                            section.setBlockState(lx, ly, lz, water, false);
                            modified = true;
                        } else if (cur.hasProperty(BlockStateProperties.WATERLOGGED)
                            && !cur.getValue(BlockStateProperties.WATERLOGGED)) {
                            section.setBlockState(lx, ly, lz, cur.setValue(BlockStateProperties.WATERLOGGED, true), false);
                            modified = true;
                        }
                    }
                }
            }
        }

        // 2. Reinforce indestructible bedrock seal directly beneath the rift disc
        BlockState bedrock = Blocks.BEDROCK.defaultBlockState();
        for (int lx = 0; lx < 16; lx++) {
            int x = bx + lx;
            for (int lz = 0; lz < 16; lz++) {
                int z = bz + lz;
                if (!RiftLocator.isRiftColumn(level, density, face, x, z)) continue;
                for (int y = lo; y < sealTop; y++) {
                    LevelChunkSection section = chunk.getSection(chunk.getSectionIndex(y));
                    int ly = y & 15;
                    BlockState cur = section.getBlockState(lx, ly, lz);
                    if (!cur.is(Blocks.BEDROCK)) {
                        if (cur.hasBlockEntity()) {
                            pos.set(x, y, z);
                            chunk.removeBlockEntity(pos);
                        }
                        section.setBlockState(lx, ly, lz, bedrock, false);
                        modified = true;
                    }
                }
            }
        }

        if (modified) {
            chunk.setUnsaved(true);
            resendChunk(level, chunk);
        }
    }

    private static void resendChunk(ServerLevel level, LevelChunk chunk) {
        ChunkPos cp = chunk.getPos();
        var players = level.getChunkSource().chunkMap.getPlayers(cp, false);
        if (!players.isEmpty()) {
            ClientboundLevelChunkWithLightPacket pkt = new ClientboundLevelChunkWithLightPacket(
                chunk, level.getLightEngine(), null, null
            );
            for (ServerPlayer player : players) {
                player.connection.send(pkt);
            }
        }
    }

    public static void onLivingDeath(LivingDeathEvent event) {
        if (!isActive()) return;
        LivingEntity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel level)) return;

        ResourceLocation entityId = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        PlugSpec spec = BY_BOSS.get(entityId);
        if (spec == null) return;

        RiftBoundary.Face floor = RiftBoundary.resolveFace(level, false);
        if (floor == null || !floor.enabled() || !spec.boundary().equals(floor.boundary())) {
            return;
        }

        BlockPos deathPos = entity.blockPosition();
        BlockPos center = resolveRiftCenter(level, floor, deathPos.getX(), deathPos.getZ());
        if (center == null) return;

        long dx = center.getX() - deathPos.getX();
        long dz = center.getZ() - deathPos.getZ();
        int maxDist = RiftConfig.BOSS_UNSEAL_SEARCH_RADIUS.get();
        if (dx * dx + dz * dz > (long) maxDist * maxDist) {
            return;
        }

        unsealAndClear(level, floor, spec, center);
    }

    public static boolean unsealAndClear(ServerLevel level, RiftBoundary.Face face, @Nullable PlugSpec spec, BlockPos center) {
        String key = RiftSealSavedData.keyOf(face.boundary(), center.getX(), center.getZ());
        RiftSealSavedData seals = RiftSealSavedData.get(level);
        boolean newlyUnsealed = seals.markUnsealed(key);
        RiftSealSavedData.PlugRecord placed = seals.getPlaced(key);

        String activeKey = level.dimension().location() + "|" + key;

        // Cancel any in-flight PlaceJob for this rift so it doesn't write behind the ClearJob
        Iterator<PlaceJob> it = PLACE_JOBS.iterator();
        while (it.hasNext()) {
            if (it.next().jobKey.equals(activeKey)) {
                it.remove();
            }
        }

        if (CLEAR_ACTIVE.add(activeKey)) {
            CLEAR_QUEUE.addLast(new ClearJob(activeKey, level, face, center, placed != null ? placed.box() : null));
        }

        if (newlyUnsealed) {
            String bossLabel = spec != null ? spec.bossName() : "The guardian";
            broadcastToDimension(level, Component.literal(
                bossLabel + " has fallen! The " + face.neighborName() + " Rift seal at (" + center.getX() + ", " + center.getZ() + ") is shattering!"
            ).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            level.playSound(null, center.getX(), Math.max(face.lo() + 8, level.getMinBuildHeight() + 8), center.getZ(),
                SoundEvents.END_PORTAL_SPAWN, SoundSource.AMBIENT, 2.5F, 0.75F);
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER,
                center.getX() + 0.5, face.lo() + 8.0, center.getZ() + 0.5,
                8, 12.0, 6.0, 12.0, 0.1);
        }
        return true;
    }

    private static void broadcastToDimension(ServerLevel level, Component msg) {
        for (ServerPlayer player : level.players()) {
            player.sendSystemMessage(msg);
        }
    }

    /**
     * Time-sliced structure placement job: places chunks within a 5ms/tick budget,
     * submerging water-dimension structures and reinforcing the bedrock seal.
     */
    private static final class PlaceJob {
        final String jobKey;
        final ServerLevel level;
        final RiftBoundary.Face face;
        final PlugSpec spec;
        final BlockPos center;
        final StructureStart start;
        final ChunkGenerator chunkGen;
        final DensityFunction density;
        final BoundingBox box;
        final int minCx, maxCx, minCz, maxCz;
        int curCx, curCz;
        int chunksPlaced = 0;

        PlaceJob(String jobKey, ServerLevel level, RiftBoundary.Face face, PlugSpec spec, BlockPos center,
                 StructureStart start, ChunkGenerator chunkGen, BoundingBox box) {
            this.jobKey = jobKey;
            this.level = level;
            this.face = face;
            this.spec = spec;
            this.center = center;
            this.start = start;
            this.chunkGen = chunkGen;
            this.density = level.getChunkSource().randomState().router().finalDensity();
            this.box = box;
            this.minCx = SectionPos.blockToSectionCoord(box.minX());
            this.maxCx = SectionPos.blockToSectionCoord(box.maxX());
            this.minCz = SectionPos.blockToSectionCoord(box.minZ());
            this.maxCz = SectionPos.blockToSectionCoord(box.maxZ());
            this.curCx = minCx;
            this.curCz = minCz;
        }

        boolean step(long deadlineNs) {
            while (curCx <= maxCx) {
                while (curCz <= maxCz) {
                    if (chunksPlaced > 0 && System.nanoTime() >= deadlineNs) {
                        return false;
                    }
                    int cx = curCx;
                    int cz = curCz++;
                    ChunkPos cp = new ChunkPos(cx, cz);
                    LevelChunk chunk = level.getChunk(cx, cz);
                    BoundingBox chunkBox = new BoundingBox(
                        cp.getMinBlockX(), level.getMinBuildHeight(), cp.getMinBlockZ(),
                        cp.getMaxBlockX(), level.getMaxBuildHeight() - 1, cp.getMaxBlockZ()
                    );
                    start.placeInChunk(level, level.structureManager(), chunkGen, level.getRandom(), chunkBox, cp);
                    postProcessPlugChunk(level, chunk, face, density, box, cx, cz);
                    chunksPlaced++;
                    if (System.nanoTime() >= deadlineNs) {
                        return false;
                    }
                }
                curCz = minCz;
                curCx++;
            }
            return true;
        }
    }

    /**
     * Fast, chunk-based full-clear job using direct LevelChunkSection writes + block entity
     * cleanup + chunk packet resend. Dissolves BOTH the entire Cataclysm structure bounding box
     * AND the entire rift disc (including the bedrock seal) back to the rift's natural fill
     * (WATER in Deep Sea, AIR in lower dimensions) in ~2-3 seconds with no lag spikes.
     */
    private static final class ClearJob {
        final String activeKey;
        final ServerLevel level;
        final RiftBoundary.Face face;
        final BlockPos center;
        @Nullable final BoundingBox structBox;
        final DensityFunction density;
        final int minCx, maxCx, minCz, maxCz;
        final int minY, maxY;
        int curCx, curCz;
        int chunksCleared = 0;
        long clearedBlocks = 0;

        ClearJob(String activeKey, ServerLevel level, RiftBoundary.Face face, BlockPos center, @Nullable BoundingBox structBox) {
            this.activeKey = activeKey;
            this.level = level;
            this.face = face;
            this.center = center;
            this.structBox = structBox;
            this.density = level.getChunkSource().randomState().router().finalDensity();

            int r = RiftConfig.MAX_RIFT_RADIUS.get() + 6;
            int loX = center.getX() - r;
            int hiX = center.getX() + r;
            int loZ = center.getZ() - r;
            int hiZ = center.getZ() + r;
            if (structBox != null) {
                loX = Math.min(loX, structBox.minX() - 2);
                hiX = Math.max(hiX, structBox.maxX() + 2);
                loZ = Math.min(loZ, structBox.minZ() - 2);
                hiZ = Math.max(hiZ, structBox.maxZ() + 2);
            }
            this.minCx = SectionPos.blockToSectionCoord(loX);
            this.maxCx = SectionPos.blockToSectionCoord(hiX);
            this.minCz = SectionPos.blockToSectionCoord(loZ);
            this.maxCz = SectionPos.blockToSectionCoord(hiZ);
            this.minY = level.getMinBuildHeight();
            this.maxY = level.getMaxBuildHeight();
            this.curCx = minCx;
            this.curCz = minCz;
        }

        boolean step(long deadlineNs) {
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            int discLo = Math.max(face.lo(), minY);
            int discHi = Math.min(face.hi(), maxY);

            while (curCx <= maxCx) {
                while (curCz <= maxCz) {
                    if (chunksCleared > 0 && System.nanoTime() >= deadlineNs) {
                        return false;
                    }
                    int cx = curCx;
                    int cz = curCz++;
                    int bx = cx * 16;
                    int bz = cz * 16;

                    LevelChunk chunk = level.getChunk(cx, cz);
                    boolean modified = false;

                    for (int lx = 0; lx < 16; lx++) {
                        int x = bx + lx;
                        for (int lz = 0; lz < 16; lz++) {
                            int z = bz + lz;
                            boolean inRift = RiftLocator.isRiftColumn(level, density, face, x, z);
                            boolean inStruct = structBox != null
                                && x >= structBox.minX() - 1 && x <= structBox.maxX() + 1
                                && z >= structBox.minZ() - 1 && z <= structBox.maxZ() + 1;
                            if (!inRift && !inStruct) continue;

                            int yLo = inRift ? discLo : Math.max(structBox.minY(), minY);
                            int yHi = inRift ? discHi : Math.min(structBox.maxY() + 2, maxY);
                            if (inRift && inStruct) {
                                yLo = Math.min(discLo, Math.max(structBox.minY(), minY));
                                yHi = Math.max(discHi, Math.min(structBox.maxY() + 2, maxY));
                            }

                            for (int y = yLo; y < yHi; y++) {
                                LevelChunkSection section = chunk.getSection(chunk.getSectionIndex(y));
                                int ly = y & 15;
                                BlockState cur = section.getBlockState(lx, ly, lz);
                                BlockState target = face.fillBlockStateAt(y);
                                if (cur.is(target.getBlock()) || (cur.isAir() && target.isAir())) {
                                    continue;
                                }
                                if (cur.hasBlockEntity()) {
                                    pos.set(x, y, z);
                                    chunk.removeBlockEntity(pos);
                                }
                                section.setBlockState(lx, ly, lz, target, false);
                                modified = true;
                                clearedBlocks++;
                            }
                        }
                    }

                    if (modified) {
                        chunk.setUnsaved(true);
                        resendChunk(level, chunk);
                    }
                    chunksCleared++;
                    if (System.nanoTime() >= deadlineNs) {
                        return false;
                    }
                }
                curCz = minCz;
                curCx++;
            }
            return true;
        }
    }
}
