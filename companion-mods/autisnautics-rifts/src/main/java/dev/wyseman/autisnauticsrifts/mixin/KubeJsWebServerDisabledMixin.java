package dev.wyseman.autisnauticsrifts.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * #145: the shipped pack must never run KubeJS's local web server. Deleting
 * {@code kubejs/config/web_server.json} is not enough on its own: javap on
 * kubejs-neoforge-2101.7.2-build.381 shows {@code WebServerProperties.load()}
 * reads {@code enabled} with a default of {@code true} (iconst_1), port 61423,
 * and generates random auth when absent, so an absent file regenerates enabled
 * at runtime. Forcing the field off at RETURN of load() is sufficient because
 * every consumer reads the singleton via {@code WebServerProperties.get()}
 * after load() has run (including on reload(), which constructs a fresh
 * instance and thus re-runs load()); no path reads the field before load().
 * The tinyserver accept loop that busy-spins a core only starts when enabled.
 */
@Mixin(targets = "dev.latvian.mods.kubejs.web.WebServerProperties", remap = false)
public abstract class KubeJsWebServerDisabledMixin {
    @Shadow
    public boolean enabled;

    @Inject(method = "load()V", at = @At("RETURN"), remap = false, require = 0)
    private void autisnautics$forceWebServerDisabled(CallbackInfo ci) {
        this.enabled = false;
    }
}
