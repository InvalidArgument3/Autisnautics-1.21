package dev.wyseman.cobblemonsablecompat.mixin;

import com.cobblemon.mod.common.block.ApricornBlock;
import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.content.contraptions.actors.harvester.HarvesterMovementBehaviour;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import dev.wyseman.cobblemonsablecompat.HarvesterPlants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets Create mechanical harvesters pick Cobblemon berries, apricorns and hearty grains without
 * destroying the plant (#439, #503).
 */
@Mixin(value = HarvesterMovementBehaviour.class, remap = false)
public abstract class HarvesterMovementBehaviourMixin implements MovementBehaviour {

    @Inject(
        method = "visitNewPosition(Lcom/simibubi/create/content/contraptions/behaviour/MovementContext;Lnet/minecraft/core/BlockPos;)V",
        at = @At("HEAD"),
        cancellable = true
    )
    private void cobblemonSable$harvestCobblemonPlant(MovementContext context, BlockPos pos, CallbackInfo ci) {
        if (context.world instanceof ServerLevel level
                && HarvesterPlants.visit(level, pos, stack -> cobblemonSable$collect(context, stack))) {
            ci.cancel();
        }
    }

    /** Makes a harvester on a Sable ship find ripe apricorns on other ships. */
    @Inject(method = "isValidCrop", at = @At("HEAD"), cancellable = true)
    private void cobblemonSable$ripeApricornIsCrop(Level world, BlockPos pos, BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (HarvesterPlants.isRipeApricorn(state)) {
            cir.setReturnValue(true);
        }
    }

    /** Apricorns have a collision box, and Create stops a contraption at any such block that is not listed here. */
    @Inject(method = "isValidOther", at = @At("HEAD"), cancellable = true)
    private void cobblemonSable$passApricorns(Level world, BlockPos pos, BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (state.getBlock() instanceof ApricornBlock) {
            cir.setReturnValue(true);
        }
    }

    @Unique
    private void cobblemonSable$collect(MovementContext context, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        if (context.contraption == null) {
            // A harvester placed directly on a Sable ship has no contraption, storage or position.
            Block.popResource(context.world, context.localPos, stack);
        } else {
            this.collectOrDropItem(context, stack);
        }
    }
}
