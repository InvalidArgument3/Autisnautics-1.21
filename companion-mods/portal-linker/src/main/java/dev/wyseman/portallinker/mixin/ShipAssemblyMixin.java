package dev.wyseman.portallinker.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import qouteall.imm_ptl.core.compat.sable_integration.IPShipPortalAssemblyGuard;

@Mixin(value = IPShipPortalAssemblyGuard.class, remap = false)
public abstract class ShipAssemblyMixin {
    // IP's distance heuristic skips the world portal scan on ordinary land beyond 1.6M.
    @Redirect(method = "onBlocksMoving", at = @At(value = "INVOKE",
            target = "Lqouteall/imm_ptl/core/compat/sable_integration/IPSableCompatHelper;isPlotSpacePosition(DD)Z"))
    private static boolean portalLinker$sourcePlot(double x, double z, @Local(argsOnly = true) ServerLevel level) {
        return SubLevelContainer.getContainer(level).inBounds(BlockPos.containing(x, 0, z));
    }
}
