package dev.wyseman.modernfoundrymiapi.mixin;

import dev.wyseman.modernfoundrymiapi.MiapiFoundryMeltingRecipe;
import modernmods.modernfoundry.library.recipe.melting.IMeltingRecipe;
import modernmods.modernfoundry.smeltery.block.entity.module.MeltingModule;
import modernmods.modernfoundry.smeltery.block.entity.module.MeltingModuleInventory;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = MeltingModuleInventory.class, remap = false)
abstract class MeltingModuleInventoryMixin {
    @Shadow
    protected IFluidHandler fluidHandler;

    @Shadow
    public abstract MeltingModule getModule(int slot);

    @Inject(method = "tryFillTank", at = @At("HEAD"), cancellable = true)
    private void modernfoundrymiapi$fillAllTrulyModularOutputs(
            int index, IMeltingRecipe recipe, CallbackInfoReturnable<Boolean> cir) {
        if (recipe instanceof MiapiFoundryMeltingRecipe miapiRecipe) {
            cir.setReturnValue(miapiRecipe.fillAllFluids(this.getModule(index), this.fluidHandler));
        }
    }
}
