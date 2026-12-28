package com.murllo.beacon;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.murllo.beacon.api.BeaconHooks;
import com.murllo.beacon.network.BeaconActivateSoundPayload;
import com.murllo.beacon.network.BeaconWarpSurgePayload;
import com.murllo.beacon.network.BeaconWarpTargetsPayload;
import com.murllo.beacon.network.SyncBeaconBeamsPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
            .forGetter(BeaconRegionData::serializeRenegaded),
        RenegadedRecord.CODEC.listOf().optionalFieldOf("discovered", List.of())
            .forGetter(BeaconRegionData::serializeDiscovered)
    ).apply(instance, BeaconRegionData::new));

    public static final SavedData.Factory<BeaconRegionData> FACTORY = new SavedData.Factory<>(
        BeaconRegionData::new,
        BeaconRegionData::load,
        DataFixTypes.LEVEL
    );

    private final Map<BlockPos, ActiveBeaconEntry> entries = new HashMap<>();
    private final Map<BlockPos, PendingThunder> pendingThunders = new HashMap<>();
    private final Map<BlockPos, Set<UUID>> renegadedByBeacon = new HashMap<>();
    private final Map<BlockPos, Set<UUID>> discoveredByBeacon = new HashMap<>();
    private final List<PendingWarp> pendingWarps = new ArrayList<>();

    public BeaconRegionData() {
    }

    private BeaconRegionData(List<ActiveBeaconEntry> loaded, List<RenegadedRecord> loadedRenegaded, List<RenegadedRecord> loadedDiscovered) {
        for (ActiveBeaconEntry entry : loaded) {
            this.entries.put(entry.pos().immutable(), entry);
        }
        loadUuidMap(loadedRenegaded, this.renegadedByBeacon);
        loadUuidMap(loadedDiscovered, this.discoveredByBeacon);
    }

    private static void loadUuidMap(List<RenegadedRecord> records, Map<BlockPos, Set<UUID>> target) {
        for (RenegadedRecord rec : records) {
            Set<UUID> set = new HashSet<>();
            for (String s : rec.playerUuids()) {
                try {
                    set.add(UUID.fromString(s));
                } catch (IllegalArgumentException ignored) {
                }
            }
            if (!set.isEmpty()) {
                target.put(rec.pos().immutable(), set);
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
        return serializeUuidMap(this.renegadedByBeacon);
    }

    private List<RenegadedRecord> serializeDiscovered() {
        return serializeUuidMap(this.discoveredByBeacon);
    }

    private static List<RenegadedRecord> serializeUuidMap(Map<BlockPos, Set<UUID>> map) {
        List<RenegadedRecord> list = new ArrayList<>();
        for (Map.Entry<BlockPos, Set<UUID>> e : map.entrySet()) {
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
        Vec3 live = BeaconHooks.resolveLiveBeaconWorldBase(level, entry.pos(), entry.ownerGridId());
        return live != null ? live : new Vec3(entry.lastWorldX(), entry.lastWorldY(), entry.lastWorldZ());
    }

    private Vec3 resolveUpVector(ServerLevel level, ActiveBeaconEntry entry) {
        Vec3 live = BeaconHooks.resolveLiveBeaconUpVector(level, entry.pos(), entry.ownerGridId());
        if (live != null && live.lengthSqr() > 1.0E-6) {
            return live.normalize();
        }
        Vec3 fallback = new Vec3(entry.lastUpX(), entry.lastUpY(), entry.lastUpZ());
        return fallback.lengthSqr() > 1.0E-6 ? fallback.normalize() : new Vec3(0.0, 1.0, 0.0);
    }

    /**
     * Persists live world coordinates & tilt for loaded moving-grid beacons so that the instant
     * a Sable grid unloads (or the server shuts down), its beacon remains visible at its exact
     * resting world location and orientation.
     */
    public boolean snapshotGridPoses(ServerLevel level, String onlyGridId) {
        if (this.entries.isEmpty()) return false;
        boolean changed = false;
        for (Map.Entry<BlockPos, ActiveBeaconEntry> mapEntry : this.entries.entrySet()) {
            ActiveBeaconEntry entry = mapEntry.getValue();
            String gridId = entry.ownerGridId();
            if (gridId.isEmpty()) continue;
            if (onlyGridId != null && !onlyGridId.equals(gridId)) continue;
            Vec3 liveBase = BeaconHooks.resolveLiveBeaconWorldBase(level, entry.pos(), gridId);
            if (liveBase == null) continue;
            Vec3 liveUp = BeaconHooks.resolveLiveBeaconUpVector(level, entry.pos(), gridId);
            double ux = entry.lastUpX(), uy = entry.lastUpY(), uz = entry.lastUpZ();
            if (liveUp != null && liveUp.lengthSqr() > 1.0E-6) {
                Vec3 norm = liveUp.normalize();
                ux = norm.x; uy = norm.y; uz = norm.z;
            }
            double dPosSq = (liveBase.x - entry.lastWorldX()) * (liveBase.x - entry.lastWorldX())
                + (liveBase.y - entry.lastWorldY()) * (liveBase.y - entry.lastWorldY())
                + (liveBase.z - entry.lastWorldZ()) * (liveBase.z - entry.lastWorldZ());
            double dUpSq = (ux - entry.lastUpX()) * (ux - entry.lastUpX())
                + (uy - entry.lastUpY()) * (uy - entry.lastUpY())
                + (uz - entry.lastUpZ()) * (uz - entry.lastUpZ());
            if (dPosSq > 1.0E-4 || dUpSq > 1.0E-6) {
                mapEntry.setValue(new ActiveBeaconEntry(
                    entry.pos(), entry.radius(), entry.durationTicks(), entry.effect(), entry.amplifier(),
                    entry.beamColor(), entry.colorBands(), entry.optics(), entry.activatedAtTick(),
                    entry.pyramidLevels(), entry.paused(), gridId,
                    liveBase.x, liveBase.y, liveBase.z, ux, uy, uz,
                    entry.visualStyle(), entry.waypointName(), entry.dimensionalUnlocked()
                ));
                changed = true;
            }
        }
        if (changed) {
            this.setDirty();
        }
        return changed;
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
        BeaconOptics.Column column,
        int pyramidLevels,
        boolean paused,
        boolean isNewActivation
    ) {
        putBeacon(level, pos, radius, durationTicks, effect, amplifier, column, pyramidLevels, paused, isNewActivation, BeaconVisualStyle.DEFAULT);
    }

    public void putBeacon(
        ServerLevel level,
        BlockPos pos,
        int radius,
        int durationTicks,
        Holder<MobEffect> effect,
        int amplifier,
        BeaconOptics.Column column,
        int pyramidLevels,
        boolean paused,
        boolean isNewActivation,
        BeaconVisualStyle visualStyle
    ) {
        putBeacon(level, pos, radius, durationTicks, effect, amplifier, column, pyramidLevels, paused, isNewActivation, visualStyle, null);
    }

    public void putBeacon(
        ServerLevel level,
        BlockPos pos,
        int radius,
        int durationTicks,
        Holder<MobEffect> effect,
        int amplifier,
        BeaconOptics.Column column,
        int pyramidLevels,
        boolean paused,
        boolean isNewActivation,
        BeaconVisualStyle visualStyle,
        String waypointName
    ) {
        ActiveBeaconEntry prev = this.entries.get(pos.immutable());
        putBeacon(level, pos, radius, durationTicks, effect, amplifier, column, pyramidLevels, paused,
            isNewActivation, visualStyle, waypointName, prev != null && prev.dimensionalUnlocked());
    }

    public void putBeacon(
        ServerLevel level,
        BlockPos pos,
        int radius,
        int durationTicks,
        Holder<MobEffect> effect,
        int amplifier,
        BeaconOptics.Column column,
        int pyramidLevels,
        boolean paused,
        boolean isNewActivation,
        BeaconVisualStyle visualStyle,
        String waypointName,
        boolean dimensionalUnlocked
    ) {
        BeaconVisualStyle style = visualStyle != null ? visualStyle.validated() : BeaconVisualStyle.DEFAULT;
        long activatedAtTick;
        BlockPos immutablePos = pos.immutable();
        ActiveBeaconEntry prev = this.entries.get(immutablePos);
        String resolvedName = waypointName != null
            ? BeaconWarpRules.sanitizeName(waypointName)
            : (prev != null ? prev.waypointName() : "");
        // A moving grid already publishes its interpolated position on the regular
        // ten-tick sync. Do not broadcast a second copy for unchanged optics.
        if (!isNewActivation && prev != null && level.getGameTime() % 80L != 0L
            && prev.paused() == paused && prev.amplifier() == amplifier && prev.effect().equals(effect)
            && prev.radius() == radius && prev.pyramidLevels() == pyramidLevels
            && prev.optics().equals(column.optics()) && prev.colorBands().equals(column.bands())
            && prev.visualStyle().equals(style) && prev.waypointName().equals(resolvedName)
            && prev.dimensionalUnlocked() == dimensionalUnlocked) return;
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
        String gridId = BeaconHooks.getOwnerGridId(level, immutablePos);
        if (gridId.isEmpty() && prev != null && !prev.ownerGridId().isEmpty()) {
            gridId = prev.ownerGridId();
        }
        Vec3 liveBase = BeaconHooks.resolveLiveBeaconWorldBase(level, immutablePos, gridId);
        Vec3 worldBase = liveBase != null
            ? liveBase
            : (prev != null ? new Vec3(prev.lastWorldX(), prev.lastWorldY(), prev.lastWorldZ())
                : new Vec3(immutablePos.getX() + 0.5, immutablePos.getY(), immutablePos.getZ() + 0.5));
        Vec3 liveUp = BeaconHooks.resolveLiveBeaconUpVector(level, immutablePos, gridId);
        Vec3 up = (liveUp != null && liveUp.lengthSqr() > 1.0E-6)
            ? liveUp.normalize()
            : (prev != null ? new Vec3(prev.lastUpX(), prev.lastUpY(), prev.lastUpZ()) : new Vec3(0.0, 1.0, 0.0));
        ActiveBeaconEntry next = new ActiveBeaconEntry(
            immutablePos, radius, durationTicks, effect, amplifier, column.topColor(), column.bands(), column.optics(),
            activatedAtTick, clampedLevels, paused, gridId,
            worldBase.x, worldBase.y, worldBase.z, up.x, up.y, up.z, style, resolvedName, dimensionalUnlocked
        );
        this.entries.put(immutablePos, next);
        if (isNewActivation || !next.equals(prev)) {
            this.setDirty();
            this.syncToAll(level);
        }
    }

    public void updateVisualStyle(ServerLevel level, BlockPos pos, BeaconVisualStyle visualStyle, boolean replayIgnition) {
        BlockPos immutablePos = pos.immutable();
        ActiveBeaconEntry prev = this.entries.get(immutablePos);
        if (prev == null) return;
        BeaconVisualStyle style = visualStyle != null ? visualStyle.validated() : BeaconVisualStyle.DEFAULT;
        BeaconOptics.Column column = style.throughBlocks() == prev.visualStyle().throughBlocks()
            ? new BeaconOptics.Column(prev.colorBands(), prev.optics())
            : BeaconOptics.scan(level, pos, prev.dimensionalUnlocked(), style.throughBlocks());
        long activatedAtTick = (replayIgnition && !prev.paused()) ? level.getGameTime() : prev.activatedAtTick();
        ActiveBeaconEntry next = new ActiveBeaconEntry(
            prev.pos(), prev.radius(), prev.durationTicks(), prev.effect(), prev.amplifier(),
            column.topColor(), column.bands(), column.optics(), activatedAtTick, prev.pyramidLevels(),
            prev.paused(), prev.ownerGridId(),
            prev.lastWorldX(), prev.lastWorldY(), prev.lastWorldZ(),
            prev.lastUpX(), prev.lastUpY(), prev.lastUpZ(), style, prev.waypointName(), prev.dimensionalUnlocked()
        );
        this.entries.put(immutablePos, next);
        if (replayIgnition || !next.equals(prev)) {
            this.setDirty();
            this.syncToAll(level);
        }
    }

    public void updateWaypointName(ServerLevel level, BlockPos pos, String name) {
        BlockPos immutablePos = pos.immutable();
        ActiveBeaconEntry prev = this.entries.get(immutablePos);
        if (prev == null) return;
        String clean = BeaconWarpRules.sanitizeName(name);
        if (clean.equals(prev.waypointName())) return;
        ActiveBeaconEntry next = new ActiveBeaconEntry(
            prev.pos(), prev.radius(), prev.durationTicks(), prev.effect(), prev.amplifier(),
            prev.beamColor(), prev.colorBands(), prev.optics(), prev.activatedAtTick(), prev.pyramidLevels(),
            prev.paused(), prev.ownerGridId(),
            prev.lastWorldX(), prev.lastWorldY(), prev.lastWorldZ(),
            prev.lastUpX(), prev.lastUpY(), prev.lastUpZ(), prev.visualStyle(), clean, prev.dimensionalUnlocked()
        );
        this.entries.put(immutablePos, next);
        this.setDirty();
    }

    public boolean markDiscovered(ServerLevel level, BlockPos pos, ServerPlayer player, boolean notify) {
        if (markDiscovered(pos, player.getUUID())) {
            if (notify) {
                ActiveBeaconEntry entry = this.entries.get(pos.immutable());
                String name = BeaconWarpRules.displayName(entry != null ? entry.waypointName() : "", pos.immutable());
                player.displayClientMessage(
                    Component.literal("Discovered Beacon Waypoint: " + name).withStyle(ChatFormatting.AQUA),
                    true
                );
            }
            return true;
        }
        return false;
    }

    public boolean markDiscovered(BlockPos pos, UUID playerId) {
        BlockPos key = pos.immutable();
        Set<UUID> set = this.discoveredByBeacon.computeIfAbsent(key, k -> new HashSet<>());
        if (set.add(playerId)) {
            this.setDirty();
            return true;
        }
        return false;
    }

    public boolean hasDiscovered(BlockPos pos, UUID playerId) {
        Set<UUID> set = this.discoveredByBeacon.get(pos);
        return set != null && set.contains(playerId);
    }

    public boolean canWarpTo(BlockPos pos, UUID playerId) {
        return !BeaconConfig.isWarpDiscoveryRequired() || hasDiscovered(pos, playerId);
    }

    public BeaconWarpTargetsPayload createWarpTargetsPayload(ServerLevel level, BlockPos originPos, String originName, ServerPlayer player) {
        ActiveBeaconEntry origin = this.entries.get(originPos.immutable());
        return createWarpTargetsPayload(level, originPos, originName, origin != null && origin.dimensionalUnlocked(), player.getUUID());
    }

    public BeaconWarpTargetsPayload createWarpTargetsPayload(ServerLevel level, BlockPos originPos, String originName, UUID playerId) {
        ActiveBeaconEntry origin = this.entries.get(originPos.immutable());
        return createWarpTargetsPayload(level, originPos, originName, origin != null && origin.dimensionalUnlocked(), playerId);
    }

    public BeaconWarpTargetsPayload createWarpTargetsPayload(
        ServerLevel level, BlockPos originPos, String originName, boolean originDimensionalFlag, UUID playerId
    ) {
        BlockPos originKey = originPos.immutable();
        ActiveBeaconEntry origin = this.entries.get(originKey);
        String resolvedOriginName = BeaconWarpRules.sanitizeName(
            originName != null && !originName.isEmpty() ? originName : (origin != null ? origin.waypointName() : "")
        );
        boolean dimUnlocked = originDimensionalFlag || (origin != null && origin.dimensionalUnlocked());
        int originRiftH = (origin != null && origin.optics().riftReachable()) ? origin.optics().riftHeight() : 0;

        if (origin == null) {
            return new BeaconWarpTargetsPayload(originKey, resolvedOriginName, dimUnlocked, 0, false, "Activate this beacon to warp", List.of());
        }
        if (origin.paused()) {
            return new BeaconWarpTargetsPayload(originKey, resolvedOriginName, dimUnlocked, originRiftH, false, "Resume this beacon to warp", List.of());
        }

        boolean canUseBridges = origin.visualStyle().bridges() && BeaconBridgeRules.canBridge(origin.optics());
        boolean canUseRift = dimUnlocked && origin.optics().riftReachable();
        if (!canUseBridges && !canUseRift) {
            String reason;
            if (dimUnlocked && !origin.optics().riftReachable()) {
                reason = "Tinted glass blocks the Dimensional Rift";
            } else if (!origin.visualStyle().bridges()) {
                reason = "Enable Sky Bridges or unlock Dimensional Rift";
            } else {
                reason = "Glass cap blocks sky bridges";
            }
            return new BeaconWarpTargetsPayload(originKey, resolvedOriginName, dimUnlocked, originRiftH, false, reason, List.of());
        }

        String originDimId = level.dimension().location().toString();
        Vec3 originBase = resolveWorldBase(level, origin);
        int originColor = origin.colorAtHeight(BeaconBridgeRules.anchorHeight(origin.optics()));
        BeaconVisualStyle styleA = origin.visualStyle();
        List<BeaconWarpTargetsPayload.WarpTarget> targets = new ArrayList<>();
        Set<BlockPos> linkedByBridge = new HashSet<>();

        // 1) Same-dimension Sky Bridge connections.
        if (canUseBridges) {
            for (ActiveBeaconEntry other : this.entries.values()) {
                if (other.pos().equals(originKey)) continue;
                Vec3 otherBase = resolveWorldBase(level, other);
                double worldDist = originBase.distanceTo(otherBase);
                BeaconVisualStyle styleB = other.visualStyle();
                int otherColor = other.colorAtHeight(BeaconBridgeRules.anchorHeight(other.optics()));
                if (!BeaconBridgeRules.isConnected(
                    worldDist,
                    styleA.bridges(), styleA.matchingLinks(), styleA.useCombinedReach(),
                    origin.paused(), origin.optics(), originColor, origin.radius(),
                    styleB.bridges(), styleB.matchingLinks(), styleB.useCombinedReach(),
                    other.paused(), other.optics(), otherColor, other.radius()
                )) {
                    continue;
                }
                linkedByBridge.add(other.pos());
                boolean discovered = canWarpTo(other.pos(), playerId);
                int distInt = Math.max(1, (int) Math.round(worldDist));
                int cost = BeaconWarpRules.xpCostForDistance(worldDist);
                String targetName = BeaconWarpRules.displayName(other.waypointName(), other.pos());
                int swatchColor = resolveSwatchColor(otherColor, styleB);
                targets.add(new BeaconWarpTargetsPayload.WarpTarget(
                    originDimId, other.pos(), targetName, swatchColor, distInt, cost, discovered, false
                ));
            }
        }

        // 2) Interdimensional (and same-dimension cavern/unbridged) Dimensional Rift connections.
        if (canUseRift && level.getServer() != null) {
            for (ServerLevel otherLevel : level.getServer().getAllLevels()) {
                String otherDimId = otherLevel.dimension().location().toString();
                boolean crossDim = otherLevel != level;
                BeaconRegionData otherData = crossDim ? BeaconRegionData.get(otherLevel) : this;
                for (ActiveBeaconEntry other : otherData.entries.values()) {
                    if (!crossDim && (other.pos().equals(originKey) || linkedByBridge.contains(other.pos()))) {
                        continue;
                    }
                    if (other.paused() || !other.dimensionalUnlocked() || !other.optics().riftReachable()) {
                        continue;
                    }
                    boolean discovered = otherData.canWarpTo(other.pos(), playerId);
                    double worldDist = crossDim ? 0.0 : originBase.distanceTo(otherData.resolveWorldBase(otherLevel, other));
                    int distInt = crossDim ? 0 : Math.max(1, (int) Math.round(worldDist));
                    int cost = BeaconWarpRules.xpCostForRiftWarp(crossDim, worldDist);
                    String targetName = BeaconWarpRules.displayName(other.waypointName(), other.pos());
                    int otherColor = other.colorAtHeight(Math.max(1, other.optics().riftHeight() - 1));
                    int swatchColor = resolveSwatchColor(otherColor, other.visualStyle());
                    targets.add(new BeaconWarpTargetsPayload.WarpTarget(
                        otherDimId, other.pos(), targetName, swatchColor, distInt, cost, discovered, true
                    ));
                }
            }
        }

        targets.sort((a, b) -> {
            if (a.discovered() != b.discovered()) return a.discovered() ? -1 : 1;
            if (a.dimensional() != b.dimensional()) return a.dimensional() ? 1 : -1;
            if (a.dimensional()) {
                int dimCmp = a.dimensionId().compareTo(b.dimensionId());
                if (dimCmp != 0) return dimCmp;
                return a.name().compareToIgnoreCase(b.name());
            }
            return Integer.compare(a.distanceBlocks(), b.distanceBlocks());
        });

        String hint = targets.isEmpty()
            ? (canUseRift ? "No connected beacons or rifts found" : "No connected beacons in range")
            : "";
        return new BeaconWarpTargetsPayload(originKey, resolvedOriginName, dimUnlocked, originRiftH, true, hint, List.copyOf(targets));
    }

    private static int resolveSwatchColor(int beamColor, BeaconVisualStyle style) {
        int rgb = beamColor & 0xFFFFFF;
        if (rgb == 0xFFFFFF && style.customized()) {
            if (style.funnelPerLevelColors()) {
                return style.funnelLevelRgb().get(0) & 0xFFFFFF;
            }
            if (style.funnelColor() == BeaconVisualStyle.TINT_CUSTOM) {
                return style.funnelRgb() & 0xFFFFFF;
            }
        }
        return rgb;
    }

    private static ServerLevel findLevelByDimensionId(ServerLevel originLevel, String dimId) {
        if (dimId == null || dimId.isEmpty() || dimId.equals(originLevel.dimension().location().toString())) {
            return originLevel;
        }
        if (originLevel.getServer() == null) return null;
        for (ServerLevel candidate : originLevel.getServer().getAllLevels()) {
            if (candidate.dimension().location().toString().equals(dimId)) {
                return candidate;
            }
        }
        return null;
    }

    public boolean beginWarp(ServerLevel level, ServerPlayer player, BlockPos originPos, BlockPos targetPos) {
        return beginWarp(level, player, originPos, level.dimension().location().toString(), targetPos);
    }

    public boolean beginWarp(ServerLevel level, ServerPlayer player, BlockPos originPos, String targetDimId, BlockPos targetPos) {
        BlockPos originKey = originPos.immutable();
        BlockPos targetKey = targetPos.immutable();
        ServerLevel targetLevel = findLevelByDimensionId(level, targetDimId);
        if (targetLevel == null) return false;
        boolean crossDim = targetLevel != level;
        if (!crossDim && originKey.equals(targetKey)) return false;

        ActiveBeaconEntry origin = this.entries.get(originKey);
        BeaconRegionData targetData = crossDim ? BeaconRegionData.get(targetLevel) : this;
        ActiveBeaconEntry target = targetData.entries.get(targetKey);
        if (origin == null || target == null || origin.paused() || target.paused()) return false;
        UUID playerId = player.getUUID();
        if (!targetData.canWarpTo(targetKey, playerId)) return false;

        // Avoid duplicate overlapping warps for the same player.
        for (int i = 0; i < this.pendingWarps.size(); i++) {
            if (this.pendingWarps.get(i).playerId().equals(playerId)) {
                return false;
            }
        }

        Vec3 fromBase = resolveWorldBase(level, origin);
        Vec3 fromUp = resolveUpVector(level, origin);
        Vec3 toBase = targetData.resolveWorldBase(targetLevel, target);
        Vec3 toUp = targetData.resolveUpVector(targetLevel, target);
        double worldDist = crossDim ? 0.0 : fromBase.distanceTo(toBase);

        int originColor = origin.colorAtHeight(BeaconBridgeRules.anchorHeight(origin.optics()));
        int targetColor = target.colorAtHeight(BeaconBridgeRules.anchorHeight(target.optics()));
        BeaconVisualStyle styleA = origin.visualStyle();
        BeaconVisualStyle styleB = target.visualStyle();

        boolean bridgeConnected = !crossDim && BeaconBridgeRules.isConnected(
            worldDist,
            styleA.bridges(), styleA.matchingLinks(), styleA.useCombinedReach(),
            origin.paused(), origin.optics(), originColor, origin.radius(),
            styleB.bridges(), styleB.matchingLinks(), styleB.useCombinedReach(),
            target.paused(), target.optics(), targetColor, target.radius()
        );
        boolean riftConnected = origin.dimensionalUnlocked() && origin.optics().riftReachable()
            && target.dimensionalUnlocked() && target.optics().riftReachable();

        if (!bridgeConnected && !riftConnected) {
            return false;
        }
        boolean dimensionalWarp = !bridgeConnected;

        boolean creative = player.getAbilities().instabuild;
        int xpCost = creative
            ? 0
            : (dimensionalWarp
                ? BeaconWarpRules.xpCostForRiftWarp(crossDim, worldDist)
                : BeaconWarpRules.xpCostForDistance(worldDist));
        if (!creative && BeaconWarpRules.getSpendableXp(player) < xpCost) {
            return false;
        }

        int surgeRgb = originColor & 0xFFFFFF;
        if (dimensionalWarp) {
            surgeRgb = 0xB35CFF; // Ender-violet dimensional rift lightning
        } else if (styleA.customized() && styleA.funnelColor() == BeaconVisualStyle.TINT_CUSTOM) {
            surgeRgb = styleA.funnelRgb();
        } else if (surgeRgb == 0xFFFFFF) {
            surgeRgb = 0x55E8FF;
        }

        int surgeMode = !dimensionalWarp
            ? BeaconWarpSurgePayload.MODE_BRIDGE
            : (crossDim ? BeaconWarpSurgePayload.MODE_RIFT_DEPART : BeaconWarpSurgePayload.MODE_RIFT_BOTH);

        double fromRiftH = dimensionalWarp
            ? Math.max(BeaconOptics.MIN_RIFT_CLEARANCE, origin.optics().riftHeight())
            : BeaconBridgeRules.anchorHeight(origin.optics());
        double toRiftH = dimensionalWarp
            ? Math.max(BeaconOptics.MIN_RIFT_CLEARANCE, target.optics().riftHeight())
            : BeaconBridgeRules.anchorHeight(target.optics());

        // Broadcast crackling electric sky-bridge or Dimensional Rift bolt to every player in the origin dimension.
        BeaconWarpSurgePayload surge = new BeaconWarpSurgePayload(
            level.dimension().location().toString(),
            surgeMode,
            originKey, targetKey, surgeRgb,
            fromBase.x, fromBase.y, fromBase.z, fromUp.x, fromUp.y, fromUp.z, fromRiftH,
            toBase.x, toBase.y, toBase.z, toUp.x, toUp.y, toUp.z, toRiftH
        );
        for (ServerPlayer viewer : level.players()) {
            if (viewer.connection != null) {
                PacketDistributor.sendToPlayer(viewer, surge);
            }
        }

        level.playSound(null, fromBase.x, fromBase.y + 1.0, fromBase.z,
            SoundEvents.TRIDENT_THUNDER.value(), SoundSource.BLOCKS, 1.4f, dimensionalWarp ? 1.05f : 1.35f);
        level.playSound(null, fromBase.x, fromBase.y + 1.0, fromBase.z,
            dimensionalWarp ? SoundEvents.END_PORTAL_FRAME_FILL : SoundEvents.BEACON_POWER_SELECT,
            SoundSource.BLOCKS, 1.0f, dimensionalWarp ? 0.9f : 1.5f);

        String resolvedTargetDim = targetLevel.dimension().location().toString();
        this.pendingWarps.add(new PendingWarp(
            playerId, originKey, resolvedTargetDim, targetKey,
            level.getGameTime() + BeaconWarpRules.WARP_TRANSIT_TICKS, xpCost, dimensionalWarp
        ));
        return true;
    }

    public void acceptMigratedBeacon(ServerLevel targetLevel, ActiveBeaconEntry entry, Set<UUID> renegaded, Set<UUID> discovered) {
        BlockPos immutablePos = entry.pos().immutable();
        Vec3 liveBase = BeaconHooks.resolveLiveBeaconWorldBase(targetLevel, immutablePos, entry.ownerGridId());
        Vec3 worldBase = liveBase != null ? liveBase : new Vec3(entry.lastWorldX(), entry.lastWorldY(), entry.lastWorldZ());
        Vec3 liveUp = BeaconHooks.resolveLiveBeaconUpVector(targetLevel, immutablePos, entry.ownerGridId());
        Vec3 up = (liveUp != null && liveUp.lengthSqr() > 1.0E-6)
            ? liveUp.normalize()
            : new Vec3(entry.lastUpX(), entry.lastUpY(), entry.lastUpZ());
        ActiveBeaconEntry updated = new ActiveBeaconEntry(
            immutablePos, entry.radius(), entry.durationTicks(), entry.effect(), entry.amplifier(),
            entry.beamColor(), entry.colorBands(), entry.optics(), entry.activatedAtTick(), entry.pyramidLevels(),
            entry.paused(), entry.ownerGridId(),
            worldBase.x, worldBase.y, worldBase.z, up.x, up.y, up.z,
            entry.visualStyle(), entry.waypointName(), entry.dimensionalUnlocked()
        );
        this.entries.put(immutablePos, updated);
        if (renegaded != null && !renegaded.isEmpty()) {
            this.renegadedByBeacon.put(immutablePos, new HashSet<>(renegaded));
        }
        if (discovered != null && !discovered.isEmpty()) {
            this.discoveredByBeacon.put(immutablePos, new HashSet<>(discovered));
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
            if (hasMovingGridBeacon) {
                this.snapshotGridPoses(level, null);
            }
            this.syncToAll(level);
        }
        if (!this.pendingWarps.isEmpty()) {
            Iterator<PendingWarp> wit = this.pendingWarps.iterator();
            while (wit.hasNext()) {
                PendingWarp warp = wit.next();
                if (now < warp.executeTick()) continue;
                wit.remove();
                ServerPlayer player = level.getServer().getPlayerList().getPlayer(warp.playerId());
                if (player == null || !player.isAlive() || player.level() != level) continue;
                ServerLevel targetLevel = findLevelByDimensionId(level, warp.targetDimensionId());
                if (targetLevel == null) continue;
                boolean crossDim = targetLevel != level;
                BeaconRegionData targetData = crossDim ? BeaconRegionData.get(targetLevel) : this;
                ActiveBeaconEntry target = targetData.entries.get(warp.targetPos());
                if (target == null || target.paused()) continue;
                boolean creative = player.getAbilities().instabuild;
                if (!creative && warp.xpCost() > 0) {
                    if (BeaconWarpRules.getSpendableXp(player) < warp.xpCost()) continue;
                    player.giveExperiencePoints(-warp.xpCost());
                }
                Vec3 destBase = targetData.resolveWorldBase(targetLevel, target);
                Vec3 destUp = targetData.resolveUpVector(targetLevel, target);
                if (!target.ownerGridId().isEmpty()) {
                    BeaconHooks.wakeStoredGrid(targetLevel, target.ownerGridId(), destBase);
                    destBase = targetData.resolveWorldBase(targetLevel, target);
                    destUp = targetData.resolveUpVector(targetLevel, target);
                }
                Vec3 landing = BeaconWarpRules.findSafeLandingPos(targetLevel, target.pos(), target.ownerGridId(), destBase, destUp);
                player.teleportTo(targetLevel, landing.x, landing.y, landing.z, player.getYRot(), player.getXRot());
                player.resetFallDistance();
                if (warp.dimensionalWarp() && crossDim) {
                    double toRiftH = Math.max(BeaconOptics.MIN_RIFT_CLEARANCE, target.optics().riftHeight());
                    BeaconWarpSurgePayload arriveSurge = new BeaconWarpSurgePayload(
                        targetLevel.dimension().location().toString(),
                        BeaconWarpSurgePayload.MODE_RIFT_ARRIVE,
                        target.pos(), target.pos(), 0xB35CFF,
                        destBase.x, destBase.y, destBase.z, destUp.x, destUp.y, destUp.z, toRiftH,
                        destBase.x, destBase.y, destBase.z, destUp.x, destUp.y, destUp.z, toRiftH
                    );
                    for (ServerPlayer viewer : targetLevel.players()) {
                        if (viewer.connection != null) {
                            PacketDistributor.sendToPlayer(viewer, arriveSurge);
                        }
                    }
                    targetLevel.playSound(null, destBase.x, destBase.y + 1.0, destBase.z,
                        SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.BLOCKS, 1.0f, 1.15f);
                }
                targetLevel.playSound(null, landing.x, landing.y, landing.z,
                    SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0f, 1.05f);
                targetLevel.playSound(null, destBase.x, destBase.y + 1.0, destBase.z,
                    SoundEvents.TRIDENT_THUNDER.value(), SoundSource.BLOCKS, 1.2f, 1.15f);
            }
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
                if (blockGone) {
                    this.renegadedByBeacon.remove(pos);
                    this.discoveredByBeacon.remove(pos);
                }
                it.remove();
                removedAny = true;
            }
        }
        if (migrations != null) {
            for (Map.Entry<ActiveBeaconEntry, ServerLevel> mig : migrations) {
                ActiveBeaconEntry entry = mig.getKey();
                Set<UUID> renegaded = this.renegadedByBeacon.remove(entry.pos());
                Set<UUID> discovered = this.discoveredByBeacon.remove(entry.pos());
                BeaconRegionData.get(mig.getValue()).acceptMigratedBeacon(mig.getValue(), entry, renegaded, discovered);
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
            if (BeaconOptics.sharesBase(pos, pyramidLevels, myGridId,
                entry.pos(), entry.pyramidLevels(), entry.ownerGridId())) continue;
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

    public Map<BlockPos, BeaconNetworkRules.SharedResult<Holder<MobEffect>>> computeNetworkShares(ServerLevel level) {
        if (!BeaconConfig.isSharedBenefitsEnabled() || this.entries.size() < 2) {
            return Map.of();
        }
        List<BeaconNetworkRules.Node<Holder<MobEffect>>> nodes = new ArrayList<>(this.entries.size());
        for (ActiveBeaconEntry entry : this.entries.values()) {
            Vec3 worldBase = resolveWorldBase(level, entry);
            int anchorColor = entry.colorAtHeight(BeaconBridgeRules.anchorHeight(entry.optics()));
            int topFunnelColor = entry.colorAtHeight(BeaconNetworkRules.topFunnelHeight(entry.pyramidLevels()));
            nodes.add(new BeaconNetworkRules.Node<>(
                entry.pos(),
                worldBase,
                entry.radius(),
                entry.pyramidLevels(),
                entry.paused(),
                entry.optics(),
                anchorColor,
                topFunnelColor,
                entry.visualStyle(),
                entry.effect(),
                BeaconRules.getEffectIndex(entry.effect())
            ));
        }
        return BeaconNetworkRules.computeSharedBenefits(
            nodes,
            BeaconConfig.isSharedBenefitsEnabled(),
            BeaconConfig.sharedLevelsPerBeacon(),
            BeaconConfig.maxSharedLevels()
        );
    }

    public SyncBeaconBeamsPayload createSyncPayload(ServerLevel level) {
        long now = level.getGameTime();
        Map<BlockPos, BeaconNetworkRules.SharedResult<Holder<MobEffect>>> shared = computeNetworkShares(level);
        List<SyncBeaconBeamsPayload.BeamEntry> beams = new ArrayList<>(this.entries.size());
        for (ActiveBeaconEntry entry : this.entries.values()) {
            long ageTicks = entry.activatedAtTick() < 0L ? BeaconBeamKinematics.ANIMATION_COMPLETE_TICKS : Math.max(0L, now - entry.activatedAtTick());
            List<SyncBeaconBeamsPayload.ColorBand> bands = entry.colorBands();
            if (bands == null || bands.isEmpty()) {
                bands = List.of(new SyncBeaconBeamsPayload.ColorBand(0, entry.beamColor()));
            }
            Vec3 worldBase = resolveWorldBase(level, entry);
            Vec3 up = resolveUpVector(level, entry);
            BeaconNetworkRules.SharedResult<Holder<MobEffect>> share = shared.get(entry.pos());
            List<SyncBeaconBeamsPayload.InheritedFunnel> inherited = share != null ? share.inheritedFunnels() : List.of();
            beams.add(new SyncBeaconBeamsPayload.BeamEntry(
                entry.pos(), entry.beamColor(), bands, entry.optics(), ageTicks, entry.pyramidLevels(), entry.radius(),
                entry.paused(), entry.ownerGridId(),
                worldBase.x, worldBase.y, worldBase.z, up.x, up.y, up.z,
                entry.visualStyle(), entry.dimensionalUnlocked(), BeaconRules.getEffectIndex(entry.effect()), inherited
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
        Map<BlockPos, BeaconNetworkRules.SharedResult<Holder<MobEffect>>> shared = computeNetworkShares(level);
        boolean dirty = false;
        Map<Holder<MobEffect>, BestEffectGrant> bestByEffect = new HashMap<>();
        for (ServerPlayer player : level.players()) {
            if (!player.isAlive()) continue;
            bestByEffect.clear();
            Vec3 playerWorld = BeaconHooks.resolvePlayerWorldPos(level, player);
            UUID uuid = player.getUUID();
            for (ActiveBeaconEntry entry : this.entries.values()) {
                if (entry.paused()) continue;
                Vec3 base = resolveWorldBase(level, entry);
                double dx = playerWorld.x - base.x;
                double dz = playerWorld.z - base.z;
                double distSq = dx * dx + dz * dz;
                double dy = playerWorld.y - base.y;
                if (distSq + dy * dy <= BeaconWarpRules.DISCOVERY_RADIUS * BeaconWarpRules.DISCOVERY_RADIUS) {
                    markDiscovered(level, entry.pos(), player, BeaconConfig.isWarpDiscoveryRequired());
                }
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
                recordBestEffect(bestByEffect, entry.effect(), entry.amplifier(), entry.durationTicks());
                BeaconNetworkRules.SharedResult<Holder<MobEffect>> share = shared.get(entry.pos());
                if (share != null && !share.sharedLevelsByEffect().isEmpty()) {
                    for (Map.Entry<Holder<MobEffect>, Integer> sharedEntry : share.sharedLevelsByEffect().entrySet()) {
                        int levels = sharedEntry.getValue();
                        if (levels > 0) {
                            recordBestEffect(bestByEffect, sharedEntry.getKey(), levels - 1, entry.durationTicks());
                        }
                    }
                }
            }
            for (Map.Entry<Holder<MobEffect>, BestEffectGrant> grant : bestByEffect.entrySet()) {
                BestEffectGrant best = grant.getValue();
                player.addEffect(new MobEffectInstance(grant.getKey(), best.durationTicks(), best.amplifier(), true, true));
            }
        }
        if (dirty) {
            this.setDirty();
        }
    }

    private static void recordBestEffect(
        Map<Holder<MobEffect>, BestEffectGrant> bestByEffect,
        Holder<MobEffect> effect,
        int amplifier,
        int durationTicks
    ) {
        BestEffectGrant prev = bestByEffect.get(effect);
        if (prev == null || amplifier > prev.amplifier()
            || (amplifier == prev.amplifier() && durationTicks > prev.durationTicks())) {
            bestByEffect.put(effect, new BestEffectGrant(amplifier, durationTicks));
        }
    }

    private record BestEffectGrant(int amplifier, int durationTicks) {
    }

    public record ActiveBeaconEntry(
        BlockPos pos,
        int radius,
        int durationTicks,
        Holder<MobEffect> effect,
        int amplifier,
        int beamColor,
        List<SyncBeaconBeamsPayload.ColorBand> colorBands,
        BeaconOptics optics,
        long activatedAtTick,
        int pyramidLevels,
        boolean paused,
        String ownerGridId,
        double lastWorldX,
        double lastWorldY,
        double lastWorldZ,
        double lastUpX,
        double lastUpY,
        double lastUpZ,
        BeaconVisualStyle visualStyle,
        String waypointName,
        boolean dimensionalUnlocked
    ) {
        public ActiveBeaconEntry {
            if (visualStyle == null) visualStyle = BeaconVisualStyle.DEFAULT;
            if (waypointName == null) waypointName = "";
        }

        public int colorAtHeight(double relHeight) {
            List<SyncBeaconBeamsPayload.ColorBand> bands = this.colorBands;
            if (bands == null || bands.isEmpty()) {
                return this.beamColor;
            }
            int result = -1;
            for (int i = 0; i < bands.size(); i++) {
                SyncBeaconBeamsPayload.ColorBand band = bands.get(i);
                if ((double) band.startRelY() <= relHeight) {
                    result = band.color();
                } else {
                    break;
                }
            }
            return result;
        }

        private static final Codec<List<Double>> VEC3_CODEC = Codec.DOUBLE.listOf();

        private record EntryExtras(BeaconVisualStyle visualStyle, String waypointName, boolean dimensionalUnlocked) {
            static final com.mojang.serialization.MapCodec<EntryExtras> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                BeaconVisualStyle.CODEC.optionalFieldOf("visual_style", BeaconVisualStyle.DEFAULT).forGetter(EntryExtras::visualStyle),
                Codec.STRING.optionalFieldOf("waypoint_name", "").forGetter(EntryExtras::waypointName),
                Codec.BOOL.optionalFieldOf("dimensional_unlocked", false).forGetter(EntryExtras::dimensionalUnlocked)
            ).apply(i, EntryExtras::new));
        }

        public static final Codec<ActiveBeaconEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BlockPos.CODEC.fieldOf("pos").forGetter(ActiveBeaconEntry::pos),
            Codec.INT.fieldOf("radius").forGetter(ActiveBeaconEntry::radius),
            Codec.INT.fieldOf("duration_ticks").forGetter(ActiveBeaconEntry::durationTicks),
            BuiltInRegistries.MOB_EFFECT.holderByNameCodec().fieldOf("effect").forGetter(ActiveBeaconEntry::effect),
            Codec.INT.fieldOf("amplifier").forGetter(ActiveBeaconEntry::amplifier),
            Codec.INT.optionalFieldOf("beam_color", -1).forGetter(ActiveBeaconEntry::beamColor),
            SyncBeaconBeamsPayload.ColorBand.CODEC.listOf().optionalFieldOf("color_bands", List.of()).forGetter(ActiveBeaconEntry::colorBands),
            BeaconOptics.CODEC.optionalFieldOf("optics", BeaconOptics.OPEN).forGetter(ActiveBeaconEntry::optics),
            Codec.LONG.optionalFieldOf("activated_at_tick", -10000L).forGetter(ActiveBeaconEntry::activatedAtTick),
            Codec.INT.optionalFieldOf("pyramid_levels", 1).forGetter(ActiveBeaconEntry::pyramidLevels),
            Codec.BOOL.optionalFieldOf("paused", false).forGetter(ActiveBeaconEntry::paused),
            Codec.STRING.optionalFieldOf("owner_grid_id", "").forGetter(ActiveBeaconEntry::ownerGridId),
            VEC3_CODEC.optionalFieldOf("last_world", List.of(0.0, 0.0, 0.0))
                .forGetter(e -> List.of(e.lastWorldX, e.lastWorldY, e.lastWorldZ)),
            VEC3_CODEC.optionalFieldOf("last_up", List.of(0.0, 1.0, 0.0))
                .forGetter(e -> List.of(e.lastUpX, e.lastUpY, e.lastUpZ)),
            EntryExtras.MAP_CODEC.forGetter(e -> new EntryExtras(e.visualStyle, e.waypointName, e.dimensionalUnlocked))
        ).apply(instance, (pos, radius, durationTicks, effect, amplifier, beamColor, colorBands, optics,
                           activatedAtTick, pyramidLevels, paused, ownerGridId, worldList, upList, extras) ->
            new ActiveBeaconEntry(
                pos, radius, durationTicks, effect, amplifier, beamColor, colorBands, optics,
                activatedAtTick, pyramidLevels, paused, ownerGridId,
                worldList.size() > 0 ? worldList.get(0) : 0.0,
                worldList.size() > 1 ? worldList.get(1) : 0.0,
                worldList.size() > 2 ? worldList.get(2) : 0.0,
                upList.size() > 0 ? upList.get(0) : 0.0,
                upList.size() > 1 ? upList.get(1) : 1.0,
                upList.size() > 2 ? upList.get(2) : 0.0,
                extras.visualStyle(), extras.waypointName(), extras.dimensionalUnlocked()
            )
        ));
    }

    private record PendingWarp(
        UUID playerId,
        BlockPos originPos,
        String targetDimensionId,
        BlockPos targetPos,
        long executeTick,
        int xpCost,
        boolean dimensionalWarp
    ) {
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
