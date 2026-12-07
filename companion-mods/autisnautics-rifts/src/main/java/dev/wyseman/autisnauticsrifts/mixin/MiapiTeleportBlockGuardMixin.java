package dev.wyseman.autisnauticsrifts.mixin;

import dev.wyseman.autisnauticsrifts.MiapiTeleportBlock;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Truly Modular (Miapi) 2.4.4 hooks LivingEntity.randomTeleport(DDDZ) at HEAD to block teleports while the entity has
 * its Teleport Block effect, but its @Inject is not cancellable, so setReturnValue throws
 * "The call randomTeleport is not cancellable". Anything that teleports an affected player (The Beyond's Unstable
 * effect, chorus fruit, ...) then throws inside the player tick and Neruina kicks them.
 *
 * This applies the same check first (a lower priority number runs earlier) and cancels properly. When it does not
 * cancel, Miapi's own handler sees the same condition as false and does nothing.
 */
@Mixin(value = LivingEntity.class, priority = 500)
public abstract class MiapiTeleportBlockGuardMixin {
    @Inject(method = "randomTeleport(DDDZ)Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void autisnautics$cancelBlockedTeleport(double x, double y, double z, boolean particleEffects, CallbackInfoReturnable<Boolean> cir) {
        if (particleEffects && MiapiTeleportBlock.blocks((LivingEntity) (Object) this)) {
            cir.setReturnValue(false);
        }
    }
}
