package dev.wyseman.combattoggle.mixin;

import net.bettercombat.api.CombatFlags;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Treat spectators as having Better Combat attacks disabled so vanilla startAttack runs
 * and left-clicking an entity while holding a Better Combat weapon enters spectator view (#473).
 */
@Mixin(value = CombatFlags.class, remap = false)
public abstract class CombatFlagsMixin {
    @Inject(method = "isAttackDisabled(Lnet/minecraft/world/entity/player/Player;)Z",
        at = @At("HEAD"), cancellable = true)
    private static void combattoggle$disableForSpectator(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (player != null && player.isSpectator()) {
            cir.setReturnValue(true);
        }
    }
}
