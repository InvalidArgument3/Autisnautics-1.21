package dev.wyseman.renderflushguard.mixin;

import dev.wyseman.renderflushguard.TintGuard;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * More Red's red alloy wire tint reads the wire's power from the level, but
 * {@code BlockColors.getColor} allows a null level and position and the
 * Gadgets n Gizmos hologram projector passes both as null. Unpatched, that
 * throws "world is null" on the render thread and crashes the client whenever
 * a projector's area contains red alloy wire.
 *
 * <p>With no level or position the handler returns the tint of a wire carrying
 * zero power. With both present it is untouched.
 */
@Mixin(targets = "commoble.morered.client.ColorHandlers", remap = false)
public abstract class RedAlloyWireTintMixin {
    @Inject(method = "getRedAlloyWireBlockTint", at = @At("HEAD"), cancellable = true, remap = false)
    private static void renderflushguard$nullLevel(BlockState state, BlockAndTintGetter level, BlockPos pos,
                                                    int tintIndex, CallbackInfoReturnable<Integer> result) {
        if (level == null || pos == null) {
            result.setReturnValue(TintGuard.redAlloyWireTintWithoutLevel(tintIndex));
        }
    }
}
