package dev.wyseman.bossbarguard.mixin;

import dev.wyseman.bossbarguard.BossBarGuardPolicy;
import java.util.UUID;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.network.chat.Component;
import net.minecraft.world.BossEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Guards vanilla {@code BossHealthOverlay$1} packet update handlers against
 * missing {@code LerpingBossEvent} entries so an out-of-sync
 * {@code clientbound/minecraft:boss_event} update packet cannot throw
 * {@code NullPointerException} and disconnect the client.
 */
@Mixin(targets = "net.minecraft.client.gui.components.BossHealthOverlay$1", remap = false)
public abstract class BossHealthOverlayHandlerMixin {
    @Shadow(remap = false)
    @Final
    BossHealthOverlay this$0;

    @Inject(method = "updateProgress(Ljava/util/UUID;F)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void bossbarguard$guardUpdateProgress(UUID id, float progress, CallbackInfo ci) {
        if (BossBarGuardPolicy.shouldSkipUpdate(
            ((BossHealthOverlayAccessor) (Object) this.this$0).bossbarguard$getEvents(), id, "updateProgress"
        )) {
            ci.cancel();
        }
    }

    @Inject(
        method = "updateName(Ljava/util/UUID;Lnet/minecraft/network/chat/Component;)V",
        at = @At("HEAD"),
        cancellable = true,
        remap = false
    )
    private void bossbarguard$guardUpdateName(UUID id, Component name, CallbackInfo ci) {
        if (BossBarGuardPolicy.shouldSkipUpdate(
            ((BossHealthOverlayAccessor) (Object) this.this$0).bossbarguard$getEvents(), id, "updateName"
        )) {
            ci.cancel();
        }
    }

    @Inject(
        method = "updateStyle(Ljava/util/UUID;Lnet/minecraft/world/BossEvent$BossBarColor;Lnet/minecraft/world/BossEvent$BossBarOverlay;)V",
        at = @At("HEAD"),
        cancellable = true,
        remap = false
    )
    private void bossbarguard$guardUpdateStyle(
        UUID id,
        BossEvent.BossBarColor color,
        BossEvent.BossBarOverlay overlay,
        CallbackInfo ci
    ) {
        if (BossBarGuardPolicy.shouldSkipUpdate(
            ((BossHealthOverlayAccessor) (Object) this.this$0).bossbarguard$getEvents(), id, "updateStyle"
        )) {
            ci.cancel();
        }
    }

    @Inject(method = "updateProperties(Ljava/util/UUID;ZZZ)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void bossbarguard$guardUpdateProperties(
        UUID id,
        boolean darkenScreen,
        boolean playBossMusic,
        boolean createWorldFog,
        CallbackInfo ci
    ) {
        if (BossBarGuardPolicy.shouldSkipUpdate(
            ((BossHealthOverlayAccessor) (Object) this.this$0).bossbarguard$getEvents(), id, "updateProperties"
        )) {
            ci.cancel();
        }
    }
}
