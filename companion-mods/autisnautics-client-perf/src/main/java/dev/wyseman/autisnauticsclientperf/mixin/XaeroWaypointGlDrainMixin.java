package dev.wyseman.autisnauticsclientperf.mixin;

import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Drains stale pre-existing OpenGL errors (such as GL_INVALID_VALUE 1281 emitted during startup
 * by other mods) before Xaero's World Map calls OpenGLException.checkGLError() on entry to
 * WaypointSymbolCreator.createCharSymbol(). Real GL errors raised by Xaero itself still throw.
 */
@Mixin(targets = "xaero.map.mods.gui.WaypointSymbolCreator", remap = false)
public abstract class XaeroWaypointGlDrainMixin {

    @Inject(method = "createCharSymbol", at = @At("HEAD"))
    private void autisnautics$drainStaleGlErrors(CallbackInfoReturnable<?> cir) {
        for (int i = 0; i < 32; i++) {
            if (GL11.glGetError() == GL11.GL_NO_ERROR) {
                break;
            }
        }
    }
}
