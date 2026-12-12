package dev.autisnautics.voxysettings.mixin;
import me.cortex.voxy.client.core.gl.GlPersistentMappedBuffer;
import me.cortex.voxy.client.core.rendering.util.DownloadStream;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(targets = "me.cortex.voxy.client.core.rendering.util.DownloadStream", remap = false)
public interface DownloadStreamAccessor {
    @Mutable @Accessor(value = "INSTANCE", remap = false) static void voxySettings$instance(DownloadStream value) { throw new AssertionError(); }
    @Accessor(value = "downloadBuffer", remap = false) GlPersistentMappedBuffer voxySettings$buffer();
}
