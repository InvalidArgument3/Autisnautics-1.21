package dev.wyseman.harnessportals.mixin;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vazkii.psi.api.cad.EnumCADComponent;
import vazkii.psi.common.block.tile.TileCADAssembler;

/**
 * Second guard behind {@link CadAssemblerMenuMixin}: the assembler only offers a CAD when every filled part slot
 * holds a real part of that type. Without it, junk that reached a slot by any other route would produce a blank
 * {@code psi:cad}, and taking that output empties all five slots.
 */
@Mixin(value = TileCADAssembler.class, remap = false)
public abstract class CadAssemblerTileMixin {
    @Inject(method = "getCachedCAD(Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/item/ItemStack;",
            at = @At("HEAD"), cancellable = true)
    private void harnessportals$onlyRealParts(Player player, CallbackInfoReturnable<ItemStack> cir) {
        TileCADAssembler assembler = (TileCADAssembler) (Object) this;
        for (EnumCADComponent type : EnumCADComponent.values()) {
            int slot = type.ordinal() + 1;
            ItemStack stack = assembler.getItem(slot);
            if (!stack.isEmpty() && !assembler.canPlaceItem(slot, stack)) {
                cir.setReturnValue(ItemStack.EMPTY);
                return;
            }
        }
    }
}
