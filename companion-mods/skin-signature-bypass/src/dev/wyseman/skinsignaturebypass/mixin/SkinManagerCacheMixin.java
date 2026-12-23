package dev.wyseman.skinsignaturebypass.mixin;

import com.mojang.authlib.SignatureState;
import com.mojang.authlib.minecraft.MinecraftProfileTextures;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Offline/cracked launchers do not fetch Mojang's ServicesKeySet, so authlib
 * marks valid textures properties as SignatureState.INVALID.
 * SkinManager.lambda$registerTextures$1 sets PlayerSkin.secure to
 * (signatureState() == SIGNED), and PlayerInfo shows the default skin for
 * other players when secure is false. Only SIGNED passes that check, so
 * INVALID is reported as SIGNED here; UNSIGNED would still be rejected.
 */
@Mixin(targets = "net.minecraft.client.resources.SkinManager", remap = false)
public class SkinManagerCacheMixin {
    @Redirect(
        method = "lambda$registerTextures$1",
        at = @At(
            value = "INVOKE",
            target = "Lcom/mojang/authlib/minecraft/MinecraftProfileTextures;signatureState()Lcom/mojang/authlib/SignatureState;"
        ),
        remap = false
    )
    private static SignatureState skinsignaturebypass$treatInvalidAsSigned(MinecraftProfileTextures textures) {
        SignatureState state = textures.signatureState();
        return state == SignatureState.INVALID ? SignatureState.SIGNED : state;
    }
}
