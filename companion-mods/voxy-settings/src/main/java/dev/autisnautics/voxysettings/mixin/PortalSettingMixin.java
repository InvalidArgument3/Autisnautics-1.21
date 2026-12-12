package dev.autisnautics.voxysettings.mixin;

import dev.autisnautics.voxysettings.Settings;
import me.cortex.voxy.client.compat.ImmPortalsCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Replace both reads, rather than mutating the fork's static final launcher setting. */
@Mixin(targets = "me.cortex.voxy.client.compat.CrossDimPortalManager", remap = false)
public abstract class PortalSettingMixin {
    @Redirect(method = {"requestSecondary", "onMainFrame"},
        at = @At(value = "FIELD", target = "Lme/cortex/voxy/client/compat/ImmPortalsCompat;CROSS_DIM_PORTAL_LODS_ENABLED:Z"),
        remap = false, require = 2)
    private static boolean voxySettings$portalEnabled() {
        return ImmPortalsCompat.PORTAL_LODS_ENABLED && Settings.get().crossDimensionalPortals;
    }
}
