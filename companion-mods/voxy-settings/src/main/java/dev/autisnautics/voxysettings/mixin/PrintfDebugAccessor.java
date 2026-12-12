package dev.autisnautics.voxysettings.mixin;
import me.cortex.voxy.client.core.gl.shader.PrintfInjector;
import me.cortex.voxy.client.core.gl.shader.IShaderProcessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(targets = "me.cortex.voxy.client.core.rendering.util.PrintfDebugUtil", remap = false)
public interface PrintfDebugAccessor {
    @Mutable @Accessor(value = "PRINTF_object", remap = false) static void voxySettings$object(PrintfInjector v) { throw new AssertionError(); }
    @Mutable @Accessor(value = "PRINTF_processor", remap = false) static void voxySettings$processor(IShaderProcessor v) { throw new AssertionError(); }
}
