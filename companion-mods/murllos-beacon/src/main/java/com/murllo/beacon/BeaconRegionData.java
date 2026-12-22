package com.murllo.beacon;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.murllo.beacon.api.BeaconHooks;
import com.murllo.beacon.network.BeaconActivateSoundPayload;
import com.murllo.beacon.network.SyncBeaconBeamsPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class BeaconRegionData extends SavedData {
    private static final String DATA_NAME = "murllos_beacon_regions";
    private static final long REPLAY_SYNC_INTERVAL_TICKS = 100L;

    private static final Codec<BeaconRegionData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        ActiveBeaconEntry.CODEC.listOf().optionalFieldOf("beacons", List.of())
            .forGetter(data -> new ArrayList<>(data.entries.values())),
        RenegadedRecord.CODEC.listOf().optionalFieldOf("renegaded", List.of())
            .forGetter(BeaconRegionData::serializeRenegaded)
    ).apply(instance, BeaconRegionData::new));

    public static final SavedData.Factory<BeaconRegionData> FACTORY = new SavedData.Factory<>(
        BeaconRegionData::new,
        BeaconRegionData::load,
        DataFixTypes.LEVEL
    );

    private final Map<BlockPos, ActiveBeaconEntry> entries = new HashMap<>();
    private final Map<BlockPos, PendingThunder> pendingThunders = new HashMap<>();
    private final Map<BlockPos, Set<UUID>> renegadedByBeacon = new HashMap<>();

    public BeaconRegionData() {
    }

    private BeaconRegionData(List<ActiveBeaconEntry> loaded, List<RenegadedRecord> loadedRenegaded) {
        for (ActiveBeaconEntry entry : loaded) {
            this.entries.put(entry.pos().immutable(), entry);
        }
        for (RenegadedRecord rec : loadedRenegaded) {
            Set<UUID> set = new HashSet<>();
            for (String s : rec.playerUuids()) {
                try {
                    set.add(UUID.fromString(s));
                } catch (IllegalArgumentException ignored) {
                }
            }
            if (!set.isEmpty()) {
                this.renegadedByBeacon.put(rec.pos().immutable(), set);
            }
        }
    }

    private static BeaconRegionData load(CompoundTag tag, HolderLookup.Provider registries) {
        Tag payload = tag.get("data");
        if (payload == null) {
            return new BeaconRegionData();
        }
        return CODEC.parse(NbtOps.INSTANCE, payload).result().orElseGet(BeaconRegionData::new);
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CODEC.encodeStart(NbtOps.INSTANCE, this).result().ifPresent(encoded -> tag.put("data", encoded));
        return tag;
    }

    private List<RenegadedRecord> serializeRenegaded() {
        List<RenegadedRecord> list = new ArrayList<>();
        for (Map.Entry<BlockPos, Set<UUID>> e : this.renegadedByBeacon.entrySet()) {
            if (e.getValue().isEmpty()) {
                continue;
            }
            List<String> uuids = new ArrayList<>(e.getValue().size());
            for (UUID id : e.getValue()) {
                uuids.add(id.toString());
            }
            list.add(new RenegadedRecord(e.getKey(), uuids));
        }
        return list;
    }

    public static BeaconRegionData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    private Vec3 resolveWorldBase(ServerLevel level, ActiveBeaconEntry entry) {
        Vec3 live = BeaconHooks.resolveBeaconWorldBase(level, entry.pos(), entry.ownerGridId());
        return live != null ? live : new Vec3(entry.lastWorldX(), entry.lastWorldY(), entry.lastWorldZ());
    }

    private Vec3 resolveUpVector(ServerLevel level, ActiveBeaconEntry entry) {
        Vec3 live = BeaconHooks.resolveBeaconUpVector(level, entry.pos(), entry.ownerGridId());
        if (live != null && live.lengthSqr() > 1.0E-6) {
            return live.normalize();
        }
        Vec3 fallback = new Vec3(entry.lastUpX(), entry.lastUpY(), entry.lastUpZ());
        return fallback.lengthSqr() > 1.0E-6 ? fallback.normalize() : new Vec3(0.0, 1.0, 0.0);
    }

    public static void broadcastSound(ServerLevel serverLevel, BlockPos pos, int radius, int soundType) {
        if (radius <= 0 || serverLevel.players().isEmpty()) {
            return;
        }
        String gridId = BeaconHooks.getOwnerGridId(serverLevel, pos);
        Vec3 worldBase = BeaconHooks.resolveBeaconWorldBase(serverLevel, pos, gridId);
        double radiusSq = (double) radius * (double) radius;
        BeaconActivateSoundPayload payload = new BeaconActivateSoundPayload(
            pos, radius, soundType, worldBase.x, worldBase.y, worldBase.z, gridId
        );
        for (ServerPlayer player : serverLevel.players()) {
            Vec3 playerWorld = BeaconHooks.resolvePlayerWorldPos(serverLevel, player);
            double dx = playerWorld.x - worldBase.x;
            double dz = playerWorld.z - worldBase.z;
            if (dx * dx + dz * dz <= radiusSq && player.connection != null) {
                PacketDistributor.sendToPlayer(player, payload);
            }
        }
    }

    public void putBeacon(
        ServerLevel level,
        BlockPos pos,
        int radius,
        int durationTicks,
        Holder<MobEffect> effect,
        int amplifier,
        int beamColor,
        List<SyncBeaconBeamsPayload.ColorBand> colorBands,
        int pyramidLevels,
        boolean paused,
        boolean isNewActivation
    ) {
        long activatedAtTick;
        BlockPos immutablePos = pos.immutable();
        ActiveBeaconEntry prev = this.entries.get(immutablePos);
        if (isNewActivation && prev != null && !prev.effect().equals(effect)) {
            this.renegadedByBeacon.remove(immutablePos);
        }
        if (isNewActivation && !paused) {
            activatedAtTick = level.getGameTime();
            this.pendingThunders.put(
                immutablePos,
                new PendingThunder(activatedAtTick + BeaconBeamKinematics.THUNDER_TRIGGER_TICKS, radius)
            );
        } else {
            if (paused) {
                this.pendingThunders.remove(immutablePos);
            }
            activatedAtTick = prev != null ? prev.activatedAtTick() : -10000L;
        }
        int clampedLevels = Math.max(1, Math.min(BeaconRules.MAX_PYRAMID_LEVELS, pyramidLevels));
        List<SyncBeaconBeamsPayload.ColorBand> immutableBands = colorBands != null ? List.copyOf(colorBands) : List.of();
        String gridId = BeaconHooks.getOwnerGridId(level, immutablePos);
        if (gridId.isEmpty() && prev != null && !prev.ownerGridId().isEmpty()) {
            gridId = prev.ownerGridId();
        }
        Vec3 worldBase = BeaconHooks.resolveBeaconWorldBase(level, immutablePos, gridId);
        Vec3 up = BeaconHooks.resolveBeaconUpVector(level, immutablePos, gridId);
        ActiveBeaconEntry next = new ActiveBeaconEntry(
            immutablePos, radius, durationTicks, effect, amplifier, beamColor, immutableBands,
            activatedAtTick, clampedLevels, paused, gridId,
            worldBase.x, worldBase.y, worldBase.z, up.x, up.y, up.z
        );
        this.entries.put(immutablePos, next);
        if (isNewActivation || !next.equals(prev)) {
            this.setDirty();
            this.syncToAll(level);
        }
    }

    public void acceptMigratedBeacon(ServerLevel targetLevel, ActiveBeaconEntry entry, Set<UUID> renegaded) {
        BlockPos immutablePos = entry.pos().immutable();
        Vec3 worldBase = BeaconHooks.resolveBeaconWorldBase(targetLevel, immutablePos, entry.ownerGridId());
        Vec3 up = BeaconHooks.resolveBeaconUpVector(targetLevel, immutablePos, entry.ownerGridId());
        ActiveBeaconEntry updated = new ActiveBeaconEntry(
            immutablePos, entry.radius(), entry.durationTicks(), entry.effect(), entry.amplifier(),
            entry.beamColor(), entry.colorBands(), entry.activatedAtTick(), entry.pyramidLevels(),
            entry.paused(), entry.ownerGridId(),
            worldBase.x, worldBase.y, worldBase.z, up.x, up.y, up.z
        );
        this.entries.put(immutablePos, updated);
        if (renegaded != null && !renegaded.isEmpty()) {
            this.renegadedByBeacon.put(immutablePos, new HashSet<>(renegaded));
        }
        this.setDirty();
        this.syncToAll(targetLevel);
    }

    public void removeBeacon(ServerLevel level, BlockPos pos) {
        BlockPos immutablePos = pos.immutable();
        this.pendingThunders.remove(immutablePos);
        if (this.entries.remove(immutablePos) != null) {
            this.setDirty();
            this.syncToAll(level);
        }
    }

    public void clearRenegaded(BlockPos pos) {
        if (this.renegadedByBeacon.remove(pos.immutable()) != null) {
            this.setDirty();
        }
    }

    public void renegadeEffect(ServerLevel level, ServerPlayer player, Holder<MobEffect> effect) {
        Vec3 playerWorld = BeaconHooks.resolvePlayerWorldPos(level, player);
        UUID uuid = player.getUUID();
        boolean changed = false;
        for (ActiveBeaconEntry entry : this.entries.values()) {
            if (entry.paused() || !entry.effect().equals(effect)) {
                continue;
            }
            Vec3 base = resolveWorldBase(level, entry);
            double dx = playerWorld.x - base.x;
            double dz = playerWorld.z - base.z;
            double distSq = dx * dx + dz * dz;
            double radius = entry.radius();
            double recoverDist = Math.min(100.0, radius);
            if (distSq <= radius * radius && distSq > recoverDist * recoverDist) {
                this.renegadedByBeacon.computeIfAbsent(entry.pos(), k -> new HashSet<>()).add(uuid);
                changed = true;
            }
        }
        if (changed) {
            this.setDirty();
        }
    }

    public void tickPendingThunders(ServerLevel level) {
        long now = level.getGameTime();
        boolean hasMovingGridBeacon = false;
        for (ActiveBeaconEntry entry : this.entries.values()) {
            if (!entry.ownerGridId().isEmpty()) {
                hasMovingGridBeacon = true;
                break;
            }
        }
        if (!this.entries.isEmpty() && (now % REPLAY_SYNC_INTERVAL_TICKS == 0L || (hasMovingGridBeacon && now % 10L == 0L))) {
            this.syncToAll(level);
        }
        if (this.pendingThunders.isEmpty()) {
            return;
        }
        List<BlockPos> due = null;
        for (Map.Entry<BlockPos, PendingThunder> e : this.pendingThunders.entrySet()) {
            if (e.getValue() != null && now >= e.getValue().triggerTick()) {
                if (due == null) due = new ArrayList<>();
                due.add(e.getKey());
            }
        }
        if (due == null) {
            return;
        }
        for (BlockPos pos : due) {
            PendingThunder pending = this.pendingThunders.remove(pos);
            ActiveBeaconEntry entry = this.entries.get(pos);
            if (pending == null || entry == null || entry.paused()) continue;
            broadcastSound(level, pos, pending.radius(), BeaconActivateSoundPayload.SOUND_THUNDER);
        }
    }

    public void pruneInvalidBeacons(ServerLevel level) {
        if (this.entries.isEmpty()) {
            return;
        }
        boolean removedAny = false;
        List<Map.Entry<ActiveBeaconEntry, ServerLevel>> migrations = null;
        Iterator<Map.Entry<BlockPos, ActiveBeaconEntry>> it = this.entries.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<BlockPos, ActiveBeaconEntry> mapEntry = it.next();
            BlockPos pos = mapEntry.getKey();
            ActiveBeaconEntry entry = mapEntry.getValue();
            BeaconHooks.ValidationResult validation = BeaconHooks.validateStoredBeacon(level, pos, entry.ownerGridId());
            if (validation.action() == BeaconHooks.ValidationResult.Action.KEEP_UNLOADED) {
                continue;
            }
            if (validation.action() == BeaconHooks.ValidationResult.Action.MIGRATE && validation.migratedLevel() != null) {
                if (migrations == null) migrations = new ArrayList<>();
                migrations.add(Map.entry(entry, validation.migratedLevel()));
                it.remove();
                this.pendingThunders.remove(pos);
                removedAny = true;
                continue;
            }
            boolean invalid;
            boolean blockGone;
            if (validation.action() == BeaconHooks.ValidationResult.Action.PRUNE) {
                invalid = true;
                blockGone = true;
            } else {
                if (!level.hasChunkAt(pos)) continue;
                blockGone = !level.getBlockState(pos).is(Blocks.BEACON);
                BlockEntity be = blockGone ? null : level.getBlockEntity(pos);
                invalid = blockGone || (be instanceof MurlloBeaconEntityAccess access && !access.murllo$isBeamActive());
            }
            if (invalid) {
                this.pendingThunders.remove(pos);
                if (blockGone) this.renegadedByBeacon.remove(pos);
                it.remove();
                removedAny = true;
            }
        }
        if (migrations != null) {
            for (Map.Entry<ActiveBeaconEntry, ServerLevel> mig : migrations) {
                ActiveBeaconEntry entry = mig.getKey();
                Set<UUID> renegaded = this.renegadedByBeacon.remove(entry.pos());
                BeaconRegionData.get(mig.getValue()).acceptMigratedBeacon(mig.getValue(), entry, renegaded);
            }
        }
        if (removedAny) {
            this.setDirty();
            this.syncToAll(level);
        }
    }

    public boolean hasNearbyActiveBeacon(ServerLevel level, BlockPos pos, int pyramidLevels) {
        String myGridId = BeaconHooks.getOwnerGridId(level, pos);
        Vec3 myWorld = BeaconHooks.resolveBeaconWorldBase(level, pos, myGridId);
        for (ActiveBeaconEntry entry : this.entries.values()) {
            if (entry.pos().equals(pos) || entry.paused()) continue;
            Vec3 otherWorld = resolveWorldBase(level, entry);
            int minDist = Math.max(entry.pyramidLevels(), pyramidLevels);
            double dx = myWorld.x - otherWorld.x;
            double dz = myWorld.z - otherWorld.z;
            if (dx * dx + dz * dz <= (double) minDist * (double) minDist) {
                return true;
            }
        }
        return false;
    }

    public SyncBeaconBeamsPayload createSyncPayload(ServerLevel level) {
        long now = level.getGameTime();
        List<SyncBeaconBeamsPayload.BeamEntry> beams = new ArrayList<>(this.entries.size());
        for (ActiveBeaconEntry entry : this.entries.values()) {
            long ageTicks = entry.activatedAtTick() < 0L ? BeaconBeamKinematics.ANIMATION_COMPLETE_TICKS : Math.max(0L, now - entry.activatedAtTick());
            List<SyncBeaconBeamsPayload.ColorBand> bands = entry.colorBands();
            if (bands == null || bands.isEmpty()) {
                bands = List.of(new SyncBeaconBeamsPayload.ColorBand(0, entry.beamColor()));
            }
            Vec3 worldBase = resolveWorldBase(level, entry);
            Vec3 up = resolveUpVector(level, entry);
            beams.add(new SyncBeaconBeamsPayload.BeamEntry(
                entry.pos(), entry.beamColor(), bands, ageTicks, entry.pyramidLevels(), entry.radius(),
                entry.paused(), entry.ownerGridId(),
                worldBase.x, worldBase.y, worldBase.z, up.x, up.y, up.z
            ));
        }
        return new SyncBeaconBeamsPayload(level.dimension().location().toString(), beams);
    }

    public void syncToPlayer(ServerLevel level, ServerPlayer player) {
        if (player.connection != null) {
            PacketDistributor.sendToPlayer(player, createSyncPayload(level));
        }
    }

    public void syncToAll(ServerLevel level) {
        if (level.players().isEmpty()) {
            return;
        }
        SyncBeaconBeamsPayload payload = createSyncPayload(level);
        for (ServerPlayer player : level.players()) {
            if (player.connection != null) {
                PacketDistributor.sendToPlayer(player, payload);
            }
        }
    }

    public void applyEffectsToPlayers(ServerLevel level) {
        if (this.entries.isEmpty()) {
            return;
        }
        boolean dirty = false;
        for (ServerPlayer player : level.players()) {
            if (!player.isAlive()) continue;
            Vec3 playerWorld = BeaconHooks.resolvePlayerWorldPos(level, player);
            UUID uuid = player.getUUID();
            for (ActiveBeaconEntry entry : this.entries.values()) {
                if (entry.paused()) continue;
                Vec3 base = resolveWorldBase(level, entry);
                double dx = playerWorld.x - base.x;
                double dz = playerWorld.z - base.z;
                double distSq = dx * dx + dz * dz;
                double r = entry.radius();
                if (distSq > r * r) continue;
                Set<UUID> renegaded = this.renegadedByBeacon.get(entry.pos());
                if (renegaded != null && renegaded.contains(uuid)) {
                    double recoverDist = Math.min(100.0, r);
                    if (distSq > recoverDist * recoverDist) continue;
                    renegaded.remove(uuid);
                    if (renegaded.isEmpty()) this.renegadedByBeacon.remove(entry.pos());
                    dirty = true;
                }
                player.addEffect(new MobEffectInstance(entry.effect(), entry.durationTicks(), entry.amplifier(), true, true));
            }
        }
        if (dirty) {
            this.setDirty();
        }
    }

    public record ActiveBeaconEntry(
        BlockPos pos,
        int radius,
        int durationTicks,
        Holder<MobEffect> effect,
        int amplifier,
        int beamColor,
        List<SyncBeaconBeamsPayload.ColorBand> colorBands,
        long activatedAtTick,
        int pyramidLevels,
        boolean paused,
        String ownerGridId,
        double lastWorldX,
        double lastWorldY,
        double lastWorldZ,
        double lastUpX,
        double lastUpY,
        double lastUpZ
    ) {
        private static final Codec<List<Double>> VEC3_CODEC = Codec.DOUBLE.listOf();

        public static final Codec<ActiveBeaconEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BlockPos.CODEC.fieldOf("pos").forGetter(ActiveBeaconEntry::pos),
            Codec.INT.fieldOf("radius").forGetter(ActiveBeaconEntry::radius),
            Codec.INT.fieldOf("duration_ticks").forGetter(ActiveBeaconEntry::durationTicks),
            BuiltInRegistries.MOB_EFFECT.holderByNameCodec().fieldOf("effect").forGetter(ActiveBeaconEntry::effect),
            Codec.INT.fieldOf("amplifier").forGetter(ActiveBeaconEntry::amplifier),
            Codec.INT.optionalFieldOf("beam_color", -1).forGetter(ActiveBeaconEntry::beamColor),
            SyncBeaconBeamsPayload.ColorBand.CODEC.listOf().optionalFieldOf("color_bands", List.of()).forGetter(ActiveBeaconEntry::colorBands),
            Codec.LONG.optionalFieldOf("activated_at_tick", -10000L).forGetter(ActiveBeaconEntry::activatedAtTick),
            Codec.INT.optionalFieldOf("pyramid_levels", 1).forGetter(ActiveBeaconEntry::pyramidLevels),
            Codec.BOOL.optionalFieldOf("paused", false).forGetter(ActiveBeaconEntry::paused),
            Codec.STRING.optionalFieldOf("owner_grid_id", "").forGetter(ActiveBeaconEntry::ownerGridId),
            VEC3_CODEC.optionalFieldOf("last_world", List.of(0.0, 0.0, 0.0))
                .forGetter(e -> List.of(e.lastWorldX, e.lastWorldY, e.lastWorldZ)),
            VEC3_CODEC.optionalFieldOf("last_up", List.of(0.0, 1.0, 0.0))
                .forGetter(e -> List.of(e.lastUpX, e.lastUpY, e.lastUpZ))
        ).apply(instance, (pos, radius, durationTicks, effect, amplifier, beamColor, colorBands,
                           activatedAtTick, pyramidLevels, paused, ownerGridId, worldList, upList) ->
            new ActiveBeaconEntry(
                pos, radius, durationTicks, effect, amplifier, beamColor, colorBands,
                activatedAtTick, pyramidLevels, paused, ownerGridId,
                worldList.size() > 0 ? worldList.get(0) : 0.0,
                worldList.size() > 1 ? worldList.get(1) : 0.0,
                worldList.size() > 2 ? worldList.get(2) : 0.0,
                upList.size() > 0 ? upList.get(0) : 0.0,
                upList.size() > 1 ? upList.get(1) : 1.0,
                upList.size() > 2 ? upList.get(2) : 0.0
            )
        ));
    }

    private record RenegadedRecord(BlockPos pos, List<String> playerUuids) {
        static final Codec<RenegadedRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BlockPos.CODEC.fieldOf("pos").forGetter(RenegadedRecord::pos),
            Codec.STRING.listOf().optionalFieldOf("players", List.of()).forGetter(RenegadedRecord::playerUuids)
        ).apply(instance, RenegadedRecord::new));
    }

    private record PendingThunder(long triggerTick, int radius) {
    }
}
