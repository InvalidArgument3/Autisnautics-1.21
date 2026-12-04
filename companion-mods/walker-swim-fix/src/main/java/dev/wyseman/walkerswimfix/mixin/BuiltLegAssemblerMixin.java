package dev.wyseman.walkerswimfix.mixin;

import dev.letitwalk.walker.BuiltLegAssembler;
import dev.wyseman.walkerswimfix.WalkerSwimFix;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Raises Let It Walk's hardcoded walker hull (4096) and leg-segment (512) block caps
 * to configurable limits (10x by default).
 */
@Mixin(value = BuiltLegAssembler.class, remap = false)
public class BuiltLegAssemblerMixin {
    @ModifyConstant(method = "analyse", constant = @Constant(intValue = 4096), remap = false)
    private static int walkerswimfix$maxHullBlocks(int original) {
        return WalkerSwimFix.SPEC.isLoaded() ? WalkerSwimFix.MAX_HULL_BLOCKS.get() : 40960;
    }

    @ModifyConstant(method = "walkChain", constant = @Constant(intValue = 512), remap = false)
    private static int walkerswimfix$maxChainSegmentBlocks(int original) {
        return WalkerSwimFix.SPEC.isLoaded() ? WalkerSwimFix.MAX_LEG_SEGMENT_BLOCKS.get() : 5120;
    }

    @ModifyConstant(method = "gatherAll", constant = @Constant(intValue = 512), remap = false)
    private static int walkerswimfix$maxGatherAllBlocks(int original) {
        return WalkerSwimFix.SPEC.isLoaded() ? WalkerSwimFix.MAX_LEG_SEGMENT_BLOCKS.get() : 5120;
    }
}
