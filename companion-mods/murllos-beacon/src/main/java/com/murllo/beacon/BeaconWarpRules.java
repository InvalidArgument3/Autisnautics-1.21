package com.murllo.beacon;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Shared distance-based XP cost math, exact vanilla spendable-XP calculation,
 * and safe landing spot search for connected-beacon waypoint teleportation.
 */
public final class BeaconWarpRules {
    public static final int WARP_TRANSIT_TICKS = 11; // ~0.55s electric launch before arrival strike
    public static final double DISCOVERY_RADIUS = 24.0;
    public static final int MAX_NAME_LENGTH = 28;
    public static final int MIN_DIMENSIONAL_CLEARANCE = BeaconOptics.MIN_RIFT_CLEARANCE;
    public static final int INTERDIMENSIONAL_XP_COST = 250;

    private static final int[][] LANDING_OFFSETS = {
        {1, 0}, {-1, 0}, {0, 1}, {0, -1},
        {1, 1}, {-1, 1}, {1, -1}, {-1, -1},
        {2, 0}, {-2, 0}, {0, 2}, {0, -2},
        {2, 1}, {-2, 1}, {2, -1}, {-2, -1},
        {1, 2}, {-1, 2}, {1, -2}, {-1, -2}
    };

    private BeaconWarpRules() {
    }

    /**
     * Sub-linear distance XP cost:
     * ~14 XP @ 50m, ~33 XP @ 200m, ~103 XP @ 1,000m, ~350 XP @ 5,000m, ~819 XP @ 15,000m.
     */
    public static int xpCostForDistance(double distanceBlocks) {
        if (!Double.isFinite(distanceBlocks) || distanceBlocks <= 0.0) {
            return 5;
        }
        double clamped = Math.min(distanceBlocks, BeaconBridgeRules.DEFAULT_MAX_RANGE * 2.0);
        return Math.max(5, (int) Math.round(5.0 + 0.45 * Math.pow(clamped, 0.78)));
    }

    /** XP cost for Dimensional Rift warps (fixed cost across dimensions; distance + surcharge within same dimension). */
    public static int xpCostForRiftWarp(boolean crossDimension, double sameDimensionDistance) {
        if (crossDimension) {
            return INTERDIMENSIONAL_XP_COST;
        }
        return Math.max(50, xpCostForDistance(sameDimensionDistance) + 35);
    }

    /** Formats a dimension ResourceLocation string into a short readable display label. */
    public static String formatDimensionName(String dimensionId) {
        if (dimensionId == null || dimensionId.isEmpty()) return "Unknown";
        return switch (dimensionId) {
            case "minecraft:overworld" -> "Overworld";
            case "minecraft:the_nether" -> "The Nether";
            case "minecraft:the_end" -> "The End";
            default -> {
                int colon = dimensionId.indexOf(':');
                String path = colon >= 0 ? dimensionId.substring(colon + 1) : dimensionId;
                String[] parts = path.split("[_/-]+");
                StringBuilder sb = new StringBuilder();
                for (String part : parts) {
                    if (part.isEmpty()) continue;
                    if (!sb.isEmpty()) sb.append(' ');
                    sb.append(Character.toUpperCase(part.charAt(0)));
                    if (part.length() > 1) sb.append(part.substring(1));
                }
                yield sb.isEmpty() ? dimensionId : sb.toString();
            }
        };
    }

    /** Exact spendable XP points from vanilla level + progress bar (avoids stale {@code totalExperience} score). */
    public static int getSpendableXp(Player player) {
        int level = Math.max(0, player.experienceLevel);
        int base = xpForLevel(level);
        int progress = Math.round(Math.clamp(player.experienceProgress, 0.0f, 1.0f) * player.getXpNeededForNextLevel());
        return Math.max(0, base + progress);
    }

    public static int xpForLevel(int level) {
        if (level <= 0) return 0;
        if (level <= 16) return level * level + 6 * level;
        if (level <= 31) return (int) Math.round(2.5 * level * level - 40.5 * level + 360.0);
        return (int) Math.round(4.5 * level * level - 162.5 * level + 2220.0);
    }

    public static String sanitizeName(String raw) {
        if (raw == null) return "";
        String trimmed = raw.trim().replaceAll("[\\r\\n\\t]", " ");
        if (trimmed.length() > MAX_NAME_LENGTH) {
            trimmed = trimmed.substring(0, MAX_NAME_LENGTH).trim();
        }
        return trimmed;
    }

    public static String displayName(String raw, BlockPos pos) {
        String clean = sanitizeName(raw);
        if (!clean.isEmpty()) {
            return clean;
        }
        return "Beacon (" + pos.getX() + ", " + pos.getY() + ", " + pos.getZ() + ")";
    }

    /** Finds a clear, solid standing spot next to or atop a beacon (handling moving Sable grids cleanly). */
    public static Vec3 findSafeLandingPos(ServerLevel level, BlockPos beaconPos, String ownerGridId, Vec3 worldBase, Vec3 up) {
        if (ownerGridId != null && !ownerGridId.isEmpty()) {
            // Ensure the world chunk holding the Sable ship is loaded, then land safely above the beacon.
            level.getChunk(BlockPos.containing(worldBase));
            return worldBase.add(up.scale(1.15));
        }
        level.getChunk(beaconPos);
        BlockPos.MutableBlockPos feet = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos head = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos floor = new BlockPos.MutableBlockPos();

        // Check ring around beacon at y, y+1, y-1 for a safe solid floor with 2 blocks of headroom.
        int[] dyOrder = {0, 1, -1};
        for (int dy : dyOrder) {
            for (int[] off : LANDING_OFFSETS) {
                int x = beaconPos.getX() + off[0];
                int y = beaconPos.getY() + dy;
                int z = beaconPos.getZ() + off[1];
                feet.set(x, y, z);
                head.set(x, y + 1, z);
                floor.set(x, y - 1, z);
                if (isSafeSpot(level, floor, feet, head)) {
                    return new Vec3(x + 0.5, y, z + 0.5);
                }
            }
        }
        // Fallback: right on top of the beacon if unobstructed.
        feet.set(beaconPos.getX(), beaconPos.getY() + 1, beaconPos.getZ());
        head.set(beaconPos.getX(), beaconPos.getY() + 2, beaconPos.getZ());
        if (isPassable(level, feet) && isPassable(level, head)) {
            return new Vec3(beaconPos.getX() + 0.5, beaconPos.getY() + 1.05, beaconPos.getZ() + 0.5);
        }
        return new Vec3(beaconPos.getX() + 0.5, beaconPos.getY() + 1.15, beaconPos.getZ() + 0.5);
    }

    private static boolean isSafeSpot(ServerLevel level, BlockPos floor, BlockPos feet, BlockPos head) {
        BlockState floorState = level.getBlockState(floor);
        if (floorState.getCollisionShape(level, floor).isEmpty() || !floorState.getFluidState().isEmpty()) {
            return false;
        }
        return isPassable(level, feet) && isPassable(level, head);
    }

    private static boolean isPassable(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getCollisionShape(level, pos).isEmpty() && state.getFluidState().isEmpty();
    }
}
