package dev.wyseman.murllosbeaconsable;

import com.murllo.beacon.api.BeaconHooks;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.plot.LevelPlot;
import dev.ryanhcode.sable.sublevel.storage.HoldingSubLevel;
import dev.ryanhcode.sable.sublevel.storage.holding.SubLevelHoldingChunkMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BeaconBeamBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public final class SableBeaconAdapter implements BeaconHooks.GridAdapter {
    private static final ThreadLocal<SubLevel> UNLOADING_SUBLEVEL = new ThreadLocal<>();

    static void withUnloadingSubLevel(SubLevel subLevel, Runnable action) {
        SubLevel prev = UNLOADING_SUBLEVEL.get();
        UNLOADING_SUBLEVEL.set(subLevel);
        try {
            action.run();
        } finally {
            if (prev == null) {
                UNLOADING_SUBLEVEL.remove();
            } else {
                UNLOADING_SUBLEVEL.set(prev);
            }
        }
    }

    @Nullable
    private static SubLevel findSubLevel(Level level, BlockPos beaconPos, @Nullable String ownerGridId) {
        SubLevel unloading = UNLOADING_SUBLEVEL.get();
        if (unloading != null && ownerGridId != null && !ownerGridId.isEmpty()
            && unloading.getUniqueId() != null && ownerGridId.equals(unloading.getUniqueId().toString())) {
            return unloading;
        }
        SubLevel containing = Sable.HELPER.getContaining(level, beaconPos);
        if (containing != null) {
            return containing;
        }
        if (ownerGridId != null && !ownerGridId.isEmpty()) {
            UUID uuid = parseUuid(ownerGridId);
            if (uuid != null) {
                SubLevelContainer container = SubLevelContainer.getContainer(level);
                if (container != null) {
                    return container.getSubLevel(uuid);
                }
            }
        }
        return null;
    }

    @Nullable
    private static Pose3dc findLiveOrHoldingPose(Level level, BlockPos beaconPos, @Nullable String ownerGridId) {
        SubLevel sub = findSubLevel(level, beaconPos, ownerGridId);
        if (sub != null) {
            return sub.logicalPose();
        }
        if (level instanceof ServerLevel serverLevel && ownerGridId != null && !ownerGridId.isEmpty()) {
            UUID uuid = parseUuid(ownerGridId);
            if (uuid != null) {
                ServerSubLevelContainer container = SubLevelContainer.getContainer(serverLevel);
                SubLevelHoldingChunkMap holdingMap = container != null ? container.getHoldingChunkMap() : null;
                HoldingSubLevel holding = holdingMap != null ? holdingMap.getHoldingSubLevel(uuid) : null;
                if (holding != null && holding.data() != null) {
                    return holding.data().pose();
                }
            }
        }
        return null;
    }

    @Nullable
    private static UUID parseUuid(String raw) {
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    @Nullable
    private static LevelChunk getPlotChunk(SubLevel subLevel, BlockPos beaconPos) {
        LevelPlot plot = subLevel.getPlot();
        if (plot == null) {
            return null;
        }
        ChunkPos globalChunk = new ChunkPos(beaconPos);
        if (!plot.contains(globalChunk)) {
            return null;
        }
        ChunkPos localChunk = plot.toLocal(globalChunk);
        return plot.getChunk(localChunk);
    }

    private static int computePlotMaxY(Level level, SubLevel subLevel, BlockPos beaconPos, @Nullable LevelChunk plotChunk) {
        int maxY = beaconPos.getY();
        if (plotChunk != null) {
            int hmY = plotChunk.getHeight(Heightmap.Types.WORLD_SURFACE, beaconPos.getX() & 15, beaconPos.getZ() & 15);
            if (hmY > maxY) {
                maxY = hmY;
            }
            int highestIdx = plotChunk.getHighestFilledSectionIndex();
            if (highestIdx >= 0) {
                int sectionTop = plotChunk.getSectionYFromSectionIndex(highestIdx) * 16 + 15;
                if (sectionTop > maxY) {
                    maxY = sectionTop;
                }
            }
        }
        LevelPlot plot = subLevel.getPlot();
        if (plot != null) {
            BoundingBox3ic bounds = plot.getBoundingBox();
            if (bounds != null && bounds.maxY() > maxY) {
                maxY = bounds.maxY();
            }
        }
        return Math.min(maxY, level.getMaxBuildHeight() - 1);
    }

    @Override
    @Nullable
    public String getOwnerGridId(Level level, BlockPos beaconPos) {
        SubLevel sub = Sable.HELPER.getContaining(level, beaconPos);
        if (sub == null || sub.getUniqueId() == null) {
            return null;
        }
        return sub.getUniqueId().toString();
    }

    @Override
    @Nullable
    public Vec3 resolveBeaconWorldBase(Level level, BlockPos beaconPos, String ownerGridId) {
        Pose3dc pose = findLiveOrHoldingPose(level, beaconPos, ownerGridId);
        if (pose == null) {
            return null;
        }
        return pose.transformPosition(new Vec3(beaconPos.getX() + 0.5, beaconPos.getY(), beaconPos.getZ() + 0.5));
    }

    @Override
    @Nullable
    public Vec3 resolveBeaconUpVector(Level level, BlockPos beaconPos, String ownerGridId) {
        Pose3dc pose = findLiveOrHoldingPose(level, beaconPos, ownerGridId);
        if (pose == null) {
            return null;
        }
        Vec3 up = pose.transformNormal(new Vec3(0.0, 1.0, 0.0));
        return up.lengthSqr() > 1.0E-6 ? up.normalize() : new Vec3(0.0, 1.0, 0.0);
    }

    @Override
    public void wakeStoredGrid(ServerLevel level, String ownerGridId, Vec3 worldBase) {
        if (ownerGridId == null || ownerGridId.isEmpty() || worldBase == null) {
            return;
        }
        // Force the world chunk where the ship rests to load so Sable restores its holding sublevel.
        level.getChunk(SectionPos.blockToSectionCoord(worldBase.x), SectionPos.blockToSectionCoord(worldBase.z));
        UUID uuid = parseUuid(ownerGridId);
        if (uuid == null) {
            return;
        }
        ServerSubLevelContainer container = SubLevelContainer.getContainer(level);
        if (container == null || container.getSubLevel(uuid) != null) {
            return;
        }
        SubLevelHoldingChunkMap holdingMap = container.getHoldingChunkMap();
        if (holdingMap == null) {
            return;
        }
        holdingMap.processChanges();
        HoldingSubLevel holding = holdingMap.getHoldingSubLevel(uuid);
        if (holding != null) {
            holdingMap.loadHoldingSubLevel(holding);
        }
    }

    @Override
    @Nullable
    public Vec3 resolvePlayerWorldPos(Level level, Player player) {
        return Sable.HELPER.projectOutOfSubLevel(level, player.position());
    }

    @Override
    @Nullable
    public Boolean hasGridLocalClearSky(Level level, BlockPos beaconPos) {
        SubLevel sub = Sable.HELPER.getContaining(level, beaconPos);
        if (sub == null) {
            return null;
        }
        // Check strictly within this Sable plot's own column; never inspect world terrain/ceilings outside the grid.
        LevelChunk plotChunk = getPlotChunk(sub, beaconPos);
        int maxY = computePlotMaxY(level, sub, beaconPos, plotChunk);
        int x = beaconPos.getX();
        int z = beaconPos.getZ();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int cy = beaconPos.getY() + 1; cy <= maxY; cy++) {
            cursor.set(x, cy, z);
            BlockState state = plotChunk != null ? plotChunk.getBlockState(cursor) : level.getBlockState(cursor);
            if (state.isAir()
                || state.getBlock() instanceof BeaconBeamBlock
                || state.getBeaconColorMultiplier(level, cursor, beaconPos) != null
                || state.getLightBlock(level, cursor) < 15
                || state.is(Blocks.TINTED_GLASS)
                || state.is(Blocks.BEDROCK)) {
                continue;
            }
            return Boolean.FALSE;
        }
        return Boolean.TRUE;
    }

    @Override
    @Nullable
    public Integer getMaxBeamScanY(Level level, BlockPos beaconPos) {
        SubLevel sub = Sable.HELPER.getContaining(level, beaconPos);
        if (sub == null) {
            return null;
        }
        LevelChunk plotChunk = getPlotChunk(sub, beaconPos);
        return computePlotMaxY(level, sub, beaconPos, plotChunk);
    }

    @Override
    @Nullable
    public BeaconHooks.ValidationResult validateStoredBeacon(ServerLevel level, BlockPos beaconPos, String ownerGridId) {
        if (ownerGridId == null || ownerGridId.isEmpty()) {
            return null;
        }
        UUID uuid = parseUuid(ownerGridId);
        if (uuid == null) {
            return null;
        }
        SubLevelContainer container = SubLevelContainer.getContainer(level);
        SubLevel sub = container != null ? container.getSubLevel(uuid) : null;
        if (sub != null) {
            LevelChunk plotChunk = getPlotChunk(sub, beaconPos);
            if (plotChunk == null) {
                return BeaconHooks.ValidationResult.KEEP_UNLOADED;
            }
            return BeaconHooks.ValidationResult.DEFAULT;
        }
        // Check if this Sable grid migrated to another dimension (e.g. via Immersive Portals).
        MinecraftServer server = level.getServer();
        for (ServerLevel other : server.getAllLevels()) {
            if (other == level) continue;
            SubLevelContainer otherContainer = SubLevelContainer.getContainer(other);
            if (otherContainer != null && otherContainer.getSubLevel(uuid) != null) {
                return BeaconHooks.ValidationResult.migrate(other);
            }
        }
        if (MurllosBeaconSableCompatMod.wasPermanentlyRemoved(uuid)) {
            return BeaconHooks.ValidationResult.PRUNE;
        }
        return BeaconHooks.ValidationResult.KEEP_UNLOADED;
    }

    @Override
    @Nullable
    public BeaconHooks.ClientBeaconTransform resolveClientTransform(
        Level level,
        BlockPos beaconPos,
        String ownerGridId,
        Vec3 fallbackWorldBase,
        Vec3 fallbackUp,
        float partialTick
    ) {
        SubLevel sub = findSubLevel(level, beaconPos, ownerGridId);
        if (sub == null) {
            if (ownerGridId != null && !ownerGridId.isEmpty()) {
                return new BeaconHooks.ClientBeaconTransform(fallbackWorldBase, fallbackUp, true);
            }
            return null;
        }
        Pose3dc pose = level.isClientSide
            ? ClientSablePoseHelper.getInterpolatedPose(sub, partialTick)
            : sub.logicalPose();
        Vec3 worldBase = pose.transformPosition(new Vec3(beaconPos.getX() + 0.5, beaconPos.getY(), beaconPos.getZ() + 0.5));
        Vec3 up = pose.transformNormal(new Vec3(0.0, 1.0, 0.0));
        if (up.lengthSqr() > 1.0E-6) {
            up = up.normalize();
        } else {
            up = new Vec3(0.0, 1.0, 0.0);
        }
        return new BeaconHooks.ClientBeaconTransform(worldBase, up, true);
    }
}
