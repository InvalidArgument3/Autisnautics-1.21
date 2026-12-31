package dev.wyseman.packfixes.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CropBlock.class)
abstract class CropFarmlandMixin {
    // Cobblemon crops (mints, revival herb, etc.) call CropBlock.mayPlaceOn directly from canSurvive,
    // bypassing NeoForge's canSustainPlant hook and rejecting modded FarmBlock subclasses like aquaculture:farmland.
    @Inject(method = "mayPlaceOn", at = @At("RETURN"), cancellable = true)
    private void packfixes$allowModdedFarmland(BlockState state, BlockGetter level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && state.getBlock() instanceof FarmBlock) {
            cir.setReturnValue(true);
        }
    }
}
