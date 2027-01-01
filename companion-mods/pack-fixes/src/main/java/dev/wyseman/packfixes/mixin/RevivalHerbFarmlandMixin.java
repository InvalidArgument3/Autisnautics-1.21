package dev.wyseman.packfixes.mixin;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "com.cobblemon.mod.common.block.RevivalHerbBlock", remap = false)
abstract class RevivalHerbFarmlandMixin {
    @Redirect(
            method = "getMoistureAmount(Lnet/minecraft/world/level/block/Block;Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)F",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/world/level/block/Block;)Z"),
            remap = false)
    private boolean packfixes$allowAnyMoistFarmBlock(BlockState state, Block block) {
        return state.is(block)
                || (block == Blocks.FARMLAND
                && state.getBlock() instanceof FarmBlock
                && state.hasProperty(FarmBlock.MOISTURE));
    }
}
