package dev.wyseman.harnessportals.mixin;

import com.kompot.adventurersharness.config.HarnessConfig;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Keeps the multiplayer radial menu consistent with server enforcement. */
@Mixin(value = HarnessConfig.class, remap = false)
public abstract class HarnessMultiplayerClientConfigMixin {
    @Inject(method = "get(Lnet/neoforged/neoforge/common/ModConfigSpec$BooleanValue;)Z",
            at = @At("HEAD"), cancellable = true)
    private static void harnessPortals$hideMultiplayerOverdrive(ModConfigSpec.BooleanValue value,
            CallbackInfoReturnable<Boolean> cir) {
        if (value != HarnessConfig.OVERDRIVE_ENABLED) return;
        Minecraft client = Minecraft.getInstance();
        if (client.getConnection() != null && (client.getSingleplayerServer() == null
                || client.getSingleplayerServer().isPublished())) {
            cir.setReturnValue(false);
        }
    }
}
