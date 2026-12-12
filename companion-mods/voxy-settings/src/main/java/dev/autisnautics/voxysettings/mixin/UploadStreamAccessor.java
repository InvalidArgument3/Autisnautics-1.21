package dev.autisnautics.voxysettings.mixin;
import java.util.Deque;
import me.cortex.voxy.client.core.gl.GlPersistentMappedBuffer;
import me.cortex.voxy.client.core.rendering.util.UploadStream;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(targets = "me.cortex.voxy.client.core.rendering.util.UploadStream", remap = false)
public interface UploadStreamAccessor {
    @Mutable @Accessor(value = "INSTANCE", remap = false) static void voxySettings$instance(UploadStream value) { throw new AssertionError(); }
    @Accessor(value = "uploadBuffer", remap = false) GlPersistentMappedBuffer voxySettings$buffer();
    @Accessor(value = "uploadList", remap = false) Deque<?> voxySettings$pending();
    @Accessor(value = "frames", remap = false) Deque<?> voxySettings$frames();
}
