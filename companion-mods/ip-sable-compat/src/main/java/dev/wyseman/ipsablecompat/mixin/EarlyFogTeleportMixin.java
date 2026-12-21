package dev.wyseman.ipsablecompat.mixin;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import qouteall.imm_ptl.core.render.context_management.FogRendererContext;

/** A server teleport can arrive before the first world-render update. */
@Mixin(value = FogRendererContext.class, remap = false)
public abstract class EarlyFogTeleportMixin {
    @Inject(method = "onPlayerTeleport", at = @At("HEAD"), require = 1)
    private static void ipsablecompat$initializeSource(ResourceKey<Level> from, ResourceKey<Level> to, CallbackInfo ci) {
        var manager = FogRendererContext.swappingManager;
        if (((FogSwapAccessor)manager).ipsablecompat$getOuterDimension() == null) manager.setOuterDimension(from);
    }
}
