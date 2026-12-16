package dev.wyseman.harnessportals.mixin;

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
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vazkii.psi.common.block.tile.TileCADAssembler;
import vazkii.psi.common.block.tile.container.ContainerCADAssembler;
import vazkii.psi.common.block.tile.container.slot.ValidatorSlot;

/**
 * Psi's CAD Assembler builds its five part slots as plain {@code Slot}s, which accept any item (Psi issue 890).
 * A finished CAD or a stick in the Assembly slot then makes a blank, unrenderable CAD and taking it wipes all
 * five slots. Swap them for Psi's own {@link ValidatorSlot}, which defers to the tile's {@code canPlaceItem}
 * (the same check hoppers and item handlers already go through), so click, shift-click, number keys, drag and
 * offhand swap are all covered. Anything already sitting in a slot from before (old worlds) goes back to the
 * player instead of being left in a slot that can no longer produce output.
 */
@Mixin(value = ContainerCADAssembler.class, remap = false)
public abstract class CadAssemblerMenuMixin {
    @Shadow
    @Final
    private int cadComponentStart;

    @Inject(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lvazkii/psi/common/block/tile/TileCADAssembler;)V",
            at = @At("TAIL"))
    private void harnessportals$validatePartSlots(int windowId, Inventory playerInventory, TileCADAssembler assembler, CallbackInfo ci) {
        AbstractContainerMenu menu = (AbstractContainerMenu) (Object) this;
        for (int i = 0; i < 5; i++) {
            int menuIndex = this.cadComponentStart + i;
            Slot old = menu.slots.get(menuIndex);
            Slot validated = new ValidatorSlot(old.container, old.getContainerSlot(), old.x, old.y);
            validated.index = old.index;
            menu.slots.set(menuIndex, validated);
        }

        Player player = playerInventory.player;
        if (player.level().isClientSide) {
            return;
        }
        for (int part = 1; part <= 5; part++) {
            ItemStack stack = assembler.getItem(part);
            if (!stack.isEmpty() && !assembler.canPlaceItem(part, stack)) {
                assembler.setItem(part, ItemStack.EMPTY);
                playerInventory.placeItemBackInInventory(stack);
            }
        }
    }
}
