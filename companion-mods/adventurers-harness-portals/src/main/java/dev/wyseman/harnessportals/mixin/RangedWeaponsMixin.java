package dev.wyseman.harnessportals.mixin;

import com.kompot.adventurersharness.ranged.RangedWeapon;
import com.kompot.adventurersharness.ranged.RangedWeapons;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = RangedWeapons.class, remap = false)
public abstract class RangedWeaponsMixin {
    @Shadow
    private static void tryAdd(String modId, String className) {}

    @Inject(method = "adapters", at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z"))
    private static void harnessPortals$registerIronsArtifice(CallbackInfoReturnable<List<RangedWeapon>> cir) {
        tryAdd("irons_artifice", "dev.wyseman.harnessportals.ranged.IronsArtificeGuns");
        tryAdd("create", "dev.wyseman.harnessportals.ranged.PotatoCannonGuns");
    }
}
