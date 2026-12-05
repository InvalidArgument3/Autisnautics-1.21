package dev.wyseman.harnessportals.mixin;

import com.kompot.adventurersharness.harness.WornHarness;
import com.kompot.adventurersharness.menu.HarnessMenu;
import dev.wyseman.harnessportals.CopperHarnessItem;
import dev.wyseman.harnessportals.CopperSlotControl;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Restricts CopperHarnessItem's openable harness menu to only Fuel and Tank (Backtank) slots,
 * disabling Tool, Blocks, and Utility slots so players can insert/remove fuel and backtanks
 * without getting full harness inventory storage.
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
    private void harnessportals$restrictCopperSlots(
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
        if (!(WornHarness.find(this.player).getItem() instanceof CopperHarnessItem)) {
            return;
        }
        AbstractContainerMenu self = (AbstractContainerMenu) (Object) this;
        for (Slot slot : self.slots) {
            if (slot instanceof HarnessMenu.Filtered filtered) {
                HarnessMenu.Kind kind = filtered.kind();
                if (kind != HarnessMenu.Kind.FUEL && kind != HarnessMenu.Kind.TANK) {
                    ((CopperSlotControl) filtered).harnessportals$disable();
                }
            }
        }
    }
}
