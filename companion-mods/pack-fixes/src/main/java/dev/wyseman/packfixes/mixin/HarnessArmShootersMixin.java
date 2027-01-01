package dev.wyseman.packfixes.mixin;

import net.neoforged.neoforge.common.util.FakePlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Marks the Adventurer's Harness arm FakePlayer as grounded so gun mods that check
 * {@code entity.onGround()} (e.g. Iron's Artifice in-air spread penalty) do not penalize every shot.
 */
@Pseudo
@Mixin(targets = "com.kompot.adventurersharness.ranged.ArmShooters", remap = false)
abstract class HarnessArmShootersMixin {
    @Inject(method = "pose", at = @At("RETURN"), remap = false)
    private static void packfixes$markFakePlayerGrounded(@Coerce Object shot, CallbackInfoReturnable<FakePlayer> cir) {
        FakePlayer fake = cir.getReturnValue();
        if (fake != null) {
            fake.setOnGround(true);
        }
    }
}
