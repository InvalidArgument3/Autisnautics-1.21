package com.invalidargument3.steambridge.mixin;

import com.invalidargument3.steambridge.SteamChatBridgeMod;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;
import java.util.UUID;

/**
 * ChatReworked replaces vanilla chat with its own C2S payload, so ServerChatEvent never
 * fires. The 4-arg acceptNewMessage overload delegates to this 5-arg one, so hooking
 * only the 5-arg method sees each message exactly once.
 */
@Mixin(targets = "net.le0nia.chatreworked.server.chat.ServerCustomPlayerMessageManager", remap = false)
public abstract class ChatReworkedMessageMixin {

    @Inject(method = "acceptNewMessage(Lnet/minecraft/server/level/ServerPlayer;Ljava/lang/String;Ljava/util/Optional;ILjava/util/UUID;)V",
            at = @At("HEAD"), remap = false)
    private static void steambridge$onMessage(ServerPlayer player, String content, Optional<UUID> replyingTo,
                                              int flags, UUID id, CallbackInfo ci) {
        SteamChatBridgeMod.onChatReworkedMessage(player, content);
    }
}
