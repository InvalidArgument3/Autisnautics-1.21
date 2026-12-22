// SPDX-License-Identifier: GPL-3.0-only
// Adapted from Atmerek/bits-n-tracks-ce commit 75843e9961892c1fd26fe6f574f83c2f0ca311c4.
package dev.qwxon.bitsntracks.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.qwxon.bitsntracks.content.BntFlangedCogwheelBlock;
import dev.qwxon.bitsntracks.physics.BntCogwheelCollision;
import dev.ryanhcode.sable.sublevel.entity_collision.SubLevelEntityCollision;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(
    value = {SubLevelEntityCollision.class},
    remap = false
)
public class SubLevelEntityCollisionMixin {
    @WrapOperation(
        method = {"getSubLevelEntityCollisionShape", "sweep", "shouldStopStepUp"},
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;getCollisionShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/phys/shapes/VoxelShape;"
        ),
        require = 3
    )
    private static VoxelShape bnt$collideWithPhysicsCogwheel(BlockState state, BlockGetter level, BlockPos pos, Operation<VoxelShape> original) {
        return BntFlangedCogwheelBlock.physics(state)
            ? ((BntFlangedCogwheelBlock)state.getBlock()).entityCollisionShape(state, level, pos)
            : original.call(state, level, pos);
    }

    @WrapOperation(
        method = {"collide"},
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/core/BlockPos;betweenClosed(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;)Ljava/lang/Iterable;"
        ),
        require = 1
    )
    private static Iterable<BlockPos> bnt$reachDisplacedCogwheels(
        BlockPos from, BlockPos to, Operation<Iterable<BlockPos>> original, @Local(argsOnly = true) Entity entity
    ) {
        return BntCogwheelCollision.withDisplaced(entity.level(), from, to, original.call(from, to));
    }
}
