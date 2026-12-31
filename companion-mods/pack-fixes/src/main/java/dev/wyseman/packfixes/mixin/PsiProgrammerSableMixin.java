package dev.wyseman.packfixes.mixin;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Fixes Psi Spell Programmer interaction distance checks on Sable sublevels.
 *
 * TileProgrammer.canPlayerInteract compares sublevel-local worldPosition directly against
 * Player.distanceToSqr in world space. Falling back to Player.canInteractWithBlock lets
 * Sable's interaction-distance mixin transform the player's position into sublevel space.
 */
@Pseudo
@Mixin(targets = "vazkii.psi.common.block.tile.TileProgrammer", remap = false)
abstract class PsiProgrammerSableMixin {
    @Inject(
        method = "canPlayerInteract(Lnet/minecraft/world/entity/player/Player;)Z",
        at = @At("RETURN"),
        cancellable = true
    )
    private void packfixes$sableCanInteract(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ()
            && player.isAlive()
            && player.canInteractWithBlock(((BlockEntity) (Object) this).getBlockPos(), 4.0)) {
            cir.setReturnValue(true);
        }
    }
}
