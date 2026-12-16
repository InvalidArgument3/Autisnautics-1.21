package dev.wyseman.navtablexaerowaypoints.mixin;

import dev.simulated_team.simulated.content.blocks.nav_table.NavTableBlock;
import dev.simulated_team.simulated.content.blocks.nav_table.NavTableBlockEntity;
import dev.wyseman.navtablexaerowaypoints.client.NavTableClientHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = NavTableBlock.class, remap = false)
public abstract class NavTableBlockMixin {
    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void navtablexaero$openWaypointPicker(
        ItemStack stack,
        BlockState state,
        Level level,
        BlockPos pos,
        Player player,
        InteractionHand hand,
        BlockHitResult hitResult,
        CallbackInfoReturnable<ItemInteractionResult> cir
    ) {
        if (hand != InteractionHand.MAIN_HAND || !stack.isEmpty()) {
            return;
        }
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof NavTableBlockEntity navTable)) {
            return;
        }
        // Open waypoint picker when sneaking with empty hand, OR empty-hand clicking an empty table.
        // Non-sneaking empty-hand click on a table holding a compass/map still extracts the item normally.
        if (player.isShiftKeyDown() || navTable.getHeldItem().isEmpty()) {
            if (level.isClientSide()) {
                NavTableClientHooks.openWaypointScreen(pos);
            }
            cir.setReturnValue(ItemInteractionResult.sidedSuccess(level.isClientSide()));
        }
    }
}
