package dev.wyseman.packfixes.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.cobblemon.mod.common.block.BugwortBlock", remap = false)
abstract class BugwortFarmlandMixin {
    // BugwortBlock overrides mayPlaceOn with a hardcoded Blocks.FARMLAND check.
    @Inject(method = "mayPlaceOn", at = @At("RETURN"), cancellable = true)
    private void packfixes$allowModdedFarmland(BlockState state, BlockGetter world, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && (state.getBlock() instanceof FarmBlock || world.getBlockState(pos.below()).getBlock() instanceof FarmBlock)) {
            cir.setReturnValue(true);
        }
    }
}
