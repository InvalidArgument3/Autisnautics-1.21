package dev.wyseman.renderflushguard.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.wyseman.renderflushguard.TintGuard;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The Gadgets n Gizmos hologram projector asks {@code BlockColors.getColor}
 * for a tint with a null level and position. Vanilla allows that, but other
 * mods' handlers may not, and an exception there is thrown on the render
 * thread and kills the client. This catches a {@link RuntimeException} from the
 * one call, draws that block untinted and logs it once per block with its
 * stack trace; the real fix for More Red's wire is {@link RedAlloyWireTintMixin}.
 */
@Mixin(targets = "com.rieno.gadgetsandgizmos.lib.client.render.HologramProjectionRenderer", remap = false)
public abstract class HologramBlockColorMixin {
    @WrapOperation(
        method = "blockColor",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/color/block/BlockColors;getColor(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;I)I"),
        remap = false)
    private static int renderflushguard$guardTint(BlockColors colors, BlockState state, BlockAndTintGetter level,
                                                   BlockPos pos, int tintIndex, Operation<Integer> original) {
        try {
            return original.call(colors, state, level, pos, tintIndex);
        } catch (RuntimeException error) {
            return TintGuard.recoverFromTintFailure(
                state.getBlock().getDescriptionId(), tintIndex, error);
        }
    }
}
