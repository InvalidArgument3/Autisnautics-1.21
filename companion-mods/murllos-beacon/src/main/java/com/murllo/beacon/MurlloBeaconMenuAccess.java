package com.murllo.beacon;

import net.minecraft.world.item.ItemStack;

public interface MurlloBeaconMenuAccess {
    boolean murllo$activateBeacon(int effectId, int amplifier);

    boolean murllo$togglePause();

    int murllo$getAmplifier();

    boolean murllo$isActivated();

    boolean murllo$isPaused();

    int murllo$getIronCount();

    int murllo$getGoldCount();

    int murllo$getEmeraldCount();

    int murllo$getDiamondCount();

    int murllo$getNetheriteCount();

    int murllo$getModdedCount();

    ItemStack murllo$getPaymentStack();
}
