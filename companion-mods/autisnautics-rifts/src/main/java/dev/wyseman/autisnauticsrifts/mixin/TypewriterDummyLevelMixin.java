package dev.wyseman.autisnauticsrifts.mixin;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * #214: createaeronauticscurios stores a player's virtual Linked Typewriter in DummyLevel
 * keyed by the player's BlockPos at open time, then looks it up by player.blockPosition()
 * on each keystroke. Moving 1 block (or standing on a moving airship) makes getBlockEntity
 * return null and silently drops keystrokes. Fall back to the player's active virtual BE.
 */
@Mixin(targets = "com.titammods.aeronautics_curios_compat.util.DummyLevel", remap = false)
public class TypewriterDummyLevelMixin {
    @Shadow(remap = false)
    private Map<BlockPos, BlockEntity> virtualBlockEntities;

    @Inject(method = "getBlockEntity", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private void autisnautics$fallbackActiveTypewriter(BlockPos pos, CallbackInfoReturnable<BlockEntity> cir) {
        if (cir.getReturnValue() == null && this.virtualBlockEntities != null && !this.virtualBlockEntities.isEmpty()) {
            cir.setReturnValue(this.virtualBlockEntities.values().iterator().next());
        }
    }
}
