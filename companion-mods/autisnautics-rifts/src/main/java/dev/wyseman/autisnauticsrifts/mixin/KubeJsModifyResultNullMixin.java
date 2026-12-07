package dev.wyseman.autisnauticsrifts.mixin;

import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Recipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A KubeJS recipe with {@code .modifyResult(...)} asks the server-script event handler for its result and casts
 * whatever comes back to ItemStack. On the client there are no server scripts, so that is {@code null}. Anything that
 * assembles recipes client-side then crashes: Modern Foundry's Crafting Station lazily calls assemble() while
 * rendering its result slot and throws "Result cannot be null" (hit when EMI's + fills the grid for the harness
 * upgrade recipes). Fall back to the recipe's plain result item; the server still applies the real modification.
 */
@Mixin(
    targets = {
        "dev.latvian.mods.kubejs.recipe.special.ShapedKubeJSRecipe",
        "dev.latvian.mods.kubejs.recipe.special.ShapelessKubeJSRecipe"
    },
    remap = false
)
public abstract class KubeJsModifyResultNullMixin {
    @Inject(
        method = "assemble(Lnet/minecraft/world/item/crafting/CraftingInput;Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/world/item/ItemStack;",
        at = @At("RETURN"),
        cancellable = true,
        remap = false,
        require = 0
    )
    private void autisnautics$fallbackWhenModifyResultIsNull(
        CraftingInput input,
        HolderLookup.Provider provider,
        CallbackInfoReturnable<ItemStack> cir
    ) {
        if (cir.getReturnValue() != null) {
            return;
        }
        ItemStack base = ((Recipe<?>) (Object) this).getResultItem(provider);
        cir.setReturnValue(base == null ? ItemStack.EMPTY : base.copy());
    }
}
