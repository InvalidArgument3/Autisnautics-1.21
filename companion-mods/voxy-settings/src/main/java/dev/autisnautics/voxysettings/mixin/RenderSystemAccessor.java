package dev.autisnautics.voxysettings.mixin;
import me.cortex.voxy.client.core.rendering.hierachical.AsyncNodeManager;
import me.cortex.voxy.client.core.rendering.section.geometry.IGeometryData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(targets = "me.cortex.voxy.client.core.VoxyRenderSystem", remap = false)
public interface RenderSystemAccessor {
    @Accessor(value = "nodeManager", remap = false) AsyncNodeManager voxySettings$nodes();
    @Accessor(value = "geometryData", remap = false) IGeometryData voxySettings$geometry();
}
