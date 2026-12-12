package dev.autisnautics.voxysettings.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(targets = "me.cortex.voxy.client.core.rendering.section.geometry.BasicSectionGeometryData", remap = false)
public interface GeometryDataAccessor {
    @Accessor(value = "sparseCommitment", remap = false) long voxySettings$committed();
}
