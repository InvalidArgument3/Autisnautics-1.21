package dev.wyseman.ipsablecompat.mixin;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import qouteall.imm_ptl.core.render.context_management.StaticFieldsSwappingManager;
@Mixin(value=StaticFieldsSwappingManager.class, remap=false)
public interface FogSwapAccessor {
    @Accessor("outerDimension") ResourceKey<Level> ipsablecompat$getOuterDimension();
}
