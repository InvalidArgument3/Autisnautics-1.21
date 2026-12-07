package dev.wyseman.autisnauticsrifts.mixin;

import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * A backpack whose crafting upgrade holds a grid that matches a recipe whose assemble() returns null can never be
 * opened: CraftingUpgradeContainer.updateCraftingResult calls itemStack.copy() on the null result while the menu is
 * being built, so BackpackOpenPayload fails with a NullPointerException every time. Treat a null result as empty.
 */
@Mixin(targets = "net.p3pp3rf1y.sophisticatedcore.upgrades.crafting.CraftingUpgradeContainer", remap = false)
public abstract class SophisticatedCraftingNullResultMixin {
    @Redirect(
        method = "updateCraftingResult",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/crafting/CraftingRecipe;assemble(Lnet/minecraft/world/item/crafting/RecipeInput;Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/world/item/ItemStack;"
        ),
        remap = false,
        require = 0,
        allow = 3
    )
    private ItemStack autisnautics$nonNullAssemble(CraftingRecipe recipe, RecipeInput input, HolderLookup.Provider provider) {
        ItemStack result = recipe.assemble((CraftingInput) input, provider);
        return result == null ? ItemStack.EMPTY : result;
    }
}
