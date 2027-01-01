package dev.wyseman.packfixes.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.fluids.FluidUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Method;

@Pseudo
@Mixin(targets = "reliquary.item.EmperorChaliceItem", remap = false)
abstract class EmperorChaliceMixin extends Item {
    @Unique
    private static Method packfixes$isEnabledMethod;

    EmperorChaliceMixin(Properties properties) {
        super(properties);
    }

    // isEnabled is declared on superclass reliquary.item.ToggleableItem, not EmperorChaliceItem,
    // so @Shadow fails at mixin apply time. Look it up reflectively instead.
    @Unique
    private boolean packfixes$isEnabled(ItemStack stack) {
        try {
            Method method = packfixes$isEnabledMethod;
            if (method == null) {
                method = getClass().getMethod("isEnabled", ItemStack.class);
                packfixes$isEnabledMethod = method;
            }
            return Boolean.TRUE.equals(method.invoke(this, stack));
        } catch (ReflectiveOperationException ignored) {
            return false;
        }
    }

    // When draining water, EmperorChaliceItem only tries FluidUtil.tryPickUpFluid on result.getBlockPos().
    // If the raycast hits a solid block with a water source block on the clicked face (e.g. when standing
    // inside water or clicking through a non-full block), fall back to the adjacent position.
    @Inject(method = "use", at = @At("RETURN"), cancellable = true)
    private void packfixes$drainAdjacentWater(
        Level level,
        Player player,
        InteractionHand hand,
        CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir
    ) {
        if (cir.getReturnValue().getResult() != InteractionResult.PASS || player.isShiftKeyDown()) {
            return;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (!packfixes$isEnabled(stack)) {
            return;
        }
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        if (hit.getType() != HitResult.Type.BLOCK) {
            return;
        }
        BlockPos adjacent = hit.getBlockPos().relative(hit.getDirection());
        if (!level.mayInteract(player, adjacent) || !player.mayUseItemAt(adjacent, hit.getDirection(), stack)) {
            return;
        }
        if (FluidUtil.tryPickUpFluid(stack, player, level, adjacent, hit.getDirection().getOpposite()).isSuccess()) {
            cir.setReturnValue(InteractionResultHolder.sidedSuccess(stack, level.isClientSide()));
        }
    }

    // EmperorChaliceItem.onBlockRightClick only empties WATER_CAULDRON when isFull(state) is true,
    // leaving partially-filled water cauldrons (level 1-2) un-drainable.
    @Inject(method = "onBlockRightClick", at = @At("TAIL"))
    private void packfixes$emptyPartialWaterCauldron(PlayerInteractEvent.RightClickBlock event, CallbackInfo ci) {
        if (event.isCanceled() || event.getItemStack().getItem() != this || !packfixes$isEnabled(event.getItemStack())) {
            return;
        }
        Level level = event.getLevel();
        BlockState state = level.getBlockState(event.getPos());
        if (state.getBlock() == Blocks.WATER_CAULDRON && !((LayeredCauldronBlock) state.getBlock()).isFull(state)) {
            level.setBlockAndUpdate(event.getPos(), Blocks.CAULDRON.defaultBlockState());
            event.setUseItem(TriState.FALSE);
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }
}
