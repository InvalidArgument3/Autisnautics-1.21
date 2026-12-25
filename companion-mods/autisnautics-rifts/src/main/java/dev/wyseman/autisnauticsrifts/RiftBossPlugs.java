package dev.wyseman.autisnauticsrifts;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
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
import net.minecraft.server.MinecraftServer;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Toggleable, Cataclysm-aware boss plug system for dimensional floor rifts.
 *
 * Efficiency & safety guarantees:
 * - Proximity deduplication (128 blocks) ensures at most ONE boss plug can ever be planned,
 *   placed, or unsealed per rift even if RiftLocator jitters by a few blocks.
 * - Non-blocking chunk placement: PlaceJob ONLY places into chunks that are already generated
 *   and loaded (letting C2ME / vanilla generate chunks asynchronously off the main thread!),
 *   skips chunks that do not intersect any StructurePiece, and caps placement to 1 chunk every
 *   2 ticks so the server main thread stays smooth and never trips ServerWatchdog.
 * - Water-filled rifts (Deep Sea) automatically submerge and waterlog air inside the structure.
 * - Sealed rift altars & dormant bosses summon/awaken with a plain right-click (no item needed).
 * - Party-wipe reset restores altars / dormant bosses if all challengers die.
 * - Boss death grants 60s max Slow Falling to nearby players and carves the exact circular
 *   rift cylinder via direct LevelChunkSection writes.
 */
public final class RiftBossPlugs {
    private static final Logger LOGGER = LoggerFactory.getLogger("AutisnauticsRifts");
    private static final long CLEAR_BUDGET_NS = 8_000_000L;
    private static final int RESET_PLAYER_RANGE = 128;
    private static final int RESET_EMPTY_CHECKS = 5;
    public static final int SEAL_LAYERS = 3;

    public enum SpawnKind {
        ALTAR_SUMMONED,
        DORMANT_AWAKENED,
        PRE_SPAWNED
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
    private static final List<PlaceJob> PLACE_JOBS = new ArrayList<>();
    private static final Deque<ClearJob> CLEAR_QUEUE = new ArrayDeque<>();
    private static final Set<String> CLEAR_ACTIVE = new HashSet<>();
    private static final Map<String, AltarRemember> REMEMBERED_ALTARS = new HashMap<>();
    private static final Map<UUID, WipeTracker> WIPE_WATCH = new HashMap<>();
    private static final Deque<LivingEntity> JOINED_BOSSES = new ArrayDeque<>();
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
    public static PlugSpec specForBoss(ResourceLocation bossId) {
        return BY_BOSS.get(bossId);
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
        return !RiftSealSavedData.get(level).isNearbyUnsealed(face.boundary(), center.getX(), center.getZ());
    }

    private static boolean hasPendingPlanNear(ServerLevel level, String boundary, int x, int z) {
        long rSq = (long) RiftSealSavedData.DEDUP_RADIUS * RiftSealSavedData.DEDUP_RADIUS;
        for (PendingPlace p : PLAN_QUEUE) {
            if (p.level() == level && boundary.equals(p.face().boundary())) {
                long dx = (long) p.center().getX() - x;
                long dz = (long) p.center().getZ() - z;
                if (dx * dx + dz * dz <= rSq) return true;
            }
        }
        for (PlaceJob j : PLACE_JOBS) {
            if (j.level == level && boundary.equals(j.face.boundary())) {
                long dx = (long) j.center.getX() - x;
                long dz = (long) j.center.getZ() - z;
                if (dx * dx + dz * dz <= rSq) return true;
            }
        }
        return false;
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
        RiftSealSavedData seals = RiftSealSavedData.get(level);
        if (seals.isNearbyUnsealed(face.boundary(), center.getX(), center.getZ())
            || seals.findNearbyPlaced(face.boundary(), center.getX(), center.getZ()) != null
            || hasPendingPlanNear(level, face.boundary(), center.getX(), center.getZ())) {
            return;
        }
        PLAN_QUEUE.addLast(new PendingPlace(level, face, spec, center));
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

        RiftSealSavedData.PlugRecord rec = RiftSealSavedData.get(level).findNearbyPlaced(floor.boundary(), center.getX(), center.getZ());
        String riftKey = level.dimension().location() + "|" + (rec != null ? rec.key() : RiftSealSavedData.keyOf(floor.boundary(), center.getX(), center.getZ()));
        REMEMBERED_ALTARS.put(riftKey, new AltarRemember(pos.immutable(), state));

        if (spec.offeringItemId() == null) {
            return;
        }

        BlockEntity be = level.getBlockEntity(pos);
        if (be == null) return;
        try {
            Field summoningField = be.getClass().getField("summoningthis");
            if (summoningField.getBoolean(be)) {
                return;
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
    // Server Tick: Non-Blocking Plug Placement, Cylindrical Clear, Wipe Reset
    // =========================================================================

    public static void onServerTick(ServerTickEvent.Post event) {
        if (!isActive()) return;
        tickCounter++;

        for (int i = JOINED_BOSSES.size(); i > 0; i--) {
            settleJoinedBoss(JOINED_BOSSES.pollFirst());
        }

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

        // 2. Periodically check near players for any sealed rifts whose plug hasn't been planned yet,
        //    and lazily rebuild any resealed boss dungeons once their center chunk is loaded.
        if (tickCounter % 40 == 0) {
            for (ServerLevel level : event.getServer().getAllLevels()) {
                if (level.players().isEmpty()) continue;
                RiftBoundary.Face floor = RiftBoundary.resolveFace(level, false);
                PlugSpec spec = specForFace(floor);
                if (spec == null) continue;
                RiftSealSavedData seals = RiftSealSavedData.get(level);

                for (String key : seals.allClearPending()) {
                    RiftSealSavedData.PlugRecord rec = seals.getPlaced(key);
                    if (rec == null) {
                        seals.clearClearPending(key);
                        continue;
                    }
                    if (!floor.boundary().equals(rec.boundary())) continue;
                    if (!level.hasChunk(rec.centerX() >> 4, rec.centerZ() >> 4)) continue;
                    BlockPos recCenter = new BlockPos(rec.centerX(), floor.anchorY(), rec.centerZ());
                    despawnBossesNear(level, spec, recCenter, rec.box());
                    unsealAndClear(level, floor, spec, recCenter, true);
                    seals.clearClearPending(key);
                }

                for (String key : seals.allRebuildPending()) {
                    RiftSealSavedData.PlugRecord rec = seals.getPlaced(key);
                    if (rec == null) {
                        seals.clearRebuildPending(key);
                        continue;
                    }
                    if (!floor.boundary().equals(rec.boundary())) continue;
                    if (seals.isNearbyUnsealed(floor.boundary(), rec.centerX(), rec.centerZ())) {
                        seals.clearRebuildPending(key);
                        continue;
                    }
                    if (!level.hasChunk(rec.centerX() >> 4, rec.centerZ() >> 4)) continue;
                    rebuildPlugStructure(level, floor, spec, rec);
                }

                for (ServerPlayer player : level.players()) {
                    BlockPos p = player.blockPosition();
                    BlockPos center = resolveRiftCenter(level, floor, p.getX(), p.getZ());
                    if (center == null) continue;
                    long dx = center.getX() - p.getX();
                    long dz = center.getZ() - p.getZ();
                    if (dx * dx + dz * dz <= 192L * 192L) {
                        if (!seals.isNearbyUnsealed(floor.boundary(), center.getX(), center.getZ())
                            && seals.findNearbyPlaced(floor.boundary(), center.getX(), center.getZ()) == null
                            && !hasPendingPlanNear(level, floor.boundary(), center.getX(), center.getZ())) {
                            PLAN_QUEUE.addLast(new PendingPlace(level, floor, spec, center));
                        }
                    }
                }
            }
        }

        // 3. Plan at most one structure start per tick (pure math, zero chunk generation)
        PendingPlace next = PLAN_QUEUE.pollFirst();
        if (next != null) {
            RiftSealSavedData seals = RiftSealSavedData.get(next.level());
            if (!seals.isNearbyUnsealed(next.face().boundary(), next.center().getX(), next.center().getZ())
                && seals.findNearbyPlaced(next.face().boundary(), next.center().getX(), next.center().getZ()) == null) {
                placePlugStructure(next.level(), next.face(), next.spec(), next.center());
            }
        }

        // 4. Non-blocking chunk placement: at most 1 ALREADY-LOADED chunk every 2 ticks
        //    (C2ME/vanilla generates chunks asynchronously off-thread; we never stall the main thread!)
        if ((tickCounter & 1) == 0 && !PLACE_JOBS.isEmpty()) {
            Iterator<PlaceJob> it = PLACE_JOBS.iterator();
            while (it.hasNext()) {
                PlaceJob job = it.next();
                int res = job.stepOneLoadedChunk();
                if (res == 2) {
                    it.remove();
                    LOGGER.info("[RiftBossPlugs] Finished placing {} plug for boundary {} at ({}, {}) ({} piece-chunks)",
                        job.spec.structureId(), job.face.boundary(), job.center.getX(), job.center.getZ(), job.chunksPlaced);
                    break;
                } else if (res == 1) {
                    // Placed 1 chunk this tick — yield to keep TPS smooth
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
        RiftSealSavedData.PlugRecord rec = RiftSealSavedData.get(level).findNearbyPlaced(spec.boundary(), riftCenter.getX(), riftCenter.getZ());
        String riftKey = level.dimension().location() + "|" + (rec != null ? rec.key() : RiftSealSavedData.keyOf(spec.boundary(), riftCenter.getX(), riftCenter.getZ()));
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
        RiftSealSavedData seals = RiftSealSavedData.get(level);
        if (seals.isNearbyUnsealed(face.boundary(), center.getX(), center.getZ())) {
            return null;
        }
        if (seals.findNearbyPlaced(face.boundary(), center.getX(), center.getZ()) != null) {
            return null;
        }
        var structRegistry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        Structure structure = structRegistry.get(spec.structureId());
        if (structure == null) {
            LOGGER.warn("[RiftBossPlugs] Structure {} not found in registry; cannot plug rift {}", spec.structureId(), face.boundary());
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
        String key = RiftSealSavedData.keyOf(face.boundary(), center.getX(), center.getZ());
        seals.recordPlaced(key, face.boundary(), center.getX(), center.getZ(), placedBox);

        String jobKey = level.dimension().location() + "|" + key;
        PlaceJob job = new PlaceJob(jobKey, level, face, spec, center, start, chunkGen, placedBox);
        PLACE_JOBS.add(job);
        LOGGER.info("[RiftBossPlugs] Scheduled non-blocking {} plug for boundary {} at ({}, {}) ({} piece-chunks, box={})",
            spec.structureId(), face.boundary(), center.getX(), center.getZ(), job.remainingChunks.size(), placedBox);
        return placedBox;
    }

    /**
     * Reseals all boss-plugged rifts across every dimension and queues every discovered
     * boss dungeon for lazy regeneration once its chunks are loaded.
     */
    public static int resealAllDimensions(MinecraftServer server) {
        if (!isActive()) return 0;
        CLEAR_QUEUE.clear();
        CLEAR_ACTIVE.clear();
        REMEMBERED_ALTARS.clear();
        WIPE_WATCH.clear();

        int totalResealed = 0;
        for (ServerLevel level : server.getAllLevels()) {
            RiftBoundary.Face floor = RiftBoundary.resolveFace(level, false);
            PlugSpec spec = specForFace(floor);
            if (spec == null) continue;
            RiftSealSavedData seals = RiftSealSavedData.get(level);
            totalResealed += seals.resealAll(floor.boundary());

            // Immediately schedule rebuild for any discovered rooms whose center chunk is already loaded
            for (String key : seals.allRebuildPending()) {
                RiftSealSavedData.PlugRecord rec = seals.getPlaced(key);
                if (rec == null || !floor.boundary().equals(rec.boundary())) continue;
                if (level.hasChunk(rec.centerX() >> 4, rec.centerZ() >> 4)) {
                    rebuildPlugStructure(level, floor, spec, rec);
                }
            }
        }
        LOGGER.info("[RiftBossPlugs] Resealed {} rift(s) across all dimensions for dungeon regeneration", totalResealed);
        return totalResealed;
    }

    /**
     * Reseals the nearest floor rift in the given dimension and immediately schedules
     * regeneration of its Cataclysm boss dungeon + 3-layer bedrock seal.
     */
    @Nullable
    public static BlockPos resealNearest(ServerLevel level, BlockPos origin) {
        if (!isActive()) return null;
        RiftBoundary.Face floor = RiftBoundary.resolveFace(level, false);
        PlugSpec spec = specForFace(floor);
        if (spec == null) return null;
        BlockPos center = resolveRiftCenter(level, floor, origin.getX(), origin.getZ());
        if (center == null) return null;

        RiftSealSavedData seals = RiftSealSavedData.get(level);
        seals.resealNearby(floor.boundary(), center.getX(), center.getZ());

        RiftSealSavedData.PlugRecord rec = seals.findNearbyPlaced(floor.boundary(), center.getX(), center.getZ());
        if (rec != null) {
            rebuildPlugStructure(level, floor, spec, rec);
            return new BlockPos(rec.centerX(), floor.anchorY(), rec.centerZ());
        } else {
            placePlugStructure(level, floor, spec, center);
            return center;
        }
    }

    /**
     * Safely nudges any players inside the old boss room above it, discards stale bosses
     * of this room's type, clears the old placed record, and schedules a fresh PlaceJob
     * to rebuild the full Cataclysm boss dungeon + 3-layer bedrock rift seal.
     */
    @Nullable
    public static BoundingBox rebuildPlugStructure(
        ServerLevel level,
        RiftBoundary.Face face,
        PlugSpec spec,
        RiftSealSavedData.PlugRecord rec
    ) {
        if (hasPendingPlanNear(level, face.boundary(), rec.centerX(), rec.centerZ())) {
            RiftSealSavedData.get(level).clearRebuildPending(rec.key());
            return rec.box();
        }

        // Cancel any active clear job for this rift
        String clearKey = level.dimension().location() + "|" + rec.key();
        CLEAR_ACTIVE.remove(clearKey);
        REMEMBERED_ALTARS.remove(clearKey);

        BoundingBox oldBox = rec.box();
        // Nudge any players inside the regenerating dungeon safely above its roof
        AABB playerBox = new AABB(
            oldBox.minX() - 2, oldBox.minY() - 2, oldBox.minZ() - 2,
            oldBox.maxX() + 3, oldBox.maxY() + 3, oldBox.maxZ() + 3
        );
        int safeY = Math.min(oldBox.maxY() + 3, level.getMaxBuildHeight() - 4);
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, playerBox)) {
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 300, 0, false, true));
            player.teleportTo(level, player.getX(), safeY, player.getZ(), player.getYRot(), player.getXRot());
            player.sendSystemMessage(Component.literal("The boss dungeon below you is regenerating!").withStyle(ChatFormatting.GOLD));
        }

        // Discard stale bosses of this room's type so the rebuilt dungeon doesn't double-stack them
        AABB bossBox = playerBox.inflate(32.0);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, bossBox)) {
            if (spec.bossEntityId().equals(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()))) {
                WIPE_WATCH.remove(e.getUUID());
                e.discard();
            }
        }

        RiftSealSavedData seals = RiftSealSavedData.get(level);
        seals.removePlaced(rec.key());

        BlockPos center = new BlockPos(rec.centerX(), face.anchorY(), rec.centerZ());
        return placePlugStructure(level, face, spec, center);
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

    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (!isActive() || event.getLevel().isClientSide()) return;
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (!(event.getEntity() instanceof LivingEntity boss)) return;

        ResourceLocation entityId = BuiltInRegistries.ENTITY_TYPE.getKey(boss.getType());
        PlugSpec spec = BY_BOSS.get(entityId);
        if (spec == null) return;

        RiftBoundary.Face floor = RiftBoundary.resolveFace(level, false);
        if (floor == null || !floor.enabled() || !spec.boundary().equals(floor.boundary())) return;

        // Checked on the server tick, once the boss is really in the level. Do not use
        // server.execute() here: on the server thread it runs immediately, and a boss discarded
        // while it is still being added stays visible to players but ignores all damage.
        // Never cancel EntityJoinLevelEvent either: Cataclysm's Cursed Tombstone treats a failed
        // addFreshEntity as "try again next tick", spawning a cataclysm:screen_shake entity every
        // tick and leaving the tombstone looping forever (#351).
        JOINED_BOSSES.addLast(boss);
    }

    /**
     * Undoes boss upgrades saved by older versions, then caps simultaneous instances of the same
     * rift boss within 160 blocks to the current room limit. Safe to repeat.
     */
    private static void settleJoinedBoss(LivingEntity boss) {
        if (!boss.isAlive() || !(boss.level() instanceof ServerLevel level)) return;
        ResourceLocation entityId = BuiltInRegistries.ENTITY_TYPE.getKey(boss.getType());
        PlugSpec spec = BY_BOSS.get(entityId);
        RiftBoundary.Face floor = RiftBoundary.resolveFace(level, false);
        if (spec == null || floor == null) return;

        List<LivingEntity> members = new ArrayList<>();
        members.add(boss);
        AABB box = new AABB(boss.blockPosition()).inflate(160.0);
        for (LivingEntity other : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (other != boss && other.isAlive()
                && entityId.equals(BuiltInRegistries.ENTITY_TYPE.getKey(other.getType()))) {
                members.add(other);
            }
        }

        boolean upgraded = InfernalMobsHelper.hasBossPrestige(boss);
        boolean anyPartner = members.stream().anyMatch(RiftBossPlugs::isPrestigePartner);
        boolean sealed = (upgraded || anyPartner)
            && isSealed(level, floor, boss.blockPosition().getX(), boss.blockPosition().getZ());
        if (upgraded && sealed) {
            InfernalMobsHelper.removeBossPrestige(boss);
        }

        List<LivingEntity> leaving = BossRoomOccupancy.surplus(
            members, boss, RiftBossPlugs::isPrestigePartner, e -> e.tickCount, sealed,
            RiftPrestigeSavedData.getMaxBossesPerRoom(level.getServer()),
            // Keep the freshly summoned boss that the altar expects.
            spec.spawnKind() == SpawnKind.ALTAR_SUMMONED);
        for (LivingEntity extra : leaving) {
            WIPE_WATCH.remove(extra.getUUID());
            extra.discard();
            LOGGER.info("[RiftBossPlugs] Removed extra {} at {} in {}",
                spec.bossName(), extra.blockPosition().toShortString(), level.dimension().location());
        }
    }

    private static boolean isPrestigePartner(LivingEntity boss) {
        return boss.getPersistentData().getBoolean(RiftBossPrestigeManager.TAG_PRESTIGE_PARTNER);
    }

    public static void onLivingDeath(LivingDeathEvent event) {
        if (!isActive()) return;
        LivingEntity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel level)) return;

        // Case A: A player died near a sealed rift boss -> watch for party wipe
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

        // Case B: A mapped Cataclysm boss died -> protect players & carve circular rift cylinder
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

        long protectSq = (long) RESET_PLAYER_RANGE * RESET_PLAYER_RANGE;
        for (ServerPlayer player : level.players()) {
            if (!player.isAlive()) continue;
            double pdx = player.getX() - deathPos.getX();
            double pdz = player.getZ() - deathPos.getZ();
            if (pdx * pdx + pdz * pdz <= protectSq) {
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 1200, 255, false, true, true));
            }
        }

        // For multi-boss prestige rooms (2-5 bosses), wait until the last boss in the room falls.
        int remaining = 0;
        AABB roomBox = new AABB(deathPos).inflate(160.0);
        for (LivingEntity other : level.getEntitiesOfClass(LivingEntity.class, roomBox)) {
            if (other != entity && other.isAlive()
                && spec.bossEntityId().equals(BuiltInRegistries.ENTITY_TYPE.getKey(other.getType()))) {
                remaining++;
            }
        }
        if (remaining > 0) {
            broadcastToDimension(level, Component.literal(
                spec.bossName() + " has fallen! " + remaining + " more still guard this rift!"
            ).withStyle(ChatFormatting.GOLD));
            return;
        }

        unsealAndClear(level, floor, spec, center);
    }

    public record UnsealResult(int riftsUnsealed, int bossesDespawned, int deferredUnloaded) {}

    public record ManualUnsealNearestResult(BlockPos center, int bossesDespawned) {}

    /**
     * Despawns any living Cataclysm rift bosses belonging to {@code spec} in or around the rift room.
     */
    public static int despawnBossesNear(
        ServerLevel level,
        @Nullable PlugSpec spec,
        BlockPos center,
        @Nullable BoundingBox structBox
    ) {
        if (spec == null) return 0;
        AABB search = new AABB(
            center.getX() - 160.0, level.getMinBuildHeight(), center.getZ() - 160.0,
            center.getX() + 160.0, level.getMaxBuildHeight(), center.getZ() + 160.0
        );
        if (structBox != null) {
            AABB boxAabb = new AABB(
                structBox.minX() - 48.0, level.getMinBuildHeight(), structBox.minZ() - 48.0,
                structBox.maxX() + 48.0, level.getMaxBuildHeight(), structBox.maxZ() + 48.0
            );
            search = search.minmax(boxAabb);
        }
        int despawned = 0;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, search)) {
            if (spec.bossEntityId().equals(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()))) {
                WIPE_WATCH.remove(e.getUUID());
                e.discard();
                despawned++;
            }
        }
        return despawned;
    }

    /**
     * Manually unseals the nearest floor rift in {@code level}, despawns its boss(es),
     * cancels any pending rebuild, and immediately carves the rift open.
     */
    @Nullable
    public static ManualUnsealNearestResult manualUnsealNearest(ServerLevel level, BlockPos origin) {
        RiftBoundary.Face floor = RiftBoundary.resolveFace(level, false);
        if (floor == null || !floor.enabled()) return null;
        BlockPos center = resolveRiftCenter(level, floor, origin.getX(), origin.getZ());
        if (center == null) return null;
        PlugSpec spec = specForFace(floor);
        RiftSealSavedData seals = RiftSealSavedData.get(level);
        RiftSealSavedData.PlugRecord placed = seals.findNearbyPlaced(floor.boundary(), center.getX(), center.getZ());
        BlockPos canonicalCenter = placed != null ? new BlockPos(placed.centerX(), floor.anchorY(), placed.centerZ()) : center;
        int despawned = despawnBossesNear(level, spec, canonicalCenter, placed != null ? placed.box() : null);
        unsealAndClear(level, floor, spec, canonicalCenter, true);
        return new ManualUnsealNearestResult(canonicalCenter, despawned);
    }

    /**
     * Manually unseals every discovered floor rift in {@code level}. Loaded rifts have their
     * bosses despawned and seals carved immediately; unloaded rifts are marked unsealed and
     * queued to despawn bosses & clear automatically as soon as their chunks load.
     */
    public static UnsealResult manualUnsealDimension(ServerLevel level) {
        RiftBoundary.Face floor = RiftBoundary.resolveFace(level, false);
        if (floor == null || !floor.enabled()) {
            return new UnsealResult(0, 0, 0);
        }
        PlugSpec spec = specForFace(floor);
        RiftSealSavedData seals = RiftSealSavedData.get(level);
        int unsealedCount = 0;
        int despawnedCount = 0;
        int deferredCount = 0;

        for (RiftSealSavedData.PlugRecord rec : new ArrayList<>(seals.allPlaced())) {
            if (!floor.boundary().equals(rec.boundary())) continue;
            BlockPos recCenter = new BlockPos(rec.centerX(), floor.anchorY(), rec.centerZ());
            unsealedCount++;
            if (level.hasChunk(rec.centerX() >> 4, rec.centerZ() >> 4)) {
                despawnedCount += despawnBossesNear(level, spec, recCenter, rec.box());
                unsealAndClear(level, floor, spec, recCenter, true);
            } else {
                seals.markUnsealed(rec.key());
                seals.markClearPending(rec.key());
                deferredCount++;
            }
        }
        return new UnsealResult(unsealedCount, despawnedCount, deferredCount);
    }

    /**
     * Manually unseals every discovered floor rift across all dimensions and despawns their bosses.
     */
    public static UnsealResult manualUnsealAllDimensions(MinecraftServer server) {
        int totalUnsealed = 0;
        int totalDespawned = 0;
        int totalDeferred = 0;
        for (ServerLevel level : server.getAllLevels()) {
            UnsealResult r = manualUnsealDimension(level);
            totalUnsealed += r.riftsUnsealed();
            totalDespawned += r.bossesDespawned();
            totalDeferred += r.deferredUnloaded();
        }
        LOGGER.info("[RiftBossPlugs] Manual OP unseal-all: {} rift(s), {} boss(es) despawned, {} deferred until loaded",
            totalUnsealed, totalDespawned, totalDeferred);
        return new UnsealResult(totalUnsealed, totalDespawned, totalDeferred);
    }

    public static boolean unsealAndClear(ServerLevel level, RiftBoundary.Face face, @Nullable PlugSpec spec, BlockPos center) {
        return unsealAndClear(level, face, spec, center, false);
    }

    public static boolean unsealAndClear(ServerLevel level, RiftBoundary.Face face, @Nullable PlugSpec spec, BlockPos center, boolean immediate) {
        RiftSealSavedData seals = RiftSealSavedData.get(level);
        RiftSealSavedData.PlugRecord placed = seals.findNearbyPlaced(face.boundary(), center.getX(), center.getZ());
        int canonicalX = placed != null ? placed.centerX() : center.getX();
        int canonicalZ = placed != null ? placed.centerZ() : center.getZ();
        BlockPos canonicalCenter = new BlockPos(canonicalX, center.getY(), canonicalZ);

        String key = RiftSealSavedData.keyOf(face.boundary(), canonicalX, canonicalZ);
        boolean newlyUnsealed = !seals.isNearbyUnsealed(face.boundary(), canonicalX, canonicalZ);
        seals.markUnsealed(key);
        seals.clearClearPending(key);

        String activeKey = level.dimension().location() + "|" + key;

        // Cancel any queued plan or in-flight PlaceJob near this rift
        long rSq = (long) RiftSealSavedData.DEDUP_RADIUS * RiftSealSavedData.DEDUP_RADIUS;
        Iterator<PendingPlace> pit = PLAN_QUEUE.iterator();
        while (pit.hasNext()) {
            PendingPlace p = pit.next();
            if (p.level() == level && face.boundary().equals(p.face().boundary())) {
                long dx = (long) p.center().getX() - canonicalX;
                long dz = (long) p.center().getZ() - canonicalZ;
                if (dx * dx + dz * dz <= rSq) {
                    pit.remove();
                }
            }
        }
        Iterator<PlaceJob> it = PLACE_JOBS.iterator();
        while (it.hasNext()) {
            PlaceJob j = it.next();
            if (j.level == level && face.boundary().equals(j.face.boundary())) {
                long dx = (long) j.center.getX() - canonicalX;
                long dz = (long) j.center.getZ() - canonicalZ;
                if (dx * dx + dz * dz <= rSq) {
                    it.remove();
                }
            }
        }

        if (CLEAR_ACTIVE.add(activeKey)) {
            CLEAR_QUEUE.addLast(new ClearJob(activeKey, level, face, canonicalCenter, placed != null ? placed.box() : null, immediate ? 0 : 80));
        }

        if (newlyUnsealed) {
            String bossLabel = spec != null ? spec.bossName() : "The guardian";
            broadcastToDimension(level, Component.literal(
                bossLabel + " has fallen! The " + face.neighborName() + " Rift seal at (" + canonicalX + ", " + canonicalZ + ") is shattering!"
            ).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            level.playSound(null, canonicalX, Math.max(face.lo() + 8, level.getMinBuildHeight() + 8), canonicalZ,
                SoundEvents.END_PORTAL_SPAWN, SoundSource.AMBIENT, 2.5F, 0.75F);
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER,
                canonicalX + 0.5, face.lo() + 8.0, canonicalZ + 0.5,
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
     * Non-blocking chunk placement job:
     * - Pre-filters to ONLY chunks that intersect at least one StructurePiece.
     * - Never synchronously generates unloaded chunks on the main thread (uses getChunk(..., false)).
     * - Places at most 1 already-loaded chunk per step so TPS stays smooth and Watchdog never fires.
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
        final List<ChunkPos> remainingChunks;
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

            int minCx = SectionPos.blockToSectionCoord(box.minX());
            int maxCx = SectionPos.blockToSectionCoord(box.maxX());
            int minCz = SectionPos.blockToSectionCoord(box.minZ());
            int maxCz = SectionPos.blockToSectionCoord(box.maxZ());
            this.remainingChunks = new ArrayList<>();
            for (int cx = minCx; cx <= maxCx; cx++) {
                int cMinX = cx << 4;
                int cMaxX = cMinX + 15;
                for (int cz = minCz; cz <= maxCz; cz++) {
                    int cMinZ = cz << 4;
                    int cMaxZ = cMinZ + 15;
                    if (intersectsAnyPiece(start, cMinX, cMinZ, cMaxX, cMaxZ)) {
                        this.remainingChunks.add(new ChunkPos(cx, cz));
                    }
                }
            }
        }

        private static boolean intersectsAnyPiece(StructureStart start, int minX, int minZ, int maxX, int maxZ) {
            for (StructurePiece p : start.getPieces()) {
                if (p.getBoundingBox().intersects(minX, minZ, maxX, maxZ)) {
                    return true;
                }
            }
            return false;
        }

        /**
         * @return 0 if no loaded chunks ready right now, 1 if placed 1 chunk, 2 if completely finished.
         */
        int stepOneLoadedChunk() {
            if (remainingChunks.isEmpty()) {
                return 2;
            }
            var chunkSource = level.getChunkSource();
            for (int i = 0; i < remainingChunks.size(); i++) {
                ChunkPos cp = remainingChunks.get(i);
                var raw = chunkSource.getChunk(cp.x, cp.z, ChunkStatus.FULL, false);
                if (!(raw instanceof LevelChunk chunk)) {
                    continue;
                }
                // Swap-remove O(1)
                int last = remainingChunks.size() - 1;
                remainingChunks.set(i, remainingChunks.get(last));
                remainingChunks.remove(last);

                BoundingBox chunkBox = new BoundingBox(
                    cp.getMinBlockX(), level.getMinBuildHeight(), cp.getMinBlockZ(),
                    cp.getMaxBlockX(), level.getMaxBuildHeight() - 1, cp.getMaxBlockZ()
                );
                start.placeInChunk(level, level.structureManager(), chunkGen, level.getRandom(), chunkBox, cp);
                postProcessPlugChunk(level, chunk, face, density, box, cp.x, cp.z);
                chunksPlaced++;
                return remainingChunks.isEmpty() ? 2 : 1;
            }
            return 0;
        }
    }

    /**
     * Fast, chunk-based cylindrical rift carver using direct LevelChunkSection writes +
     * block entity cleanup + chunk packet resend.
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
        int delayTicks;
        int chunksCleared = 0;
        long clearedBlocks = 0;

        ClearJob(String activeKey, ServerLevel level, RiftBoundary.Face face, BlockPos center, @Nullable BoundingBox structBox, int delayTicks) {
            this.activeKey = activeKey;
            this.level = level;
            this.face = face;
            this.center = center;
            this.structBox = structBox;
            this.delayTicks = Math.max(0, delayTicks);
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
            // Wait 80 ticks (4s) before clearing the arena floor so Cataclysm bosses finish
            // their 60-tick death animations and drop loot on solid ground instead of falling
            // through the newly opened dimensional portal mid-death.
            if (delayTicks > 0) {
                delayTicks--;
                return false;
            }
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
