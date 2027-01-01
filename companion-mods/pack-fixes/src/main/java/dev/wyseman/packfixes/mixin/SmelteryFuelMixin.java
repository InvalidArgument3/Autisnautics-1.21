package dev.wyseman.packfixes.mixin;

import dev.wyseman.packfixes.SmelteryFuelSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "modernmods.modernfoundry.smeltery.block.entity.controller.SmelteryBlockEntity", remap = false)
abstract class SmelteryFuelMixin {
    @Redirect(method = "heat",
            at = @At(value = "INVOKE",
                    target = "Lmodernmods/modernfoundry/smeltery/block/entity/module/MultitankFuelModule;findFuel(Z)I",
                    ordinal = 1))
    private int packfixes$pickHotterTank(@Coerce Object fuelModule, boolean consume) {
        return SmelteryFuelSelector.selectIfTooCold(this, fuelModule, consume);
    }
}
