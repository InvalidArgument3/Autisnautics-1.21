package com.mna.api.blocks.tile;

import com.mna.api.blocks.tile.pylon.PylonTileBase;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public interface ITileHelper {
    BlockEntity createOffsetTile(BlockPos var1, BlockState var2);

    void registerPylonRendererForType(BlockEntityType<? extends PylonTileBase> var1);

    BlockEntityType<? extends PylonTileBase> getPotionPylonTileType();
}
