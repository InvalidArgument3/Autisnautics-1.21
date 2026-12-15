package dev.wyseman.combattoggle.mixin;

import dev.wyseman.combattoggle.CombatToggleState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Better Combat softens the full attack-cooldown reset that vanilla does when mining is cancelled. In
 * vanilla mode keep the vanilla full reset.
 */
@Mixin(MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeMixin {
    @Shadow @Final private Minecraft minecraft;
    @Shadow private boolean isDestroying;

    @Unique
    private boolean combattoggle$wasDestroying;

    @Inject(method = "stopDestroyBlock", at = @At("HEAD"))
    private void combattoggle$remember(CallbackInfo ci) {
        this.combattoggle$wasDestroying = this.isDestroying;
    }

    @Inject(method = "stopDestroyBlock", at = @At("TAIL"))
    private void combattoggle$vanillaCooldownReset(CallbackInfo ci) {
        LocalPlayer player = this.minecraft.player;
        if (this.combattoggle$wasDestroying && player != null && !CombatToggleState.isBetterCombat(player)) {
            player.resetAttackStrengthTicker();
        }
    }
}
