package dev.wyseman.packfixes.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Prevents Adventurer's Harness arm-fired projectiles (whose owner is a FakePlayer rather than
 * the wearer) from colliding with and being discarded by the wearer's own hitbox.
 */
@Mixin(Projectile.class)
abstract class HarnessProjectileHitMixin {
    private static final String SHOT_OWNER = "adventurers_harness.shot_owner";

    @Inject(method = "canHitEntity", at = @At("HEAD"), cancellable = true)
    private void packfixes$ignoreHarnessWearer(Entity target, CallbackInfoReturnable<Boolean> cir) {
        if (target == null) {
            return;
        }
        CompoundTag data = ((Projectile) (Object) this).getPersistentData();
        if (data.hasUUID(SHOT_OWNER) && target.getUUID().equals(data.getUUID(SHOT_OWNER))) {
            cir.setReturnValue(false);
        }
    }
}
