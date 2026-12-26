package dev.autis.shipcost;

import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.joml.Vector3d;

/**
 * Counts a ship's blocks that sit against something solid, or in liquid. Big ships are subsampled
 * and scaled up. Only looks at chunks that are already loaded.
 *
 * @param touching     blocks against terrain or another ship
 * @param againstShips the part of {@code touching} that is against another ship
 */
record TouchScan(int blocks, int touching, int againstShips, int inLiquid, int shipsTouched) {
    private static final int MAX_SAMPLED_BLOCKS = 2048;
    /** Half a block plus a small gap, so a resting block still reaches the block next to it. */
    private static final double REACH = 0.75;

    static TouchScan of(ServerSubLevel ship, ServerSubLevelContainer container) {
        int[] count = new int[1];
        for (PlotChunkHolder holder : ship.getPlot().getLoadedChunks()) {
            for (LevelChunkSection section : holder.getChunk().getSections()) {
                if (!section.hasOnlyAir()) {
                    section.getStates().count((state, n) -> {
                        if (!state.isAir()) count[0] += n;
                    });
                }
            }
        }

        List<ServerSubLevel> neighbours = new ArrayList<>();
        for (ServerSubLevel other : container.getAllSubLevels()) {
            if (other != ship && !other.isRemoved() && other.boundingBox().intersects(ship.boundingBox())) {
                neighbours.add(other);
            }
        }

        // Odd, so steps never line up with the 16-wide rows and layers of a section.
        int stride = Math.ceilDiv(count[0], MAX_SAMPLED_BLOCKS) | 1;
        Probe probe = new Probe(container.getLevel(), neighbours);
        int sampled = 0;
        int touching = 0;
        int againstShips = 0;
        int inLiquid = 0;
        int offset = 0;
        Vector3d centre = new Vector3d();
        for (PlotChunkHolder holder : ship.getPlot().getLoadedChunks()) {
            LevelChunk chunk = holder.getChunk();
            ChunkPos chunkPos = chunk.getPos();
            LevelChunkSection[] sections = chunk.getSections();
            for (int s = 0; s < sections.length; s++) {
                if (sections[s].hasOnlyAir()) continue;
                int minY = chunk.getSectionYFromSectionIndex(s) << 4;
                int i = offset++ % stride;
                for (; i < 4096; i += stride) {
                    int x = i & 15;
                    int z = i >> 4 & 15;
                    int y = i >> 8;
                    if (sections[s].getBlockState(x, y, z).isAir()) continue;
                    sampled++;
                    centre.set(chunkPos.getMinBlockX() + x + 0.5, minY + y + 0.5, chunkPos.getMinBlockZ() + z + 0.5);
                    ship.logicalPose().transformPosition(centre);
                    if (probe.liquidAt(centre)) inLiquid++;
                    probe.lookBeside(centre);
                    if (probe.besideTerrain || probe.besideShip) touching++;
                    if (probe.besideShip) againstShips++;
                }
            }
        }
        double scale = sampled == 0 ? 0 : (double) count[0] / sampled;
        return new TouchScan(count[0], (int) Math.round(touching * scale),
                (int) Math.round(againstShips * scale), (int) Math.round(inLiquid * scale), probe.shipsHit());
    }

    private static final class Probe {
        private final ServerLevel level;
        private final List<ServerSubLevel> neighbours;
        private final boolean[] hit;
        private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        private final Vector3d local = new Vector3d();
        private final Vector3d point = new Vector3d();
        boolean besideTerrain;
        boolean besideShip;
        private LevelChunk cached;
        private long cachedKey = Long.MIN_VALUE;

        Probe(ServerLevel level, List<ServerSubLevel> neighbours) {
            this.level = level;
            this.neighbours = neighbours;
            this.hit = new boolean[neighbours.size()];
        }

        boolean liquidAt(Vector3d p) {
            BlockState state = terrain(p);
            return state != null && !state.getFluidState().isEmpty();
        }

        void lookBeside(Vector3d p) {
            besideTerrain = false;
            besideShip = false;
            for (int axis = 0; axis < 3; axis++) {
                for (int sign = -1; sign <= 1; sign += 2) {
                    point.set(p).setComponent(axis, p.get(axis) + sign * REACH);
                    BlockState state = terrain(point);
                    besideTerrain |= state != null && state.blocksMotion();
                    for (int n = 0; n < hit.length; n++) {
                        if (solidInShip(neighbours.get(n), point)) {
                            hit[n] = true;
                            besideShip = true;
                        }
                    }
                }
            }
        }

        private BlockState terrain(Vector3d p) {
            pos.set(p.x, p.y, p.z);
            long key = ChunkPos.asLong(pos);
            if (key != cachedKey) {
                cachedKey = key;
                cached = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
            }
            return cached == null ? null : cached.getBlockState(pos);
        }

        private boolean solidInShip(ServerSubLevel ship, Vector3d p) {
            ship.logicalPose().transformPositionInverse(local.set(p));
            pos.set(local.x, local.y, local.z);
            ChunkPos chunkPos = new ChunkPos(pos);
            if (!ship.getPlot().contains(chunkPos)) return false;
            LevelChunk chunk = ship.getPlot().getChunk(ship.getPlot().toLocal(chunkPos));
            return chunk != null && chunk.getBlockState(pos).blocksMotion();
        }

        int shipsHit() {
            int n = 0;
            for (boolean b : hit) if (b) n++;
            return n;
        }
    }
}
