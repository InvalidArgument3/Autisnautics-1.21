package dev.wyseman.autisnauticsrifts.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * #214: createaeronauticscurios's ClientKeyInputHandler.isAnyOtherKeyDown() loops
 * over GLFW keys 32..348 and silently blocks the Linked Typewriter remote-use hotkey
 * whenever any other key (W/A/S/D, Shift, Sprint, Ctrl, Alt) is held down.
 */
@Mixin(targets = "com.titammods.aeronautics_curios_compat.event.client.ClientKeyInputHandler", remap = false)
public class TypewriterHotkeyGuardMixin {
    @Inject(method = "isAnyOtherKeyDown", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void autisnautics$allowRemoteUseWhileMoving(CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(false);
    }
}
