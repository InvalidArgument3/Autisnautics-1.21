package dev.wyseman.autisnauticsrifts.mixin;

import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Sophisticated Core's crafting upgrade can hand a null stack to ResultContainer.setItem. Truly Modular
 * (Miapi) then calls VisualModularItem.isVisualModularItem(null) from its own setItem mixin and throws a
 * NullPointerException every tick, which Neruina turns into a kicked player. Swap null for ItemStack.EMPTY
 * before Miapi's mixin (default priority 1000) sees it.
 */
@Mixin(value = ResultContainer.class, priority = 500)
public abstract class ResultContainerNullStackMixin {
    @ModifyVariable(method = "setItem", at = @At("HEAD"), argsOnly = true, require = 0)
    private ItemStack autisnautics$nonNullResultStack(ItemStack stack) {
        return stack == null ? ItemStack.EMPTY : stack;
    }
}
