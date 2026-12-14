package dev.wyseman.citadelchunkcacheguard;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;

/**
 * Duck interface implemented by {@code EntityLeafcutterAntMixin} so
 * {@code ReturnToHiveGoalMixin} can inspect and clear {@code EntityLeafcutterAnt.hivePos}.
 */
public interface LeafcutterAntHiveAccess {
    @Nullable
    BlockPos citadelChunkCacheGuard$getRawHivePos();

    void citadelChunkCacheGuard$clearHivePos();
}
