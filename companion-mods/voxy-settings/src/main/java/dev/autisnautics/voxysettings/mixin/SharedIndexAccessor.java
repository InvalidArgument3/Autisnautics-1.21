package dev.autisnautics.voxysettings.mixin;
import me.cortex.voxy.client.core.gl.GlBuffer;
import me.cortex.voxy.client.core.rendering.util.SharedIndexBuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;
@Mixin(targets = "me.cortex.voxy.client.core.rendering.util.SharedIndexBuffer", remap = false)
public interface SharedIndexAccessor {
    @Accessor(value = "indexBuffer", remap = false) GlBuffer voxySettings$buffer();
    @Mutable @Accessor(value = "INSTANCE", remap = false) static void voxySettings$instance(SharedIndexBuffer v) { throw new AssertionError(); }
    @Mutable @Accessor(value = "INSTANCE_BYTE", remap = false) static void voxySettings$byteInstance(SharedIndexBuffer v) { throw new AssertionError(); }
    @Mutable @Accessor(value = "INSTANCE_BB_BYTE", remap = false) static void voxySettings$bbInstance(SharedIndexBuffer v) { throw new AssertionError(); }
    @Invoker(value = "<init>", remap = false) static SharedIndexBuffer voxySettings$newByte(boolean byteIndices) { throw new AssertionError(); }
    @Invoker(value = "<init>", remap = false) static SharedIndexBuffer voxySettings$newBB(boolean byteIndices, boolean bb) { throw new AssertionError(); }
}
