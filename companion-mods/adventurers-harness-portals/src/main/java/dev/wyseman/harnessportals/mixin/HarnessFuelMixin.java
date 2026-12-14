package dev.wyseman.harnessportals.mixin;

import com.kompot.adventurersharness.harness.HarnessFuel;
import dev.wyseman.harnessportals.PsiHarnessFuel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Scopes energy/fire Vis crystal burn values to Thaumaturge-line harnesses
 * and Psi catalyst burn values to Psi-line harnesses across fuel total/capacity
 * calculation (slots), fuel consumption (payFuel), and bundle-style insertion (insert).
 */
@Mixin(value = HarnessFuel.class, remap = false)
public abstract class HarnessFuelMixin {
    @Redirect(
            method = "slots(Lnet/minecraft/world/item/ItemStack;)[J",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/kompot/adventurersharness/harness/HarnessFuel;burnTime(Lnet/minecraft/world/item/ItemStack;)I"
            )
    )
    private static int harnessPortals$crystalBurnTimeInSlots(ItemStack fuel, ItemStack harness) {
        return PsiHarnessFuel.burnTimeFor(harness, fuel);
    }

    @Redirect(
            method = "payFuel(Lnet/minecraft/world/item/ItemStack;ILnet/minecraft/world/entity/player/Player;)Z",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/kompot/adventurersharness/harness/HarnessFuel;burnTime(Lnet/minecraft/world/item/ItemStack;)I"
            )
    )
    private static int harnessPortals$crystalBurnTimeInPayFuel(ItemStack fuel, ItemStack harness, int cost, Player player) {
        return PsiHarnessFuel.burnTimeFor(harness, fuel);
    }

    @Redirect(
            method = "insert(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)I",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/kompot/adventurersharness/harness/HarnessFuel;isFuel(Lnet/minecraft/world/item/ItemStack;)Z"
            )
    )
    private static boolean harnessPortals$crystalIsFuelInInsert(ItemStack fuel, ItemStack harness, ItemStack insertArg) {
        return PsiHarnessFuel.isFuelFor(harness, fuel);
    }
}
