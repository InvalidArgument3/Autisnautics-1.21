package dev.wyseman.autisnauticsrifts.mixin;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Caps the lifetime of mob-thrown Cataclysm coral spears (ThrownCoral_Spear_Entity)
 * to 30 seconds (600 ticks) so dozens of spears don't accumulate during Sunken City
 * / Leviathan fights in Deep Sea. Player-thrown spears are unaffected.
 */
@Mixin(targets = "com.github.L_Ender.cataclysm.entity.projectile.ThrownCoral_Spear_Entity", remap = false)
public abstract class CataclysmCoralSpearDespawnMixin {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void autisnautics$despawnOldMobSpears(CallbackInfo ci) {
        AbstractArrow self = (AbstractArrow) (Object) this;
        if (!self.level().isClientSide() && self.tickCount > 600 && !(self.getOwner() instanceof Player)) {
            self.discard();
            ci.cancel();
        }
    }
}
