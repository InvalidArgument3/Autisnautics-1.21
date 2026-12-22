package dev.wyseman.combattoggle.mixin;

import dev.wyseman.combattoggle.CombatToggleState;
import net.bettercombat.network.Packets;
import net.bettercombat.network.ServerNetwork;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A player in vanilla mode must not be able to run Better Combat attacks on the server: those carry the
 * weapon's Better Combat reach, multi-target sweep and relaxed hit throttling, none of which belong to a
 * vanilla swing. Their vanilla attack packets keep going through the normal path untouched.
 */
@Mixin(value = ServerNetwork.class, remap = false)
public abstract class ServerNetworkMixin {
    @Inject(method = "handleAttackRequest", at = @At("HEAD"), cancellable = true)
    private static void combattoggle$dropBetterCombatAttack(Packets.C2S_AttackRequest request, MinecraftServer server,
                                                            ServerPlayer player, ServerGamePacketListenerImpl handler,
                                                            CallbackInfo ci) {
        if (!CombatToggleState.isBetterCombat(player)) {
            ci.cancel();
        }
    }

    @Inject(method = "handleAttackAnimation", at = @At("HEAD"), cancellable = true)
    private static void combattoggle$dropBetterCombatAnimation(Packets.AttackAnimation animation, MinecraftServer server,
                                                               ServerPlayer player, CallbackInfo ci) {
        if (!CombatToggleState.isBetterCombat(player)) {
            ci.cancel();
        }
    }
}
