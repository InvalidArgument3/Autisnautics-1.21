package com.murllo.beacon.client;

import com.murllo.beacon.BeaconBeamKinematics;
import com.murllo.beacon.api.BeaconHooks;
import com.murllo.beacon.network.SyncBeaconBeamsPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ClientBeaconBeams {
    private static final double FADE_BAND_BLOCKS = 50.0;
    private static final Map<String, DimensionState> BY_DIM = new HashMap<>();

    private ClientBeaconBeams() {
    }

    private static String dimKey(ClientLevel level) {
        return level.dimension().location().toString();
    }

    public static void update(String dimensionId, List<SyncBeaconBeamsPayload.BeamEntry> beams) {
        DimensionState state = BY_DIM.computeIfAbsent(dimensionId, k -> new DimensionState());
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level != null && dimKey(mc.level).equals(dimensionId) ? mc.level : null;
        List<SyncBeaconBeamsPayload.BeamEntry> previousBeams = state.syncedBeams;
        Map<BlockPos, TrackedLaunch> previousLaunches = state.launches;

        if (level != null) {
            Set<BlockPos> incomingPositions = new HashSet<>(beams.size());
            for (SyncBeaconBeamsPayload.BeamEntry beam : beams) {
                incomingPositions.add(beam.pos());
                state.dyingBeams.remove(beam.pos());
            }
            long now = level.getGameTime();
            for (SyncBeaconBeamsPayload.BeamEntry prev : previousBeams) {
                if (incomingPositions.contains(prev.pos())) continue;
                TrackedLaunch prevLaunch = previousLaunches.get(prev.pos());
                double ageAtDeath = prevLaunch == null || prevLaunch.startTick == Long.MIN_VALUE
                    ? Double.POSITIVE_INFINITY
                    : (!prevLaunch.resolved
                        ? Math.max(0.0, prevLaunch.initialAgeTicks)
                        : Math.max(0.0, now - prevLaunch.startTick));
                state.dyingBeams.put(prev.pos(), new DyingBeam(prev, now, ageAtDeath));
            }
        }

        state.syncedBeams = List.copyOf(beams);
        Map<BlockPos, TrackedLaunch> nextLaunches = new HashMap<>();
        Map<BlockPos, SyncBeaconBeamsPayload.BeamEntry> nextByPos = new HashMap<>();
        Set<BlockPos> nextPaused = new HashSet<>();

        for (SyncBeaconBeamsPayload.BeamEntry beam : state.syncedBeams) {
            BlockPos pos = beam.pos();
            nextByPos.put(pos, beam);
            if (beam.paused()) nextPaused.add(pos);
            if (beam.ageTicks() >= BeaconBeamKinematics.ANIMATION_COMPLETE_TICKS) {
                nextLaunches.put(pos, new TrackedLaunch(Long.MIN_VALUE, beam.ageTicks(), true));
                continue;
            }
            TrackedLaunch prev = previousLaunches.get(pos);
            if (level != null) {
                long estimatedStart = level.getGameTime() - beam.ageTicks();
                if (prev != null && prev.resolved && prev.startTick != Long.MIN_VALUE
                    && Math.abs(prev.startTick - estimatedStart) <= 10L) {
                    nextLaunches.put(pos, prev);
                    continue;
                }
                nextLaunches.put(pos, new TrackedLaunch(estimatedStart, beam.ageTicks(), true));
            } else {
                nextLaunches.put(pos, new TrackedLaunch(0L, beam.ageTicks(), false));
            }
        }

        state.launches = nextLaunches;
        state.byPos = nextByPos;
        state.pausedPositions = nextPaused;
    }

    public static void clear() {
        BY_DIM.clear();
        BeaconCloudRenderer.clearCache();
    }

    public static void beginFrame(ClientLevel level) {
        DimensionState state = BY_DIM.get(dimKey(level));
        if (state != null) state.renderedLocalThisFrame.clear();
    }

    public static void markRenderedThisFrame(ClientLevel level, BlockPos pos) {
        DimensionState state = BY_DIM.get(dimKey(level));
        if (state != null) state.renderedLocalThisFrame.add(pos);
    }

    public static boolean wasRenderedThisFrame(ClientLevel level, BlockPos pos) {
        DimensionState state = BY_DIM.get(dimKey(level));
        return state != null && state.renderedLocalThisFrame.contains(pos);
    }

    @Nullable
    public static SyncBeaconBeamsPayload.BeamEntry getEntry(ClientLevel level, BlockPos pos) {
        DimensionState state = BY_DIM.get(dimKey(level));
        return state != null ? state.byPos.get(pos) : null;
    }

    public static boolean isPaused(ClientLevel level, BlockPos pos) {
        DimensionState state = BY_DIM.get(dimKey(level));
        return state != null && state.pausedPositions.contains(pos);
    }

    public static List<SyncBeaconBeamsPayload.BeamEntry> getBeamsFor(ClientLevel level) {
        DimensionState state = BY_DIM.get(dimKey(level));
        return state == null ? List.of() : state.syncedBeams;
    }

    public static List<DyingBeam> getDyingBeamsFor(ClientLevel level) {
        DimensionState state = BY_DIM.get(dimKey(level));
        if (state == null || state.dyingBeams.isEmpty()) return List.of();
        long now = level.getGameTime();
        state.dyingBeams.values().removeIf(
            d -> now < d.deathStartTick() || now - d.deathStartTick() >= BeaconBeamKinematics.CLOUD_DISSIPATE_TICKS
        );
        return state.dyingBeams.isEmpty() ? List.of() : List.copyOf(state.dyingBeams.values());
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
        DimensionState state = BY_DIM.get(dimKey(level));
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
        DimensionState state = BY_DIM.get(dimKey(level));
        if (state == null) return Double.POSITIVE_INFINITY;
        TrackedLaunch launch = state.launches.get(pos);
        if (launch == null) return Double.POSITIVE_INFINITY;
        if (!launch.resolved) {
            launch.startTick = level.getGameTime() - launch.initialAgeTicks;
            launch.resolved = true;
        }
        if (launch.startTick == Long.MIN_VALUE) return Double.POSITIVE_INFINITY;
        double elapsedTicks = (float) (level.getGameTime() - launch.startTick) + partialTicks;
        if (elapsedTicks >= (double) BeaconBeamKinematics.ANIMATION_COMPLETE_TICKS) {
            launch.startTick = Long.MIN_VALUE;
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
        Map<BlockPos, TrackedLaunch> launches = new HashMap<>();
        Set<BlockPos> pausedPositions = new HashSet<>();
        final Map<BlockPos, DyingBeam> dyingBeams = new HashMap<>();
        final Set<BlockPos> renderedLocalThisFrame = new HashSet<>();
    }

    private static final class TrackedLaunch {
        long startTick;
        final long initialAgeTicks;
        boolean resolved;

        private TrackedLaunch(long startTick, long initialAgeTicks, boolean resolved) {
            this.startTick = startTick;
            this.initialAgeTicks = initialAgeTicks;
            this.resolved = resolved;
        }
    }

    public record DyingBeam(SyncBeaconBeamsPayload.BeamEntry entry, long deathStartTick, double ageAtDeathTicks) {
    }
}
