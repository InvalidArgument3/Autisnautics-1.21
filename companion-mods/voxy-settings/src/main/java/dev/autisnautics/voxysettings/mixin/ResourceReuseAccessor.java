package dev.autisnautics.voxysettings.mixin;
import java.util.ArrayList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(targets = "me.cortex.voxy.client.core.RenderResourceReuse", remap = false)
public interface ResourceReuseAccessor {
    @Accessor(value = "MODEL_TEXTURE_CACHE", remap = false) static ArrayList<?> voxySettings$atlases() { throw new AssertionError(); }
    @Accessor(value = "GEOMETRY_BUFFER_CACHE", remap = false) static ArrayList<?> voxySettings$geometry() { throw new AssertionError(); }
}
