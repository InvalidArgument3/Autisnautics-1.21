package dev.wyseman.autisnauticsrifts;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Manages the Ender Dragon NG+ prestige cycle for still-sealed Rift Bosses and the Ender Dragon:
 * <ul>
 *   <li>When the last living Ender Dragon in The End is slain, increments the prestige tier,
 *       schedules a 6-hour (configurable) respawn timer, and broadcasts a serverwide announcement.</li>
 *   <li>When the 6-hour timer expires, broadcasts a serverwide announcement, respawns the Ender
 *       Dragon(s) in The End as Infernal Mobs scaled to the new prestige tier, and empowers all
 *       remaining still-sealed Rift Bosses. Already-opened rifts remain open and their bosses do
 *       not respawn.</li>
 *   <li>Boss count per room scales by +1 every 5 Ender Dragon kills (1 for kills 0–4, 2 for 5–9,
 *       3 for 10–14, 4 for 15–19, capped at 5 for 20+), affecting both still-sealed Rift Bosses
 *       and the Ender Dragon.</li>
 * </ul>
 */
public final class RiftBossPrestigeManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("AutisnauticsRifts");
    public static final String TAG_PRESTIGE_PARTNER = "autisnautics_prestige_partner";
    private static int tickCounter = 0;

    private RiftBossPrestigeManager() {}

    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (!(entity instanceof EnderDragon dyingDragon)) return;
        if (!(entity.level() instanceof ServerLevel level)) return;
        if (!Level.END.equals(level.dimension())) return;

        // If multiple Ender Dragons are active (prestige 5+), wait until the LAST one falls.
        List<EnderDragon> remaining = level.getEntitiesOfClass(
            EnderDragon.class,
            new AABB(-512, level.getMinBuildHeight(), -512, 512, level.getMaxBuildHeight(), 512),
            d -> d != dyingDragon && d.isAlive()
        );
        if (!remaining.isEmpty()) {
            broadcastServerwide(level.getServer(), Component.literal(
                "An Ender Dragon has fallen! " + remaining.size() + " Ender Dragon"
                    + (remaining.size() == 1 ? "" : "s") + " still remain in The End!"
            ).withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
            return;
        }

        MinecraftServer server = level.getServer();
        RiftPrestigeSavedData data = RiftPrestigeSavedData.get(server);
        if (data == null) return;

        long delayMinutes = RiftConfig.BOSS_RESPAWN_DELAY_MINUTES.get();
        int newKillCount = data.incrementDragonKillsAndScheduleRespawn(delayMinutes * 60_000L);
        int nextBossCount = RiftPrestigeSavedData.bossCountForLevel(newKillCount);

        String delayLabel = formatDelayMinutes(delayMinutes);
        broadcastServerwide(server, Component.literal(
            "The Ender Dragon has been defeated! (Dragon Defeats: #" + newKillCount + ") "
                + "In " + delayLabel + ", the Ender Dragon will respawn and all remaining sealed Rift Bosses will be empowered to Infernal Tier "
                + newKillCount + " (" + nextBossCount + " " + (nextBossCount == 1 ? "boss" : "bosses") + " per sealed rift)! Already-opened rifts will remain open."
        ).withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));

        LOGGER.info("[RiftPrestige] Ender Dragon kill #{}; scheduled Infernal Tier {} ({} bosses/room) respawn in {} min",
            newKillCount, newKillCount, nextBossCount, delayMinutes);
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        tickCounter++;
        if ((tickCounter % 40) != 0) return;

        MinecraftServer server = event.getServer();
        RiftPrestigeSavedData data = RiftPrestigeSavedData.get(server);
        if (data == null) return;

        // 1. Check if the 6-hour countdown has elapsed
        if (data.isRespawnPending() && System.currentTimeMillis() >= data.getRespawnAtEpochMs()) {
            triggerPrestigeRespawnNow(server, data);
        }

        int activeLevel = data.getActivePrestigeLevel();
        if (activeLevel <= 0) return;

        // 2. Lazily respawn Ender Dragon(s) once The End has players or origin chunk loaded
        if (data.isEndRespawnPending()) {
            ServerLevel end = server.getLevel(Level.END);
            if (end != null && (!end.players().isEmpty() || end.hasChunk(0, 0))) {
                respawnEndDragons(end, activeLevel);
                data.clearEndRespawnPending();
            }
        }

        // 3. Lazily empower still-sealed Rift Bosses in any discovered sealed room whose chunks are loaded.
        //    Already-opened rifts remain open and never respawn bosses.
        if (RiftBossPlugs.isActive()) {
            for (ServerLevel level : server.getAllLevels()) {
                if (level.players().isEmpty()) continue;
                RiftBoundary.Face floor = RiftBoundary.resolveFace(level, false);
                RiftBossPlugs.PlugSpec spec = RiftBossPlugs.specForFace(floor);
                if (spec == null) continue;

                RiftSealSavedData seals = RiftSealSavedData.get(level);
                for (RiftSealSavedData.PlugRecord rec : new java.util.ArrayList<>(seals.allPlaced())) {
                    if (!floor.boundary().equals(rec.boundary())) continue;
                    String roomKey = level.dimension().location() + "|" + rec.key();
                    if (data.getRoomRespawnLevel(roomKey) >= activeLevel) continue;
                    if (seals.isNearbyUnsealed(floor.boundary(), rec.centerX(), rec.centerZ())) {
                        data.markRoomRespawned(roomKey, activeLevel);
                        continue;
                    }
                    if (!level.hasChunk(rec.centerX() >> 4, rec.centerZ() >> 4)) continue;

                    if (seals.isRebuildPending(rec.key())) {
                        // Manual OP reseal queued a dungeon rebuild; onEntityJoinLevel will
                        // upgrade the freshly spawned / altar-summoned boss to the new Infernal Tier.
                        RiftBossPlugs.rebuildPlugStructure(level, floor, spec, rec);
                    } else {
                        empowerSealedRiftRoomBosses(level, spec, rec, activeLevel);
                    }
                    data.markRoomRespawned(roomKey, activeLevel);
                }
            }
        }
    }

    public static void triggerPrestigeRespawnNow(MinecraftServer server, RiftPrestigeSavedData data) {
        data.activateScheduledRespawn();
        int level = data.getActivePrestigeLevel();
        int bossCount = RiftPrestigeSavedData.bossCountForLevel(level);

        broadcastServerwide(server, Component.literal(
            "The 6-hour respite has ended! The Ender Dragon has respawned and all remaining sealed Rift Bosses have been empowered to Infernal Tier "
                + level + " (" + bossCount + " " + (bossCount == 1 ? "boss" : "bosses") + " per sealed rift)! Already-opened rifts remain open."
        ).withStyle(ChatFormatting.RED, ChatFormatting.BOLD));

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.level().playSound(null, player.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 0.7F, 0.85F);
        }

        LOGGER.info("[RiftPrestige] Activated Infernal Tier {} ({} bosses/sealed room); preserving already-opened rifts & respawning The End",
            level, bossCount);
    }

    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (!(event.getEntity() instanceof LivingEntity living)) return;

        RiftPrestigeSavedData data = RiftPrestigeSavedData.get(level.getServer());
        if (data == null) return;
        int activeLevel = data.getActivePrestigeLevel();
        if (activeLevel <= 0) return;

        int targetCount = RiftPrestigeSavedData.bossCountForLevel(activeLevel);

        // Case 1: Ender Dragon in The End (handles both prestige respawns and manual End Crystal summons)
        if (living instanceof EnderDragon dragon && Level.END.equals(level.dimension())) {
            InfernalMobsHelper.applyBossPrestige(dragon, activeLevel);
            if (targetCount > 1 && !dragon.getPersistentData().getBoolean(TAG_PRESTIGE_PARTNER)) {
                int existing = countAliveDragons(level);
                int toSpawn = Math.max(0, targetCount - existing);
                for (int i = 0; i < toSpawn; i++) {
                    spawnPartnerDragon(level, dragon.blockPosition(), i + 1, activeLevel);
                }
            }
            return;
        }

        // Case 2: Cataclysm Rift Boss in its rift dimension
        if (!RiftBossPlugs.isActive()) return;
        ResourceLocation entityId = BuiltInRegistries.ENTITY_TYPE.getKey(living.getType());
        RiftBossPlugs.PlugSpec spec = RiftBossPlugs.specForBoss(entityId);
        if (spec == null) return;

        RiftBoundary.Face floor = RiftBoundary.resolveFace(level, false);
        if (floor == null || !floor.enabled() || !spec.boundary().equals(floor.boundary())) return;
        if (!RiftBossPlugs.isSealed(level, floor, living.blockPosition().getX(), living.blockPosition().getZ())) return;

        InfernalMobsHelper.applyBossPrestige(living, activeLevel);

        if (targetCount > 1 && !living.getPersistentData().getBoolean(TAG_PRESTIGE_PARTNER)) {
            int existing = countAliveBossesNear(level, entityId, living.blockPosition(), 160.0);
            int toSpawn = Math.max(0, targetCount - existing);
            for (int i = 0; i < toSpawn; i++) {
                spawnPartnerBoss(level, entityId, living.blockPosition(), i + 1, activeLevel);
            }
        }
    }

    private static void empowerSealedRiftRoomBosses(
        ServerLevel level,
        RiftBossPlugs.PlugSpec spec,
        RiftSealSavedData.PlugRecord rec,
        int prestigeLevel
    ) {
        int targetCount = RiftPrestigeSavedData.bossCountForLevel(prestigeLevel);
        BlockPos anchor = findSafeRoomAnchor(level, rec);
        int existing = countAliveBossesNear(level, spec.bossEntityId(), anchor, 160.0);

        // Upgrade any already-living bosses in the sealed room to the new prestige tier
        AABB box = new AABB(anchor).inflate(160.0);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (e.isAlive() && spec.bossEntityId().equals(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()))) {
                InfernalMobsHelper.applyBossPrestige(e, prestigeLevel);
            }
        }

        // For altar-summoned rooms where no boss has been summoned yet, wait for the altar summon
        // (onEntityJoinLevel will empower the summoned boss and spawn any extra partners).
        if (spec.spawnKind() == RiftBossPlugs.SpawnKind.ALTAR_SUMMONED && existing == 0) {
            return;
        }

        int toSpawn = Math.max(0, targetCount - existing);
        for (int i = 0; i < toSpawn; i++) {
            spawnPartnerBoss(level, spec.bossEntityId(), anchor, i, prestigeLevel);
        }
        LOGGER.info("[RiftPrestige] Empowered sealed room ({} existing, +{} spawned) {} at ({}, {}, {}) in {} (Infernal Tier {})",
            existing, toSpawn, spec.bossName(), anchor.getX(), anchor.getY(), anchor.getZ(),
            level.dimension().location(), prestigeLevel);
    }

    private static void respawnEndDragons(ServerLevel end, int prestigeLevel) {
        int targetCount = RiftPrestigeSavedData.bossCountForLevel(prestigeLevel);
        List<EnderDragon> alive = end.getEntitiesOfClass(
            EnderDragon.class,
            new AABB(-512, end.getMinBuildHeight(), -512, 512, end.getMaxBuildHeight(), 512),
            LivingEntity::isAlive
        );
        for (EnderDragon d : alive) {
            InfernalMobsHelper.applyBossPrestige(d, prestigeLevel);
        }
        int toSpawn = Math.max(0, targetCount - alive.size());
        BlockPos origin = new BlockPos(0, 128, 0);
        for (int i = 0; i < toSpawn; i++) {
            spawnPartnerDragon(end, origin, i, prestigeLevel);
        }
        LOGGER.info("[RiftPrestige] Respawned {}x Ender Dragon in The End (Infernal Tier {})", toSpawn, prestigeLevel);
    }

    private static void spawnPartnerDragon(ServerLevel end, BlockPos base, int index, int prestigeLevel) {
        EnderDragon dragon = EntityType.ENDER_DRAGON.create(end);
        if (dragon == null) return;
        double angle = index * (Math.PI * 2.0 / 5.0);
        double ox = index == 0 ? 0.0 : Math.cos(angle) * 18.0;
        double oz = index == 0 ? 0.0 : Math.sin(angle) * 18.0;
        dragon.moveTo(base.getX() + ox, Math.max(100, base.getY()), base.getZ() + oz, (float) (index * 72.0), 0.0F);
        dragon.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
        dragon.getPersistentData().putBoolean(TAG_PRESTIGE_PARTNER, true);
        InfernalMobsHelper.applyBossPrestige(dragon, prestigeLevel);
        end.addFreshEntity(dragon);
    }

    private static void spawnPartnerBoss(
        ServerLevel level,
        ResourceLocation bossId,
        BlockPos base,
        int index,
        int prestigeLevel
    ) {
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(bossId);
        if (type == null) return;
        Entity created = type.create(level);
        if (!(created instanceof LivingEntity boss)) return;

        double angle = index * (Math.PI * 2.0 / 5.0);
        double ox = index == 0 ? 0.0 : Math.cos(angle) * 5.0;
        double oz = index == 0 ? 0.0 : Math.sin(angle) * 5.0;
        boss.moveTo(base.getX() + 0.5 + ox, base.getY(), base.getZ() + 0.5 + oz, level.random.nextFloat() * 360.0F, 0.0F);
        if (boss instanceof Mob mob) {
            mob.setPersistenceRequired();
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(base), MobSpawnType.EVENT, null);
        }
        boss.getPersistentData().putBoolean(TAG_PRESTIGE_PARTNER, true);
        InfernalMobsHelper.applyBossPrestige(boss, prestigeLevel);
        level.addFreshEntity(boss);
    }

    private static BlockPos findSafeRoomAnchor(ServerLevel level, RiftSealSavedData.PlugRecord rec) {
        BoundingBox b = rec.box();
        int x = rec.centerX();
        int z = rec.centerZ();
        int minY = Math.max(level.getMinBuildHeight() + 4, b.minY() + 2);
        int maxY = Math.min(level.getMaxBuildHeight() - 4, b.maxY() - 2);
        int midY = (minY + maxY) / 2;
        for (int dy = 0; dy <= (maxY - minY) / 2; dy++) {
            for (int sign : new int[]{1, -1}) {
                int y = midY + dy * sign;
                if (y < minY || y > maxY) continue;
                BlockPos p = new BlockPos(x, y, z);
                if (!level.getBlockState(p).isSolid() && !level.getBlockState(p.above()).isSolid()) {
                    return p;
                }
            }
        }
        return new BlockPos(x, Math.max(minY, midY), z);
    }

    private static int countAliveDragons(ServerLevel end) {
        return end.getEntitiesOfClass(
            EnderDragon.class,
            new AABB(-512, end.getMinBuildHeight(), -512, 512, end.getMaxBuildHeight(), 512),
            LivingEntity::isAlive
        ).size();
    }

    public static int countAliveBossesNear(ServerLevel level, ResourceLocation bossId, BlockPos pos, double radius) {
        AABB box = new AABB(pos).inflate(radius);
        int count = 0;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (e.isAlive() && bossId.equals(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()))) {
                count++;
            }
        }
        return count;
    }

    public static void broadcastServerwide(@Nullable MinecraftServer server, Component msg) {
        if (server == null) return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.sendSystemMessage(msg);
        }
    }

    public static String formatDelayMinutes(long minutes) {
        if (minutes % 60 == 0) {
            long h = minutes / 60;
            return h + (h == 1 ? " hour" : " hours");
        }
        return minutes + " minutes";
    }
}
