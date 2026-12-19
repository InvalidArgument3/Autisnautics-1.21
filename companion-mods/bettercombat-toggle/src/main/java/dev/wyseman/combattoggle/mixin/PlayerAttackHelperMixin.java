package dev.wyseman.combattoggle.mixin;

import dev.wyseman.combattoggle.CombatToggleState;
import net.bettercombat.api.AttackHand;
import net.bettercombat.logic.PlayerAttackHelper;
import net.bettercombat.logic.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Every Better Combat behaviour that leaks into the vanilla attack path goes through this class, on
 * both logical sides: the attack hand (combos, off-hand, cancels vanilla sweeping), the weapon reach
 * added to the player's entity interaction range, dual wielding (speed bonus) and the idle pose.
 * While a player is in vanilla mode each of them answers as if Better Combat were not installed.
 */
@Mixin(value = PlayerAttackHelper.class, remap = false)
public abstract class PlayerAttackHelperMixin {
    @Inject(method = "getCurrentAttack(Lnet/minecraft/world/entity/player/Player;I)Lnet/bettercombat/api/AttackHand;",
        at = @At("HEAD"), cancellable = true)
    private static void combattoggle$noAttackHand(Player player, int comboCount, CallbackInfoReturnable<AttackHand> cir) {
        if (!CombatToggleState.isBetterCombat(player)) {
            cir.setReturnValue(null);
        }
    }

    @Inject(method = "getRangeWithWeapon(Lnet/minecraft/world/entity/player/Player;D)D",
        at = @At("HEAD"), cancellable = true)
    private static void combattoggle$vanillaReach(Player player, double vanillaRange, CallbackInfoReturnable<Double> cir) {
        if (!CombatToggleState.isBetterCombat(player)) {
            cir.setReturnValue(vanillaRange);
        }
    }

    @Inject(method = "isDualWielding(Lnet/minecraft/world/entity/player/Player;)Z",
        at = @At("HEAD"), cancellable = true)
    private static void combattoggle$noDualWielding(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (!CombatToggleState.isBetterCombat(player)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "shouldAttackWithOffHand(Lnet/minecraft/world/entity/player/Player;I)Z",
        at = @At("HEAD"), cancellable = true)
    private static void combattoggle$noOffHandAttack(Player player, int comboCount, CallbackInfoReturnable<Boolean> cir) {
        if (!CombatToggleState.isBetterCombat(player)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "isTwoHandedWielding(Lnet/minecraft/world/entity/player/Player;)Z",
        at = @At("HEAD"), cancellable = true)
    private static void combattoggle$noTwoHandedWielding(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (!CombatToggleState.isBetterCombat(player)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "poseForPlayer(Lnet/minecraft/world/entity/player/Player;)Lnet/bettercombat/logic/Pose;",
        at = @At("HEAD"), cancellable = true)
    private static void combattoggle$noPose(Player player, CallbackInfoReturnable<Pose> cir) {
        if (!CombatToggleState.isBetterCombat(player)) {
            cir.setReturnValue(new Pose("", ""));
        }
    }
}
