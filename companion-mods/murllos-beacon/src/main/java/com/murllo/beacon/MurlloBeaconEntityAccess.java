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
}
