package dev.wyseman.packfixes.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.cobblemon.mod.common.block.decor.TerrainSeedBlock", remap = false)
abstract class TerrainSeedFarmlandMixin {
    // TerrainSeedBlock.canSurvive hardcodes Blocks.FARMLAND for the lower half.
    @Inject(method = "canSurvive", at = @At("RETURN"), cancellable = true)
    private void packfixes$allowModdedFarmland(BlockState state, LevelReader world, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ()
                && state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.LOWER
                && world.getBlockState(pos.below()).getBlock() instanceof FarmBlock) {
            cir.setReturnValue(true);
        }
    }
}
