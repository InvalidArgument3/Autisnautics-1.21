package com.mna.blocks.tileentities.pylon;

import com.mna.api.blocks.tile.pylon.PylonTileBase;
import com.mna.api.tools.RLoc;
import com.mna.blocks.tileentities.init.TileEntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

public class FreezePylonTile extends PylonTileBase {
    private static final ResourceLocation icon = RLoc.create("textures/gui/pylon/freeze.png");

    public FreezePylonTile(BlockEntityType<?> pType, BlockPos pPos, BlockState pBlockState) {
        super(pType, pPos, pBlockState);
    }

    public FreezePylonTile(BlockPos pPos, BlockState pBlockState) {
        super(TileEntityInit.FREEZE_PYLON.get(), pPos, pBlockState);
    }

    @Override
    public ResourceLocation getIcon() {
        return icon;
    }

    public static void Tick(Level level, BlockPos pos, BlockState state, FreezePylonTile tile) {
        if (tile.tick() && tile.powerUpTicks == 60) {
            tile.forAllBlocks(20, (cPos, cState) -> {
                if (cState.is(Blocks.WATER)) {
                    FluidState flState = level.getFluidState(cPos);
                    if (flState != null) {
                        if (flState.isSource()) {
                            level.setBlock(cPos, Blocks.ICE.defaultBlockState(), 3);
                        } else {
                            int amt = flState.getAmount();
                            BlockState snowState = Blocks.SNOW.defaultBlockState();
                            snowState = (BlockState)snowState.setValue(SnowLayerBlock.LAYERS, Math.min(Math.max(amt, 1), 8));
                            if (snowState.canSurvive(level, cPos)) {
                                level.setBlock(cPos, snowState, 3);
                            }
                        }
                    }
                }
            });
        }
    }
}
