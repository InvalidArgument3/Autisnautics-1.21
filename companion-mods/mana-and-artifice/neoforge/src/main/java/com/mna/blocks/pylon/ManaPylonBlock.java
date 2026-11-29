package com.mna.blocks.pylon;

import com.mna.api.blocks.PylonBlock;
import com.mna.blocks.tileentities.init.TileEntityInit;
import com.mna.blocks.tileentities.pylon.ManaPylonTile;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;

public class ManaPylonBlock extends PylonBlock {
    public ManaPylonBlock(Properties properties, String runeword) {
        super(properties, runeword, new BlockPos(0, 1, 0), new BlockPos(0, 2, 0));
    }

    public BlockEntity newBlockEntity(BlockPos pPos, BlockState pState) {
        ManaPylonTile tile = new ManaPylonTile(pPos, pState);
        tile.setRuneword(this.runeword);
        return tile;
    }

    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level pLevel, BlockState pState, BlockEntityType<T> pBlockEntityType) {
        return pBlockEntityType == TileEntityInit.MANA_PYLON.get() ? (lvl, pos, state1, be) -> ManaPylonTile.Tick(lvl, pos, state1, (ManaPylonTile)be) : null;
    }
}
