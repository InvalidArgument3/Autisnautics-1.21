package com.mna.interop.lootr;

import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;

public class LootBlockTileWrapper<T extends RandomizableContainerBlockEntity & ILootrBridge> {
    public LootBlockTileWrapper(T tile) {
    }
}
