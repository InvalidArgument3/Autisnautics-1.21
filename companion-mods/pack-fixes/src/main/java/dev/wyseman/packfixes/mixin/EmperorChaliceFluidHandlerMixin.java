package dev.wyseman.packfixes.mixin;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Method;

@Pseudo
@Mixin(targets = "reliquary.item.util.fluid.FluidHandlerEmperorChalice", remap = false)
abstract class EmperorChaliceFluidHandlerMixin {
    @Shadow
    @Final
    private ItemStack chalice;

    @Unique
    private static Method packfixes$isEnabledMethod;

    // FluidHandlerEmperorChalice.getFluidInTank always returns BUCKET_OF_WATER (1000 mB / 1000 mB),
    // making the chalice report itself as completely full even when enabled in drain mode.
    @Inject(method = "getFluidInTank", at = @At("HEAD"), cancellable = true)
    private void packfixes$reportEmptyInDrainMode(int tank, CallbackInfoReturnable<FluidStack> cir) {
        if (packfixes$isChaliceEnabled(this.chalice)) {
            cir.setReturnValue(FluidStack.EMPTY);
        }
    }

    @Unique
    private static boolean packfixes$isChaliceEnabled(ItemStack stack) {
        try {
            Method method = packfixes$isEnabledMethod;
            if (method == null) {
                method = stack.getItem().getClass().getMethod("isEnabled", ItemStack.class);
                packfixes$isEnabledMethod = method;
            }
            return Boolean.TRUE.equals(method.invoke(stack.getItem(), stack));
        } catch (ReflectiveOperationException ignored) {
            return false;
        }
    }
}
