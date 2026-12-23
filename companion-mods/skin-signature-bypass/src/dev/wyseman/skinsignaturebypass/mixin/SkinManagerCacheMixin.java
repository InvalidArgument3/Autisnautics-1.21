package dev.wyseman.skinsignaturebypass.mixin;

import com.mojang.authlib.SignatureState;
import com.mojang.authlib.minecraft.MinecraftProfileTextures;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Offline/cracked launchers do not fetch Mojang's ServicesKeySet, so
 * YggdrasilMinecraftSessionService.unpackTextures tags valid textures
 * properties as SignatureState.INVALID. SkinManager$1.lambda$load$0
 * checks that state, logs a warning, and drops/ignores invalid textures.
 * Treating INVALID as UNSIGNED lets offline clients render player skins
 * without falsifying cryptographic SIGNED status.
 */
@Mixin(targets = "net.minecraft.client.resources.SkinManager$1", remap = false)
public class SkinManagerCacheMixin {
    @Redirect(
        method = "lambda$load$0",
        at = @At(
            value = "INVOKE",
            target = "Lcom/mojang/authlib/minecraft/MinecraftProfileTextures;signatureState()Lcom/mojang/authlib/SignatureState;"
        ),
        remap = false
    )
    private static SignatureState skinsignaturebypass$allowInvalidSignature(MinecraftProfileTextures textures) {
        SignatureState state = textures.signatureState();
        return state == SignatureState.INVALID ? SignatureState.UNSIGNED : state;
    }
}
