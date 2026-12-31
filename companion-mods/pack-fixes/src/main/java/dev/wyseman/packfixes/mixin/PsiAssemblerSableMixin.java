package dev.wyseman.packfixes.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Position;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Fixes Psi CAD Assembler closing immediately when opened on a Sable sublevel.
 *
 * ContainerCADAssembler.stillValid compares the sublevel-local BlockPos directly against
 * Player.position() in world space. Falling back to Player.canInteractWithBlock lets
 * Sable's interaction-distance mixin transform the player's position into sublevel space.
 */
@Pseudo
@Mixin(targets = "vazkii.psi.common.block.tile.container.ContainerCADAssembler", remap = false)
abstract class PsiAssemblerSableMixin {
    @Redirect(
        method = "stillValid(Lnet/minecraft/world/entity/player/Player;)Z",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/core/BlockPos;distToCenterSqr(Lnet/minecraft/core/Position;)D"
        )
    )
    private double packfixes$sableDist(BlockPos pos, Position playerPos, Player player) {
        double dist = pos.distToCenterSqr(playerPos);
        return dist > 64.0 && player.canInteractWithBlock(pos, 4.0) ? 0.0 : dist;
    }
}
