package dev.wyseman.harnessportals.mixin;

import com.kompot.adventurersharness.harness.WornHarness;
import com.kompot.adventurersharness.menu.HarnessMenu;
import dev.wyseman.harnessportals.CopperHarnessItem;
import dev.wyseman.harnessportals.CopperSlotControl;
import dev.wyseman.harnessportals.CrystalFuelSlotControl;
import dev.wyseman.harnessportals.PsiHarnessFuel;
import dev.wyseman.harnessportals.ThaumaturgeCrystalFuel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Configures custom slot rules on HarnessMenu:
 * - Restricts CopperHarnessItem to only Fuel and Tank (Backtank) slots.
 * - Enables energy/fire Vis crystal fuel placement & Shift-click transfer on Thaumaturge-line harnesses.
 */
@Mixin(value = HarnessMenu.class, remap = false)
public abstract class HarnessMenuMixin {
    @Shadow
    @Final
    private Player player;

    @Inject(
        method = "<init>(ILnet/minecraft/world/entity/player/Inventory;ZZIIZZ)V",
        at = @At("RETURN")
    )
    private void harnessportals$configureCustomSlots(
        int containerId,
        Inventory playerInv,
        boolean warrior,
        boolean combat,
        int weaponSlots,
        int ammoColumns,
        boolean fuel,
        boolean tank,
        CallbackInfo ci
    ) {
        ItemStack worn = WornHarness.find(this.player);
        boolean isCopper = worn.getItem() instanceof CopperHarnessItem;
        boolean acceptsCrystals = ThaumaturgeCrystalFuel.supportsCrystalFuel(worn);
        boolean acceptsPsi = PsiHarnessFuel.supportsPsiFuel(worn);
        if (!isCopper && !acceptsCrystals && !acceptsPsi) {
            return;
        }
        AbstractContainerMenu self = (AbstractContainerMenu) (Object) this;
        for (Slot slot : self.slots) {
            if (slot instanceof HarnessMenu.Filtered filtered) {
                HarnessMenu.Kind kind = filtered.kind();
                if (isCopper && kind != HarnessMenu.Kind.FUEL && kind != HarnessMenu.Kind.TANK) {
                    ((CopperSlotControl) filtered).harnessportals$disable();
                }
                if (acceptsCrystals && kind == HarnessMenu.Kind.FUEL) {
                    ((CrystalFuelSlotControl) filtered).harnessportals$allowCrystalFuel();
                }
                if (acceptsPsi && kind == HarnessMenu.Kind.FUEL) {
                    ((CrystalFuelSlotControl) filtered).harnessportals$allowPsiFuel();
                }
            }
        }
    }

    @Redirect(
        method = "quickMoveStack(Lnet/minecraft/world/entity/player/Player;I)Lnet/minecraft/world/item/ItemStack;",
        at = @At(
            value = "INVOKE",
            target = "Lcom/kompot/adventurersharness/menu/HarnessMenu$Kind;accepts(Lnet/minecraft/world/item/ItemStack;)Z"
        )
    )
    private boolean harnessportals$quickMoveCrystalFuel(
        HarnessMenu.Kind kind,
        ItemStack stack,
        Player quickMovePlayer,
        int index
    ) {
        if (kind == HarnessMenu.Kind.FUEL) {
            ItemStack worn = WornHarness.find(quickMovePlayer);
            if (ThaumaturgeCrystalFuel.supportsCrystalFuel(worn) && ThaumaturgeCrystalFuel.isCrystalFuel(stack)) {
                return true;
            }
            if (PsiHarnessFuel.supportsPsiFuel(worn) && PsiHarnessFuel.isPsiFuel(stack)) {
                return true;
            }
        }
        return kind.accepts(stack);
    }
}
