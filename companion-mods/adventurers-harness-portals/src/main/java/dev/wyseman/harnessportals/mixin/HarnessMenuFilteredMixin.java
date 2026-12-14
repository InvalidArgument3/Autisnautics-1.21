package dev.wyseman.harnessportals.mixin;

import com.kompot.adventurersharness.menu.HarnessMenu;
import dev.wyseman.harnessportals.CopperSlotControl;
import dev.wyseman.harnessportals.CrystalFuelSlotControl;
import dev.wyseman.harnessportals.PsiHarnessFuel;
import dev.wyseman.harnessportals.ThaumaturgeCrystalFuel;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = HarnessMenu.Filtered.class, remap = false)
public abstract class HarnessMenuFilteredMixin implements CopperSlotControl, CrystalFuelSlotControl {
    @Shadow
    @Final
    private HarnessMenu.Kind kind;

    @Shadow
    @Final
    @Mutable
    private boolean enabled;

    @Unique
    private boolean harnessportals$crystalFuel;

    @Unique
    private boolean harnessportals$psiFuel;

    @Override
    public void harnessportals$disable() {
        this.enabled = false;
    }

    @Override
    public void harnessportals$allowCrystalFuel() {
        this.harnessportals$crystalFuel = true;
    }

    @Override
    public void harnessportals$allowPsiFuel() {
        this.harnessportals$psiFuel = true;
    }

    @Inject(method = "mayPlace(Lnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true)
    private void harnessportals$acceptCrystalFuel(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (!this.enabled || this.kind != HarnessMenu.Kind.FUEL) {
            return;
        }
        if (this.harnessportals$crystalFuel && ThaumaturgeCrystalFuel.isCrystalFuel(stack)) {
            cir.setReturnValue(true);
        } else if (this.harnessportals$psiFuel && PsiHarnessFuel.isPsiFuel(stack)) {
            cir.setReturnValue(true);
        }
    }
}
