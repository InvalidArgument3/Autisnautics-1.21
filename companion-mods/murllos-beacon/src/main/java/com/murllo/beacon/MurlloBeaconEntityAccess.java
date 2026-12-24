package com.murllo.beacon;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.inventory.ContainerData;

public interface MurlloBeaconEntityAccess {
    ContainerData murllo$getExtraData();

    boolean murllo$tryActivate(ServerLevel level, Holder<MobEffect> effect, int amplifier, int requiredTier);

    boolean murllo$togglePause(ServerLevel level);

    void murllo$scanCurrentPyramid();

    boolean murllo$isBeamActive();

    BeaconVisualStyle murllo$getVisualStyle();

    boolean murllo$setVisualStyle(ServerLevel level, BeaconVisualStyle style, boolean replayIgnition);

    String murllo$getWaypointName();

    void murllo$setWaypointName(ServerLevel level, String name);

    boolean murllo$isDimensionalUnlocked();

    boolean murllo$unlockDimensionalRift(ServerLevel level);

    int murllo$getPaidTier();

    BeaconRetainedData.Data murllo$toRetainedData();
}
