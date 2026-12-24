package com.murllo.beacon;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public interface MurlloBeaconMenuAccess {
    boolean murllo$activateBeacon(int effectId, int amplifier);

    boolean murllo$togglePause();

    boolean murllo$updateVisualStyle(BeaconVisualStyle style, boolean replayIgnition);

    void murllo$renameBeacon(ServerPlayer player, String name);

    boolean murllo$warpToBeacon(ServerPlayer player, String targetDimensionId, BlockPos targetPos);

    boolean murllo$unlockDimensionalRift(ServerPlayer player);

    boolean murllo$isDimensionalUnlocked();

    void murllo$sendWarpTargets(ServerPlayer player);

    void murllo$setSlotsActive(boolean active);

    int murllo$getAmplifier();

    boolean murllo$isActivated();

    boolean murllo$isPaused();

    int murllo$getIronCount();

    int murllo$getGoldCount();

    int murllo$getEmeraldCount();

    int murllo$getDiamondCount();

    int murllo$getNetheriteCount();

    int murllo$getModdedCount();

    int murllo$getPaidTier();

    ItemStack murllo$getPaymentStack();
}
