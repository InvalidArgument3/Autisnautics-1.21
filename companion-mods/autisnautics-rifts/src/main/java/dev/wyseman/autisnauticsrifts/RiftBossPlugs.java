package dev.wyseman.autisnauticsrifts;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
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
import net.minecraft.world.phys.AABB;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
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
 * - Water-filled rifts (Deep Sea) automatically submerge and waterlog all air inside the
 *   placed structure.
 * - Item-gated Cataclysm altars and dormant bosses at sealed rifts can be summoned or
 *   awakened simply by right-clicking (no sacrifice/offering item required).
 * - If all players fighting a rift boss die (party wipe), the boss resets (despawning
 *   altar-summoned bosses and restoring their altar, or resetting dormant/pre-spawned
 *   bosses to full health at their arena).
 * - Defeating the mapped Cataclysm boss near a sealed rift unseals it and carves out the
 *   standard circular rift cylinder cleanly through both the structure and bedrock seal.
 */
public final class RiftBossPlugs {
    private static final Logger LOGGER = LoggerFactory.getLogger("AutisnauticsRifts");
    private static final long PLACE_BUDGET_NS = 5_000_000L;
    private static final long CLEAR_BUDGET_NS = 8_000_000L;
    private static final int RESET_PLAYER_RANGE = 128;
    private static final int RESET_EMPTY_CHECKS = 5; // 5 checks * 20 ticks = 5 seconds
    public static final int SEAL_LAYERS = 3;

    public enum SpawnKind {
        ALTAR_SUMMONED,   // Leviathan, Ignis, Maledictus — despawn & restore altar on wipe
        DORMANT_AWAKENED, // Harbinger, Ancient Remnant — return to dormant + full HP on wipe
        PRE_SPAWNED       // Ender Guardian, Netherite Monstrosity — heal to full + return home on wipe
    }

    public record PlugSpec(
        String boundary,
        ResourceLocation structureId,
        ResourceLocation bossEntityId,
        String bossName,
        SpawnKind spawnKind,
        @Nullable ResourceLocation altarBlockId,
        @Nullable ResourceLocation offeringItemId
    ) {}

    private static final Map<String, PlugSpec> BY_BOUNDARY = Map.of(
        "1_2", new PlugSpec("1_2", ResourceLocation.parse("cataclysm:sunken_city"), ResourceLocation.parse("cataclysm:the_leviathan"), "The Leviathan",
            SpawnKind.ALTAR_SUMMONED, ResourceLocation.parse("cataclysm:altar_of_abyss"), ResourceLocation.parse("cataclysm:abyssal_sacrifice")),
        "2_3", new PlugSpec("2_3", ResourceLocation.parse("cataclysm:ancient_factory"), ResourceLocation.parse("cataclysm:the_harbinger"), "The Harbinger",
            SpawnKind.DORMANT_AWAKENED, null, null),
        "3_4", new PlugSpec("3_4", ResourceLocation.parse("cataclysm:ruined_citadel"), ResourceLocation.parse("cataclysm:ender_guardian"), "Ender Guardian",
            SpawnKind.PRE_SPAWNED, null, null),
        "4_5", new PlugSpec("4_5", ResourceLocation.parse("cataclysm:frosted_prison"), ResourceLocation.parse("cataclysm:maledictus"), "Maledictus",
            SpawnKind.ALTAR_SUMMONED, ResourceLocation.parse("cataclysm:cursed_tombstone"), null),
        "5_6", new PlugSpec("5_6", ResourceLocation.parse("cataclysm:cursed_pyramid"), ResourceLocation.parse("cataclysm:ancient_remnant"), "Ancient Remnant",
            SpawnKind.DORMANT_AWAKENED, null, null),
        "6_7", new PlugSpec("6_7", ResourceLocation.parse("cataclysm:soul_black_smith"), ResourceLocation.parse("cataclysm:netherite_monstrosity"), "Netherite Monstrosity",
            SpawnKind.PRE_SPAWNED, null, null),
        "7_8", new PlugSpec("7_8", ResourceLocation.parse("cataclysm:burning_arena"), ResourceLocation.parse("cataclysm:ignis"), "Ignis",
            SpawnKind.ALTAR_SUMMONED, ResourceLocation.parse("cataclysm:altar_of_fire"), ResourceLocation.parse("cataclysm:burning_ashes"))
    );

    private static final Map<ResourceLocation, PlugSpec> BY_BOSS = new HashMap<>();
    private static final Map<ResourceLocation, PlugSpec> BY_ALTAR = new HashMap<>();
    static {
        for (PlugSpec spec : BY_BOUNDARY.values()) {
            BY_BOSS.put(spec.bossEntityId(), spec);
            if (spec.altarBlockId() != null) {
                BY_ALTAR.put(spec.altarBlockId(), spec);
            }
        }
    }

    private record PendingPlace(ServerLevel level, RiftBoundary.Face face, PlugSpec spec, BlockPos center) {}
    private record AltarRemember(BlockPos pos, BlockState state) {}

    private static final class WipeTracker {
        final ServerLevel level;
        final PlugSpec spec;
        final BlockPos riftCenter;
        int emptyChecks = 0;

        WipeTracker(ServerLevel level, PlugSpec spec, BlockPos riftCenter) {
            this.level = level;
            this.spec = spec;
            this.riftCenter = riftCenter;
        }
    }

    private static final Deque<PendingPlace> PLAN_QUEUE = new ArrayDeque<>();
    private static final Set<String> PLAN_ENQUEUED = new HashSet<>();
    private static final Deque<PlaceJob> PLACE_JOBS = new ArrayDeque<>();
    private static final Deque<ClearJob> CLEAR_QUEUE = new ArrayDeque<>();
    private static final Set<String> CLEAR_ACTIVE = new HashSet<>();
    private static final Map<String, AltarRemember> REMEMBERED_ALTARS = new HashMap<>();
    private static final Map<UUID, WipeTracker> WIPE_WATCH = new HashMap<>();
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

    // =========================================================================
    // Free Right-Click Altar Summoning & Dormant Boss Awakening
    // =========================================================================

    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!isActive() || event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getLevel() instanceof ServerLevel level)) return;

        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        ResourceLocation blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        PlugSpec spec = BY_ALTAR.get(blockId);
        if (spec == null) return;

        RiftBoundary.Face floor = RiftBoundary.resolveFace(level, false);
        if (floor == null || !floor.enabled() || !spec.boundary().equals(floor.boundary())) return;
        if (!isSealed(level, floor, pos.getX(), pos.getZ())) return;

        BlockPos center = resolveRiftCenter(level, floor, pos.getX(), pos.getZ());
        if (center == null) return;

        // Remember altar position/state so it can be restored if the party wipes
        String riftKey = level.dimension().location() + "|" + RiftSealSavedData.keyOf(floor.boundary(), center.getX(), center.getZ());
        REMEMBERED_ALTARS.put(riftKey, new AltarRemember(pos.immutable(), state));

        // Cursed Tombstone already needs no item; ensure it's powered if ready
        if (spec.offeringItemId() == null) {
            return;
        }

        // Altar of Abyss (Leviathan) / Altar of Fire (Ignis): summon without requiring the offering item
        BlockEntity be = level.getBlockEntity(pos);
        if (be == null) return;
        try {
            Field summoningField = be.getClass().getField("summoningthis");
            if (summoningField.getBoolean(be)) {
                return; // already summoning
            }
            Item offering = BuiltInRegistries.ITEM.get(spec.offeringItemId());
            if (offering == null) return;
            Method placeItem = be.getClass().getMethod("placeItem", LivingEntity.class, int.class, ItemStack.class);
            placeItem.invoke(be, event.getEntity(), 0, new ItemStack(offering));
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        } catch (Throwable t) {
            LOGGER.warn("[RiftBossPlugs] Failed itemless altar summon at {} ({}): {}", pos, blockId, t.toString());
        }
    }

    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!isActive() || event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        Entity target = event.getTarget();
        if (!(target instanceof LivingEntity boss)) return;

        ResourceLocation entityId = BuiltInRegistries.ENTITY_TYPE.getKey(boss.getType());
        PlugSpec spec = BY_BOSS.get(entityId);
        if (spec == null || spec.spawnKind() != SpawnKind.DORMANT_AWAKENED) return;

        RiftBoundary.Face floor = RiftBoundary.resolveFace(level, false);
        if (floor == null || !floor.enabled() || !spec.boundary().equals(floor.boundary())) return;
        if (!isSealed(level, floor, boss.blockPosition().getX(), boss.blockPosition().getZ())) return;

        try {
            if ("cataclysm:the_harbinger".equals(entityId.toString())) {
                Method getIsAct = boss.getClass().getMethod("getIsAct");
                if (Boolean.TRUE.equals(getIsAct.invoke(boss))) return;
                boss.getClass().getMethod("setIsAct", boolean.class).invoke(boss, true);
                setBossHomePos(boss, GlobalPos.of(level.dimension(), boss.blockPosition()));
                boss.heal(boss.getMaxHealth());
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS);
            } else if ("cataclysm:ancient_remnant".equals(entityId.toString())) {
                Method getNecklace = boss.getClass().getMethod("getNecklace");
                if (Boolean.TRUE.equals(getNecklace.invoke(boss))) return;
                setBossHomePos(boss, GlobalPos.of(level.dimension(), boss.blockPosition()));
                boss.getClass().getMethod("setNecklace", boolean.class).invoke(boss, true);
                boss.getClass().getMethod("setAttackState", int.class).invoke(boss, 2);
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS);
            }
        } catch (Throwable t) {
            LOGGER.warn("[RiftBossPlugs] Failed itemless boss awaken for {}: {}", entityId, t.toString());
        }
    }

    private static void setBossHomePos(LivingEntity boss, GlobalPos home) {
        try {
            boss.getClass().getMethod("setHomePos", GlobalPos.class).invoke(boss, home);
        } catch (Throwable ignored) {
        }
    }

    @Nullable
    private static GlobalPos getBossHomePos(LivingEntity boss) {
        try {
            Object val = boss.getClass().getMethod("getHomePos").invoke(boss);
            return val instanceof GlobalPos gp ? gp : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    // =========================================================================
    // Server Tick: Plug Placement, Full Clear, and Party-Wipe Reset
    // =========================================================================

    public static void onServerTick(ServerTickEvent.Post event) {
        if (!isActive()) return;
        tickCounter++;

        // 1. Check active party-wipe trackers every 20 ticks (1s)
        if (tickCounter % 20 == 0 && !WIPE_WATCH.isEmpty()) {
            Iterator<Map.Entry<UUID, WipeTracker>> it = WIPE_WATCH.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<UUID, WipeTracker> entry = it.next();
                UUID bossId = entry.getKey();
                WipeTracker tracker = entry.getValue();
                Entity e = tracker.level.getEntity(bossId);
                if (!(e instanceof LivingEntity boss) || !boss.isAlive()) {
                    it.remove();
                    continue;
                }
                if (hasLivingChallengerNearby(tracker.level, boss.blockPosition())) {
                    tracker.emptyChecks = 0;
                    continue;
                }
                tracker.emptyChecks++;
                if (tracker.emptyChecks >= RESET_EMPTY_CHECKS) {
                    resetBossFight(tracker.level, boss, tracker.spec, tracker.riftCenter);
                    it.remove();
                }
            }
        }

        // 2. Periodically check near players for any sealed rifts whose plug hasn't been planned yet
        if (tickCounter % 40 == 0) {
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

        // 3. Plan at most one structure start per tick (fast: no chunk gen)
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

        // 4. Time-slice chunk placement for planned plug structures (max 5ms/tick)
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

        // 5. Time-slice active cylindrical rift-clear jobs (max 8ms/tick, direct section writes)
        if (!CLEAR_QUEUE.isEmpty()) {
            long clearDeadline = System.nanoTime() + CLEAR_BUDGET_NS;
            while (!CLEAR_QUEUE.isEmpty() && System.nanoTime() < clearDeadline) {
                ClearJob job = CLEAR_QUEUE.peekFirst();
                if (job.step(clearDeadline)) {
                    CLEAR_QUEUE.pollFirst();
                    CLEAR_ACTIVE.remove(job.activeKey);
                    LOGGER.info("[RiftBossPlugs] Completed cylindrical clear of {} at ({}, {}) — {} chunks, {} blocks cleared",
                        job.face.boundary(), job.center.getX(), job.center.getZ(), job.chunksCleared, job.clearedBlocks);
                    broadcastToDimension(job.level, Component.literal(
                        "The " + job.face.neighborName() + " Rift at (" + job.center.getX() + ", " + job.center.getZ() + ") is now open!"
                    ).withStyle(ChatFormatting.AQUA));
                } else {
                    break;
                }
            }
        }
    }

    private static boolean hasLivingChallengerNearby(ServerLevel level, BlockPos pos) {
        long rSq = (long) RESET_PLAYER_RANGE * RESET_PLAYER_RANGE;
        for (ServerPlayer player : level.players()) {
            if (!player.isAlive() || player.isSpectator() || player.isCreative()) continue;
            double dx = player.getX() - pos.getX();
            double dz = player.getZ() - pos.getZ();
            if (dx * dx + dz * dz <= rSq) {
                return true;
            }
        }
        return false;
    }

    private static void resetBossFight(ServerLevel level, LivingEntity boss, PlugSpec spec, BlockPos riftCenter) {
        String riftKey = level.dimension().location() + "|" + RiftSealSavedData.keyOf(spec.boundary(), riftCenter.getX(), riftCenter.getZ());
        switch (spec.spawnKind()) {
            case ALTAR_SUMMONED -> {
                boss.discard();
                AltarRemember remembered = REMEMBERED_ALTARS.get(riftKey);
                if (remembered != null) {
                    BlockState restore = remembered.state();
                    if (restore.hasProperty(BlockStateProperties.POWERED)) {
                        restore = restore.setValue(BlockStateProperties.POWERED, true);
                    }
                    if (restore.hasProperty(BlockStateProperties.LIT)) {
                        restore = restore.setValue(BlockStateProperties.LIT, false);
                    }
                    level.setBlock(remembered.pos(), restore, Block.UPDATE_ALL);
                }
                LOGGER.info("[RiftBossPlugs] Party wiped vs {} at ({}, {}); despawned boss and restored altar",
                    spec.bossName(), riftCenter.getX(), riftCenter.getZ());
            }
            case DORMANT_AWAKENED -> {
                boss.setHealth(boss.getMaxHealth());
                if (boss instanceof Mob mob) {
                    mob.setTarget(null);
                }
                GlobalPos home = getBossHomePos(boss);
                if (home != null && home.dimension().equals(level.dimension())) {
                    boss.teleportTo(home.pos().getX() + 0.5, home.pos().getY(), home.pos().getZ() + 0.5);
                }
                try {
                    if ("cataclysm:the_harbinger".equals(spec.bossEntityId().toString())) {
                        boss.getClass().getMethod("setIsAct", boolean.class).invoke(boss, false);
                    } else if ("cataclysm:ancient_remnant".equals(spec.bossEntityId().toString())) {
                        boss.getClass().getMethod("setNecklace", boolean.class).invoke(boss, false);
                        boss.getClass().getMethod("setAttackState", int.class).invoke(boss, 0);
                    }
                } catch (Throwable ignored) {
                }
                LOGGER.info("[RiftBossPlugs] Party wiped vs {} at ({}, {}); reset boss to dormant",
                    spec.bossName(), riftCenter.getX(), riftCenter.getZ());
            }
            case PRE_SPAWNED -> {
                boss.setHealth(boss.getMaxHealth());
                if (boss instanceof Mob mob) {
                    mob.setTarget(null);
                }
                GlobalPos home = getBossHomePos(boss);
                if (home != null && home.dimension().equals(level.dimension())) {
                    boss.teleportTo(home.pos().getX() + 0.5, home.pos().getY(), home.pos().getZ() + 0.5);
                }
                LOGGER.info("[RiftBossPlugs] Party wiped vs {} at ({}, {}); healed and reset boss",
                    spec.bossName(), riftCenter.getX(), riftCenter.getZ());
            }
        }
        broadcastToDimension(level, Component.literal(
            spec.bossName() + " has reset after all challengers fell. Return and summon it again!"
        ).withStyle(ChatFormatting.YELLOW));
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

        // Case A: A player died near a sealed rift boss -> start party-wipe watcher on any nearby rift boss
        if (entity instanceof ServerPlayer) {
            RiftBoundary.Face floor = RiftBoundary.resolveFace(level, false);
            PlugSpec spec = specForFace(floor);
            if (spec == null) return;
            BlockPos deathPos = entity.blockPosition();
            BlockPos center = resolveRiftCenter(level, floor, deathPos.getX(), deathPos.getZ());
            if (center == null || !isSealed(level, floor, center.getX(), center.getZ())) return;
            AABB search = new AABB(deathPos).inflate(RESET_PLAYER_RANGE);
            for (LivingEntity nearby : level.getEntitiesOfClass(LivingEntity.class, search)) {
                if (!nearby.isAlive()) continue;
                ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(nearby.getType());
                if (spec.bossEntityId().equals(id)) {
                    WIPE_WATCH.putIfAbsent(nearby.getUUID(), new WipeTracker(level, spec, center));
                }
            }
            return;
        }

        // Case B: A mapped Cataclysm boss died -> unseal and carve the circular rift cylinder
        ResourceLocation entityId = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        PlugSpec spec = BY_BOSS.get(entityId);
        if (spec == null) return;

        WIPE_WATCH.remove(entity.getUUID());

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

        // Grant max Slow Falling (60s) to all nearby players so nobody dies falling through the newly opened rift
        long protectSq = (long) RESET_PLAYER_RANGE * RESET_PLAYER_RANGE;
        for (ServerPlayer player : level.players()) {
            if (!player.isAlive()) continue;
            double pdx = player.getX() - deathPos.getX();
            double pdz = player.getZ() - deathPos.getZ();
            if (pdx * pdx + pdz * pdz <= protectSq) {
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 1200, 255, false, true, true));
            }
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
     * Fast, chunk-based cylindrical rift carver using direct LevelChunkSection writes +
     * block entity cleanup + chunk packet resend. Carves ONLY the standard circular rift
     * cylinder (RiftLocator.isRiftColumn) from face.lo() up through both face.hi() and the
     * placed structure's top, restoring the natural cylindrical rift shape.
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
            this.minCx = SectionPos.blockToSectionCoord(center.getX() - r);
            this.maxCx = SectionPos.blockToSectionCoord(center.getX() + r);
            this.minCz = SectionPos.blockToSectionCoord(center.getZ() - r);
            this.maxCz = SectionPos.blockToSectionCoord(center.getZ() + r);
            this.minY = level.getMinBuildHeight();
            this.maxY = level.getMaxBuildHeight();
            this.curCx = minCx;
            this.curCz = minCz;
        }

        boolean step(long deadlineNs) {
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            int yLo = Math.max(face.lo(), minY);
            int yHi = Math.min(face.hi(), maxY);
            if (structBox != null) {
                yHi = Math.min(Math.max(yHi, structBox.maxY() + 2), maxY);
            }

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
                            if (!RiftLocator.isRiftColumn(level, density, face, x, z)) continue;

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
