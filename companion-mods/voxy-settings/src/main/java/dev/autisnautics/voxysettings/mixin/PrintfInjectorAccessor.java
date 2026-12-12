package dev.autisnautics.voxysettings.mixin;
import java.util.function.Consumer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(targets = "me.cortex.voxy.client.core.gl.shader.PrintfInjector", remap = false)
public interface PrintfInjectorAccessor {
    @Accessor(value = "callback", remap = false) Consumer<String> voxySettings$callback();
    @Accessor(value = "preRun", remap = false) Runnable voxySettings$preRun();
    @Accessor(value = "bindingIndex", remap = false) int voxySettings$binding();
}
