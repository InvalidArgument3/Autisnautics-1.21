package dev.wyseman.citadelchunkcacheguard;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;

/**
 * Duck interface implemented by {@code EntityLeafcutterAntMixin} so
 * {@code TileEntityLeafcutterAnthillMixin} and {@code ReturnToHiveGoalMixin} can inspect,
 * bind, and clear {@code EntityLeafcutterAnt.hivePos}.
 */
public interface LeafcutterAntHiveAccess {
    @Nullable
    BlockPos citadelChunkCacheGuard$getRawHivePos();

    void citadelChunkCacheGuard$setHivePos(@Nullable BlockPos pos);

    void citadelChunkCacheGuard$clearHivePos();
}
