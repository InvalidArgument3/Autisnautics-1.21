package dev.wyseman.portallinker.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.wyseman.portallinker.Links;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import qouteall.imm_ptl.core.compat.ship_portals.IPShipPortalAnchors;
import qouteall.imm_ptl.core.portal.Portal;
import qouteall.imm_ptl.core.portal.nether_portal.BlockPortalShape;
import qouteall.imm_ptl.core.portal.nether_portal.BreakablePortalEntity;
import qouteall.imm_ptl.core.portal.nether_portal.GeneralBreakablePortal;

@Mixin(value = IPShipPortalAnchors.class, remap = false)
public abstract class ShipShapeMixin {
    // A ship can back out of a crossing. Preserve only the faces owned by a live Linker pair.
    @WrapWithCondition(method = "shatterCarriedPortals", at = @At(value = "INVOKE",
            target = "Lqouteall/imm_ptl/core/compat/ship_portals/IPShipPortalAnchors;shatterNow("
                    + "Lqouteall/imm_ptl/core/portal/Portal;Ljava/lang/String;)V"))
    private static boolean portalLinker$shouldShatter(Portal holder, String reason) {
        if (!(holder instanceof GeneralBreakablePortal face && holder.level() instanceof ServerLevel level)) return true;
        var link = Links.get(level.getServer()).linkFor(face);
        return link == null || !link.owns(face);
    }

    // IP computes the authoritative block transform for assembly, transfer and disassembly.
    @Inject(method = "setShipSideShape", at = @At("TAIL"))
    private static void portalLinker$moveFrame(BreakablePortalEntity face, BlockPortalShape shape, CallbackInfo ci) {
        if (face instanceof GeneralBreakablePortal && face.level() instanceof ServerLevel level) {
            Links.get(level.getServer()).moveFrame(level, face.getUUID(), shape);
        }
    }

    // Match the assembly check when the same link returns to a distant ground frame.
    @Redirect(method = "moveNetherMount", at = @At(value = "INVOKE",
            target = "Lqouteall/imm_ptl/core/compat/sable_integration/IPSableCompatHelper;isPlotSpacePosition(DD)Z"))
    private static boolean portalLinker$destinationPlot(double x, double z, @Local(argsOnly = true) ServerLevel level) {
        return SubLevelContainer.getContainer(level).inBounds(BlockPos.containing(x, 0, z));
    }
}
