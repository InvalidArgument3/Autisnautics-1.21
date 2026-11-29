package com.mna.api.blocks.interfaces;

import net.minecraft.world.item.context.BlockPlaceContext;

public interface IOffsetPlace {
    BlockPlaceContext adjustPlacement(BlockPlaceContext var1);
}
