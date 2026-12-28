package dev.wyseman.packfixes.mixin;

import net.neoforged.neoforge.client.event.InputEvent;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets="com.maxenonyme.createsubmarine.submarine.client.CommandSubClientHandler", remap=false)
abstract class DepthInputMixin {
    @Shadow @Final private static StringBuilder typed;

    // This length check runs only on a press while editing the target.
    @Inject(method="onKey", at=@At(value="INVOKE", target="Ljava/lang/StringBuilder;length()I", ordinal=1))
    private static void sign(InputEvent.Key event, CallbackInfo ci) {
        if (typed.isEmpty() && (event.getKey()==GLFW.GLFW_KEY_MINUS || event.getKey()==GLFW.GLFW_KEY_KP_SUBTRACT))
            typed.append('-');
    }

    @ModifyConstant(method="onKey", constant=@Constant(intValue=4))
    private static int digits(int limit) { return typed.indexOf("-")==0 ? limit+1 : limit; }

    @Inject(method="confirm", at=@At("HEAD"))
    private static void discardBareSign(CallbackInfo ci) {
        if ("-".contentEquals(typed)) typed.setLength(0);
    }
}
