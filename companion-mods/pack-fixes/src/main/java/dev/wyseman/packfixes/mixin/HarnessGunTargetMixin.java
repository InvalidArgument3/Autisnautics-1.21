package dev.wyseman.packfixes.mixin;

import java.util.Set;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Allows multiple Adventurer's Harness ranged arms to target the same enemy
 * instead of excluding already-claimed targets from other gun slots (#337).
 */
@Pseudo
@Mixin(targets = "com.kompot.adventurersharness.ranged.ArmGuns", remap = false)
abstract class HarnessGunTargetMixin {
    @Redirect(
        method = "tick",
        at = @At(value = "INVOKE", target = "Ljava/util/Set;add(Ljava/lang/Object;)Z"),
        remap = false
    )
    private static boolean packfixes$allowSharedTarget(Set<?> claimed, Object entityId) {
        return true;
    }
}
