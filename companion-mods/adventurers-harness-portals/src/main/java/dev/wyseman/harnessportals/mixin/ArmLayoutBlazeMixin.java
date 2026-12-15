package dev.wyseman.harnessportals.mixin;

import com.kompot.adventurersharness.arms.ArmLayout;
import dev.wyseman.harnessportals.BlazeArms;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Aim and muzzle origin of the Blaze Burner Harness' arms follow its own extended pose (server and client). */
@Mixin(value = ArmLayout.class, remap = false)
public abstract class ArmLayoutBlazeMixin {
    @Inject(method = "readyTip", at = @At("HEAD"), cancellable = true)
    private static void harnessPortals$blazeReadyTip(Player p, int arm, boolean wings, CallbackInfoReturnable<Vec3> cir) {
        if (!wings && BlazeArms.wearing(p)) {
            cir.setReturnValue(BlazeArms.readyTip(p, arm));
        }
    }
}
