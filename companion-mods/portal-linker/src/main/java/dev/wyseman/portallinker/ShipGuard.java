package dev.wyseman.portallinker;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.SubLevel;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Block positions stay in plot space. Only the moving opening and world protection checks use world space. */
final class ShipGuard {
    private ShipGuard() {}

    static @Nullable UUID carrier(ServerLevel level, BlockPos pos) {
        SubLevel ship = Sable.HELPER.getContaining(level, pos);
        return ship == null || ship.isRemoved() ? null : ship.getUniqueId();
    }

    static boolean matches(ServerLevel level, BlockPos pos, @Nullable UUID expected) {
        var container = SubLevelContainer.getContainer(level);
        if (container == null) return false;
        if (!container.inBounds(pos)) return expected == null;
        return expected != null && expected.equals(carrier(level, pos));
    }

    static Vec3 worldCenter(ServerLevel level, BlockPos pos) {
        var ship = Sable.HELPER.getContaining(level, pos);
        return ship == null ? pos.getCenter() : ship.logicalPose().transformPosition(pos.getCenter());
    }

    static List<BlockPos> worldBlocks(ServerLevel level, FrameEnd end, List<BlockPos> blocks) {
        if (end.carrier == null) return blocks;
        return blocks.stream().map(pos -> BlockPos.containing(worldCenter(level, pos))).toList();
    }
}
