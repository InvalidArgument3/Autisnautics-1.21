package dev.wyseman.autisnauticsrifts.mixin;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Guards Modern Foundry's LazyResultContainer against null ItemStack results returned by
 * custom/modded recipes during JEI recipe transfer or table ticks, preventing
 * NullPointerException("Result cannot be null") from kicking players via Neruina.
 */
@Mixin(targets = "modernmods.modernfoundry.tables.block.entity.inventory.LazyResultContainer", remap = false)
public abstract class ModernFoundryLazyResultNullMixin {
    @Redirect(
        method = "getResult(Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/item/ItemStack;",
        at = @At(
            value = "INVOKE",
            target = "Ljava/util/Objects;requireNonNull(Ljava/lang/Object;Ljava/lang/String;)Ljava/lang/Object;"
        ),
        remap = false,
        require = 0
    )
    private Object autisnautics$nonNullLazyResult(Object result, String message) {
        return result != null ? result : ItemStack.EMPTY;
    }

    @Inject(
        method = "calcResult(Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/item/ItemStack;",
        at = @At("RETURN"),
        cancellable = true,
        remap = false,
        require = 0
    )
    private void autisnautics$nonNullCalcResult(Player player, CallbackInfoReturnable<ItemStack> cir) {
        if (cir.getReturnValue() == null) {
            cir.setReturnValue(ItemStack.EMPTY);
        }
    }
}
