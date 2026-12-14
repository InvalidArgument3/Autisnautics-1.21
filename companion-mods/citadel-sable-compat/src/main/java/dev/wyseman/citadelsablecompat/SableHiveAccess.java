package dev.wyseman.citadelsablecompat;

import net.minecraft.core.BlockPos;

import javax.annotation.Nullable;

public interface SableHiveAccess {
    @Nullable
    BlockPos citadelsablecompat$getHivePos();

    void citadelsablecompat$setHivePos(@Nullable BlockPos pos);
}
