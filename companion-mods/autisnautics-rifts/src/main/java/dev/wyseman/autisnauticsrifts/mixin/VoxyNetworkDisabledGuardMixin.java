package dev.wyseman.autisnauticsrifts.mixin;

import dev.wyseman.autisnauticsrifts.VoxyConfigHelper;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Prevents VoxyClientNetworkHooks.onClientTick() from subscribing to server LOD
 * terrain sync (sending VoxyHelloPayload) when Voxy itself is disabled
 * (VoxyConfig.CONFIG.enabled == false).
 */
@Mixin(targets = "me.cortex.voxy.client.VoxyClientNetworkHooks", remap = false)
public abstract class VoxyNetworkDisabledGuardMixin {
    @Redirect(
        method = "onClientTick",
        at = @At(
            value = "FIELD",
            target = "Lme/cortex/voxy/common/config/VoxyConfig;serverTerrainSyncReceive:Z",
            opcode = Opcodes.GETFIELD
        ),
        remap = false,
        require = 0
    )
    private static boolean autisnautics$requireVoxyEnabledForTerrainSync(@Coerce Object config) {
        return VoxyConfigHelper.isTerrainSyncReceiveEnabled(config);
    }
}
