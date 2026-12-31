package dev.wyseman.packfixes.mixin;

import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.st0x0ef.stellaris.common.events.Events", remap = false)
abstract class StellarisEventsMixin {
    // Disable Stellaris inventory radiation effect so NuclearCraft rads are the single radiation system.
    @Inject(
        method = "lambda$registerEvents$2",
        at = @At(
            value = "INVOKE",
            target = "Lcom/st0x0ef/stellaris/common/utils/Utils;handleGravityChange(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;)V",
            shift = At.Shift.AFTER
        ),
        cancellable = true
    )
    private static void packfixes$skipInventoryRadiation(Player player, CallbackInfo ci) {
        ci.cancel();
    }
}
