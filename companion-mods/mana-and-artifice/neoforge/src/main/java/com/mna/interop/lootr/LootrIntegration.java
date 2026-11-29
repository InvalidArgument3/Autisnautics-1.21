package com.mna.interop.lootr;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;

public class LootrIntegration {
    public static <C extends RandomizableContainerBlockEntity & ILootrBridge> void openCache(C cache, ServerPlayer player) {
    }
}
