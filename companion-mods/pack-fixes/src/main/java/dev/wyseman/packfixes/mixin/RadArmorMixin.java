package dev.wyseman.packfixes.mixin;

import net.minecraft.world.item.crafting.RecipeManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Cancel NuclearCraft's server-start-only dynamic armor shielding injection so
 * packfixes:armor_radiation_shielding (reload-safe, component-preserving, stacking)
 * is the single authoritative recipe.
 */
@Pseudo
@Mixin(targets = "com.nred.nuclearcraft.radiation.RadArmor", remap = false)
abstract class RadArmorMixin {
    @Inject(method = "addArmorShieldingRecipes(Lnet/minecraft/world/item/crafting/RecipeManager;)V",
            at = @At("HEAD"), cancellable = true)
    private static void packfixes$skipBrokenDynamicRecipes(RecipeManager recipeManager, CallbackInfo ci) {
        ci.cancel();
    }
}
