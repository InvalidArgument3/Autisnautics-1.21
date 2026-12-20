package dev.wyseman.harnessportals.mixin;

import com.kompot.adventurersharness.config.HarnessConfig;
import net.minecraft.server.MinecraftServer;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Enforces the multiplayer rule for activation and for already-active Overdrive. */
@Mixin(value = HarnessConfig.class, remap = false)
public abstract class HarnessMultiplayerConfigMixin {
    @Inject(method = "get(Lnet/neoforged/neoforge/common/ModConfigSpec$BooleanValue;)Z",
            at = @At("HEAD"), cancellable = true)
    private static void harnessPortals$disableMultiplayerOverdrive(ModConfigSpec.BooleanValue value,
            CallbackInfoReturnable<Boolean> cir) {
        if (value != HarnessConfig.OVERDRIVE_ENABLED) return;
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null && (server.isDedicatedServer() || server.isPublished())) {
            cir.setReturnValue(false);
        }
    }
}
