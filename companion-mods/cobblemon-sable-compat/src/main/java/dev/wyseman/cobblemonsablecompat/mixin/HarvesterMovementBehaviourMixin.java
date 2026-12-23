package dev.wyseman.cobblemonsablecompat.mixin;

import com.cobblemon.mod.common.block.BerryBlock;
import com.cobblemon.mod.common.block.entity.BerryBlockEntity;
import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.content.contraptions.actors.harvester.HarvesterMovementBehaviour;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collection;

/**
 * Allows Create mechanical harvesters to harvest mature Cobblemon berry blocks without
 * breaking the bush (#439).
 */
@Mixin(value = HarvesterMovementBehaviour.class, remap = false)
public abstract class HarvesterMovementBehaviourMixin implements MovementBehaviour {

    @Inject(
        method = "visitNewPosition(Lcom/simibubi/create/content/contraptions/behaviour/MovementContext;Lnet/minecraft/core/BlockPos;)V",
        at = @At("HEAD"),
        cancellable = true
    )
    private void cobblemonSable$harvestBerryBlock(MovementContext context, BlockPos pos, CallbackInfo ci) {
        Level world = context.world;
        if (world == null || world.isClientSide) {
            return;
        }
        BlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof BerryBlock)) {
            return;
        }
        if (state.getValue(BerryBlock.Companion.getAGE()) < BerryBlock.FRUIT_AGE) {
            ci.cancel();
            return;
        }
        BlockEntity be = world.getBlockEntity(pos);
        if (!(be instanceof BerryBlockEntity berryBe)) {
            return;
        }
        Collection<ItemStack> drops = berryBe.harvest(world, state, pos);
        for (ItemStack stack : drops) {
            if (!stack.isEmpty()) {
                this.collectOrDropItem(context, stack);
            }
        }
        ci.cancel();
    }
}
