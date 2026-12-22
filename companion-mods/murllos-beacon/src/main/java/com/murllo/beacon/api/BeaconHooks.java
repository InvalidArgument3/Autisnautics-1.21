package com.murllo.beacon.api;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Extension hooks so companion mods (such as Sable grid compatibility) can resolve
 * moving grid-local beacons without coupling murllos_beacon to optional dependencies.
 */
public final class BeaconHooks {
    private static final List<GridAdapter> ADAPTERS = new CopyOnWriteArrayList<>();

    private BeaconHooks() {
    }

    public static void registerAdapter(GridAdapter adapter) {
        if (adapter != null && !ADAPTERS.contains(adapter)) {
            ADAPTERS.add(adapter);
        }
    }

    public static String getOwnerGridId(Level level, BlockPos beaconPos) {
        for (GridAdapter adapter : ADAPTERS) {
            String id = adapter.getOwnerGridId(level, beaconPos);
            if (id != null && !id.isEmpty()) {
                return id;
            }
        }
        return "";
    }

    public static Vec3 resolveBeaconWorldBase(Level level, BlockPos beaconPos, String ownerGridId) {
        for (GridAdapter adapter : ADAPTERS) {
            Vec3 resolved = adapter.resolveBeaconWorldBase(level, beaconPos, ownerGridId);
            if (resolved != null) {
                return resolved;
            }
        }
        return new Vec3(beaconPos.getX() + 0.5, beaconPos.getY(), beaconPos.getZ() + 0.5);
    }

    public static Vec3 resolveBeaconUpVector(Level level, BlockPos beaconPos, String ownerGridId) {
        for (GridAdapter adapter : ADAPTERS) {
            Vec3 resolved = adapter.resolveBeaconUpVector(level, beaconPos, ownerGridId);
            if (resolved != null) {
                return resolved;
            }
        }
        return new Vec3(0.0, 1.0, 0.0);
    }

    public static Vec3 resolvePlayerWorldPos(Level level, Player player) {
        for (GridAdapter adapter : ADAPTERS) {
            Vec3 resolved = adapter.resolvePlayerWorldPos(level, player);
            if (resolved != null) {
                return resolved;
            }
        }
        return player.position();
    }

    @Nullable
    public static Boolean hasGridLocalClearSky(Level level, BlockPos beaconPos) {
        for (GridAdapter adapter : ADAPTERS) {
            Boolean result = adapter.hasGridLocalClearSky(level, beaconPos);
            if (result != null) {
                return result;
            }
        }
        return null;
    }

    public static int getMaxBeamScanY(Level level, BlockPos beaconPos) {
        for (GridAdapter adapter : ADAPTERS) {
            Integer maxY = adapter.getMaxBeamScanY(level, beaconPos);
            if (maxY != null) {
                return maxY;
            }
        }
        return level.getHeight(Heightmap.Types.WORLD_SURFACE, beaconPos.getX(), beaconPos.getZ());
    }

    public static ValidationResult validateStoredBeacon(ServerLevel level, BlockPos beaconPos, String ownerGridId) {
        for (GridAdapter adapter : ADAPTERS) {
            ValidationResult result = adapter.validateStoredBeacon(level, beaconPos, ownerGridId);
            if (result != null) {
                return result;
            }
        }
        return ValidationResult.DEFAULT;
    }

    public static ClientBeaconTransform resolveClientTransform(
        Level level,
        BlockPos beaconPos,
        String ownerGridId,
        Vec3 fallbackWorldBase,
        Vec3 fallbackUp,
        float partialTick
    ) {
        for (GridAdapter adapter : ADAPTERS) {
            ClientBeaconTransform tx = adapter.resolveClientTransform(
                level, beaconPos, ownerGridId, fallbackWorldBase, fallbackUp, partialTick
            );
            if (tx != null) {
                return tx;
            }
        }
        return new ClientBeaconTransform(fallbackWorldBase, fallbackUp, false);
    }

    public record ClientBeaconTransform(Vec3 worldBase, Vec3 upVector, boolean onMovingGrid) {
    }

    public record ValidationResult(Action action, @Nullable ServerLevel migratedLevel) {
        public static final ValidationResult DEFAULT = new ValidationResult(Action.DEFAULT, null);
        public static final ValidationResult KEEP_UNLOADED = new ValidationResult(Action.KEEP_UNLOADED, null);
        public static final ValidationResult PRUNE = new ValidationResult(Action.PRUNE, null);

        public static ValidationResult migrate(ServerLevel target) {
            return new ValidationResult(Action.MIGRATE, target);
        }

        public enum Action {
            DEFAULT,
            KEEP_UNLOADED,
            PRUNE,
            MIGRATE
        }
    }

    public interface GridAdapter {
        @Nullable
        default String getOwnerGridId(Level level, BlockPos beaconPos) {
            return null;
        }

        @Nullable
        default Vec3 resolveBeaconWorldBase(Level level, BlockPos beaconPos, String ownerGridId) {
            return null;
        }

        @Nullable
        default Vec3 resolveBeaconUpVector(Level level, BlockPos beaconPos, String ownerGridId) {
            return null;
        }

        @Nullable
        default Vec3 resolvePlayerWorldPos(Level level, Player player) {
            return null;
        }

        @Nullable
        default Boolean hasGridLocalClearSky(Level level, BlockPos beaconPos) {
            return null;
        }

        @Nullable
        default Integer getMaxBeamScanY(Level level, BlockPos beaconPos) {
            return null;
        }

        @Nullable
        default ValidationResult validateStoredBeacon(ServerLevel level, BlockPos beaconPos, String ownerGridId) {
            return null;
        }

        @Nullable
        default ClientBeaconTransform resolveClientTransform(
            Level level,
            BlockPos beaconPos,
            String ownerGridId,
            Vec3 fallbackWorldBase,
            Vec3 fallbackUp,
            float partialTick
        ) {
            return null;
        }
    }
}
