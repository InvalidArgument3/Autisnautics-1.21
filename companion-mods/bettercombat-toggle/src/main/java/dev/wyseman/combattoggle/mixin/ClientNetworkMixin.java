package dev.wyseman.combattoggle.mixin;

import dev.wyseman.combattoggle.client.CombatToggleClient;
import net.bettercombat.client.ClientNetwork;
import net.bettercombat.network.Packets;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Better Combat switches its client on every time the server's config sync arrives; re-apply the player's choice. */
@Mixin(value = ClientNetwork.class, remap = false)
public abstract class ClientNetworkMixin {
    @Inject(method = "handleConfigSync", at = @At("TAIL"))
    private static void combattoggle$applyChoice(Packets.ConfigSync sync, CallbackInfo ci) {
        CombatToggleClient.onBetterCombatConfigSync();
    }
}
