package com.murllo.beacon.client;

import com.murllo.beacon.BeaconBeamKinematics;
import com.murllo.beacon.BeaconVisualStyle;
import com.murllo.beacon.api.BeaconHooks;
import com.murllo.beacon.network.BeaconWarpTargetsPayload;
import com.murllo.beacon.network.SyncBeaconBeamsPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ClientBeaconBeams {
    private static final double FADE_BAND_BLOCKS = 50.0;
    private static final double LAUNCH_RESYNC_TOLERANCE_SEC = 2.0;
    private static final Map<String, DimensionState> BY_DIM = new HashMap<>();
    @Nullable
    private static ResourceKey<Level> lastDimKey;
    @Nullable
    private static DimensionState lastDimState;

    // Monotonic, pause-aware client animation clock (seconds since session start).
    // Immune to multiplayer ClientboundSetTimePacket snaps and high world-age float overflow.
    private static long lastClockNanos = 0L;
    private static double animTimeSec = 0.0;

    // Currently opened beacon UI style sync & client-side Copy/Paste clipboard.
    @Nullable
    private static BlockPos openedBeaconPos;
    private static BeaconVisualStyle openedBeaconStyle = BeaconVisualStyle.DEFAULT;
    private static int openedBeaconSeq = 0;
    @Nullable
    private static BeaconVisualStyle clipboardStyle;
    @Nullable
    private static BeaconWarpTargetsPayload warpTargets;
    private static int warpTargetsSeq = 0;

    private ClientBeaconBeams() {
    }

    private static String dimKey(ClientLevel level) {
        return level.dimension().location().toString();
    }

    @Nullable
    private static DimensionState getState(ClientLevel level) {
        ResourceKey<Level> dim = level.dimension();
        if (dim == lastDimKey) {
            return lastDimState;
        }
        DimensionState state = BY_DIM.get(dim.location().toString());
        lastDimKey = dim;
        lastDimState = state;
        return state;
    }

    public static void update(String dimensionId, List<SyncBeaconBeamsPayload.BeamEntry> beams) {
        DimensionState state = BY_DIM.computeIfAbsent(dimensionId, k -> new DimensionState());
        lastDimKey = null;
        lastDimState = null;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level != null && dimKey(mc.level).equals(dimensionId) ? mc.level : null;
        List<SyncBeaconBeamsPayload.BeamEntry> previousBeams = state.syncedBeams;
        Map<BlockPos, TrackedLaunch> previousLaunches = state.launches;

        double nowAnimSec = currentAnimTimeSec();
        if (level != null) {
            Set<BlockPos> incomingPositions = new HashSet<>(beams.size());
            for (SyncBeaconBeamsPayload.BeamEntry beam : beams) {
                incomingPositions.add(beam.pos());
                if (state.dyingBeams.remove(beam.pos()) != null) {
                    state.dyingDirty = true;
                }
            }
            for (SyncBeaconBeamsPayload.BeamEntry prev : previousBeams) {
                if (incomingPositions.contains(prev.pos())) continue;
                TrackedLaunch prevLaunch = previousLaunches.get(prev.pos());
                double ageAtDeath = prevLaunch == null || Double.isInfinite(prevLaunch.startAnimSec)
                    ? Double.POSITIVE_INFINITY
                    : Math.max(0.0, (nowAnimSec - prevLaunch.startAnimSec) * 20.0);
                state.dyingBeams.put(prev.pos(), new DyingBeam(prev, nowAnimSec, ageAtDeath));
            }
            state.dyingDirty = true;
        }

        state.syncedBeams = List.copyOf(beams);
        Map<BlockPos, TrackedLaunch> nextLaunches = new HashMap<>();
        Map<BlockPos, SyncBeaconBeamsPayload.BeamEntry> nextByPos = new HashMap<>();
        Map<BlockPos, BeaconEffects> nextEffects = new HashMap<>();
        Set<BlockPos> nextPaused = new HashSet<>();

        for (SyncBeaconBeamsPayload.BeamEntry beam : state.syncedBeams) {
            BlockPos pos = beam.pos();
            nextByPos.put(pos, beam);
            if (beam.visualStyle() != null && beam.visualStyle().customized()) {
                nextEffects.put(pos, BeaconEffects.fromStyle(beam.visualStyle()));
            }
            if (beam.paused()) nextPaused.add(pos);
            if (beam.ageTicks() >= BeaconBeamKinematics.ANIMATION_COMPLETE_TICKS) {
                nextLaunches.put(pos, new TrackedLaunch(Double.NEGATIVE_INFINITY));
                continue;
            }
            TrackedLaunch prev = previousLaunches.get(pos);
            double estimatedStartSec = nowAnimSec - (double) beam.ageTicks() / 20.0;
            if (prev != null) {
                if (Double.isInfinite(prev.startAnimSec)) {
                    // Only restart an already-completed launch if the server clearly reports a fresh ignition.
                    if (beam.ageTicks() > 60L) {
                        nextLaunches.put(pos, prev);
                        continue;
                    }
                } else if (Math.abs(prev.startAnimSec - estimatedStartSec) <= LAUNCH_RESYNC_TOLERANCE_SEC) {
                    nextLaunches.put(pos, prev);
                    continue;
                }
            }
            nextLaunches.put(pos, new TrackedLaunch(estimatedStartSec));
        }

        state.launches = nextLaunches;
        state.byPos = nextByPos;
        state.resolvedEffects = nextEffects;
        state.pausedPositions = nextPaused;
    }

    public static void setOpenedBeacon(BlockPos pos, BeaconVisualStyle style) {
        openedBeaconPos = pos != null ? pos.immutable() : null;
        openedBeaconStyle = style != null ? style.validated() : BeaconVisualStyle.DEFAULT;
        openedBeaconSeq++;
    }

    @Nullable
    public static BlockPos getOpenedBeaconPos() {
        return openedBeaconPos;
    }

    public static BeaconVisualStyle getOpenedBeaconStyle() {
        return openedBeaconStyle;
    }

    public static int getOpenedBeaconSeq() {
        return openedBeaconSeq;
    }

    @Nullable
    public static BeaconVisualStyle getClipboardStyle() {
        return clipboardStyle;
    }

    public static void setClipboardStyle(@Nullable BeaconVisualStyle style) {
        clipboardStyle = style != null ? style.validated() : null;
    }

    public static void setWarpTargets(@Nullable BeaconWarpTargetsPayload payload) {
        warpTargets = payload;
        warpTargetsSeq++;
    }

    @Nullable
    public static BeaconWarpTargetsPayload getWarpTargets() {
        return warpTargets;
    }

    public static int getWarpTargetsSeq() {
        return warpTargetsSeq;
    }

    /** Immediately previews edits made in the beacon UI before the server round-trip completes. */
    public static void applyOptimisticStyle(@Nullable ClientLevel level, @Nullable BlockPos pos,
                                            BeaconVisualStyle style, boolean replayIgnition) {
        BeaconVisualStyle validated = style != null ? style.validated() : BeaconVisualStyle.DEFAULT;
        openedBeaconStyle = validated;
        if (level == null || pos == null) return;
        DimensionState state = getState(level);
        if (state == null) return;
        BlockPos key = pos.immutable();
        if (validated.customized()) {
            state.resolvedEffects.put(key, BeaconEffects.fromStyle(validated));
        } else {
            state.resolvedEffects.remove(key);
        }
        if (replayIgnition) {
            state.launches.put(key, new TrackedLaunch(currentAnimTimeSec()));
        }
    }

    public static BeaconEffects resolveEffects(ClientLevel level, SyncBeaconBeamsPayload.BeamEntry beam, BeaconEffects globalFallback) {
        DimensionState state = getState(level);
        if (state != null && !state.resolvedEffects.isEmpty()) {
            BeaconEffects custom = state.resolvedEffects.get(beam.pos());
            if (custom != null) {
                return custom;
            }
        }
        return globalFallback;
    }

    public static void clear() {
        BY_DIM.clear();
        lastDimKey = null;
        lastDimState = null;
        lastClockNanos = 0L;
        animTimeSec = 0.0;
        openedBeaconPos = null;
        openedBeaconStyle = BeaconVisualStyle.DEFAULT;
        warpTargets = null;
        BeaconCloudRenderer.clearCache();
        BeaconWarpBoltRenderer.clear();
    }

    /** Advances the monotonic per-frame animation clock (paused cleanly when the singleplayer ESC menu is open). */
    public static void advanceFrameClock(boolean paused) {
        long now = System.nanoTime();
        if (lastClockNanos != 0L && !paused) {
            double dt = (now - lastClockNanos) * 1.0e-9;
            if (dt > 0.0) {
                animTimeSec += Math.min(dt, 0.1);
            }
        }
        lastClockNanos = now;
    }

    public static double currentAnimTimeSec() {
        return animTimeSec;
    }

    public static void beginFrame(ClientLevel level) {
        DimensionState state = getState(level);
        if (state != null) state.renderedLocalThisFrame.clear();
    }

    public static void markRenderedThisFrame(ClientLevel level, BlockPos pos) {
        DimensionState state = getState(level);
        if (state != null) state.renderedLocalThisFrame.add(pos);
    }

    public static boolean wasRenderedThisFrame(ClientLevel level, BlockPos pos) {
        DimensionState state = getState(level);
        return state != null && state.renderedLocalThisFrame.contains(pos);
    }

    @Nullable
    public static SyncBeaconBeamsPayload.BeamEntry getEntry(ClientLevel level, BlockPos pos) {
        DimensionState state = getState(level);
        return state != null ? state.byPos.get(pos) : null;
    }

    public static boolean isPaused(ClientLevel level, BlockPos pos) {
        DimensionState state = getState(level);
        return state != null && state.pausedPositions.contains(pos);
    }

    public static List<SyncBeaconBeamsPayload.BeamEntry> getBeamsFor(ClientLevel level) {
        DimensionState state = getState(level);
        return state == null ? List.of() : state.syncedBeams;
    }

    public static List<DyingBeam> getDyingBeamsFor(ClientLevel level) {
        DimensionState state = getState(level);
        if (state == null || state.dyingBeams.isEmpty()) return List.of();
        double nowSec = currentAnimTimeSec();
        if (state.dyingBeams.values().removeIf(
            d -> nowSec < d.deathStartAnimSec() || (nowSec - d.deathStartAnimSec()) >= BeaconBeamKinematics.CLOUD_DISSIPATE_SECONDS
        )) {
            state.dyingDirty = true;
        }
        if (state.dyingBeams.isEmpty()) {
            state.dyingSnapshot = List.of();
            state.dyingDirty = false;
            return List.of();
        }
        if (state.dyingDirty) {
            state.dyingSnapshot = List.copyOf(state.dyingBeams.values());
            state.dyingDirty = false;
        }
        return state.dyingSnapshot;
    }

    public static BeaconHooks.ClientBeaconTransform resolveTransform(
        ClientLevel level,
        BlockPos pos,
        @Nullable SyncBeaconBeamsPayload.BeamEntry entry,
        float partialTicks
    ) {
        String gridId = entry != null ? entry.ownerGridId() : BeaconHooks.getOwnerGridId(level, pos);
        Vec3 fallbackBase = entry != null
            ? entry.fallbackWorldBase()
            : new Vec3(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        Vec3 fallbackUp = entry != null
            ? entry.fallbackUpVector()
            : new Vec3(0.0, 1.0, 0.0);
        return BeaconHooks.resolveClientTransform(level, pos, gridId, fallbackBase, fallbackUp, partialTicks);
    }

    public static float getVisibilityAlpha(ClientLevel level, BlockPos pos, double horizDist, double vanillaViewDist) {
        int radius = 0;
        DimensionState state = getState(level);
        if (state != null) {
            SyncBeaconBeamsPayload.BeamEntry active = state.byPos.get(pos);
            if (active != null) {
                radius = active.radius();
            } else {
                DyingBeam dying = state.dyingBeams.get(pos);
                if (dying != null) radius = dying.entry().radius();
            }
        }
        return getVisibilityAlpha(horizDist, vanillaViewDist, radius);
    }

    public static float getVisibilityAlpha(double horizDist, double vanillaViewDist, int radius) {
        BeaconClientConfig.LaserVisibility mode = BeaconClientConfig.get().laserVisibility;
        if (mode == BeaconClientConfig.LaserVisibility.ALWAYS) return 1.0f;
        double safeVanillaDist = Math.max(1.0, vanillaViewDist);
        double fadeEnd = mode == BeaconClientConfig.LaserVisibility.VANILLA
            ? safeVanillaDist
            : Math.max((double) radius + FADE_BAND_BLOCKS, safeVanillaDist);
        double fadeStart = Math.max(0.0, fadeEnd - FADE_BAND_BLOCKS);
        if (horizDist <= fadeStart) return 1.0f;
        if (horizDist >= fadeEnd) return 0.0f;
        double u = (fadeEnd - horizDist) / (fadeEnd - fadeStart);
        return (float) (u * u * (3.0 - 2.0 * u));
    }

    public static double getElapsedTicks(ClientLevel level, BlockPos pos, float partialTicks) {
        DimensionState state = getState(level);
        if (state == null) return Double.POSITIVE_INFINITY;
        TrackedLaunch launch = state.launches.get(pos);
        if (launch == null || Double.isInfinite(launch.startAnimSec)) return Double.POSITIVE_INFINITY;
        double elapsedTicks = (animTimeSec - launch.startAnimSec) * 20.0;
        if (elapsedTicks >= (double) BeaconBeamKinematics.ANIMATION_COMPLETE_TICKS) {
            launch.startAnimSec = Double.NEGATIVE_INFINITY;
            return Double.POSITIVE_INFINITY;
        }
        return Math.max(0.0, elapsedTicks);
    }

    public static double getCurrentBeamHeight(ClientLevel level, BlockPos pos, float partialTicks) {
        double elapsedTicks = getElapsedTicks(level, pos, partialTicks);
        if (Double.isInfinite(elapsedTicks)) return Double.POSITIVE_INFINITY;
        return BeaconBeamKinematics.heightAtTicks(elapsedTicks);
    }

    private static final class DimensionState {
        List<SyncBeaconBeamsPayload.BeamEntry> syncedBeams = List.of();
        Map<BlockPos, SyncBeaconBeamsPayload.BeamEntry> byPos = new HashMap<>();
        Map<BlockPos, BeaconEffects> resolvedEffects = new HashMap<>();
        Map<BlockPos, TrackedLaunch> launches = new HashMap<>();
        Set<BlockPos> pausedPositions = new HashSet<>();
        final Map<BlockPos, DyingBeam> dyingBeams = new HashMap<>();
        List<DyingBeam> dyingSnapshot = List.of();
        boolean dyingDirty = false;
        final Set<BlockPos> renderedLocalThisFrame = new HashSet<>();
    }

    private static final class TrackedLaunch {
        double startAnimSec;

        private TrackedLaunch(double startAnimSec) {
            this.startAnimSec = startAnimSec;
        }
    }

    public record DyingBeam(SyncBeaconBeamsPayload.BeamEntry entry, double deathStartAnimSec, double ageAtDeathTicks) {
    }
}
