package dev.wyseman.autisnauticsrifts.mixin;

import dev.wyseman.autisnauticsrifts.RiftPortalProximity;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import qouteall.imm_ptl.core.chunk_loading.ChunkVisibility;
import qouteall.imm_ptl.core.portal.Portal;
import qouteall.imm_ptl.core.portal.global_portals.VerticalConnectingPortal;

/**
 * Gates Immersive Portals' DimStack {@link VerticalConnectingPortal} chunk loading
 * by horizontal proximity to actual dimensional rifts. Players mining near bedrock
 * or exploring far from rifts will not force-load neighboring dimensions.
 */
@Mixin(value = ChunkVisibility.class, remap = false)
public class ChunkVisibilityRiftGateMixin {
    @Inject(
        method = "getNearbyPortals",
        at = @At("RETURN"),
        cancellable = true,
        remap = false,
        require = 0
    )
    private static void autisnautics$filterDimStackPortalsByRiftProximity(
        ServerLevel world,
        Vec3 pos,
        Predicate<Portal> predicate,
        int radiusChunks,
        int radiusChunksForGlobalPortals,
        CallbackInfoReturnable<List<Portal>> cir
    ) {
        List<Portal> portals = cir.getReturnValue();
        if (portals == null || portals.isEmpty()) {
            return;
        }

        List<Portal> filtered = null;
        for (int i = 0; i < portals.size(); i++) {
            Portal p = portals.get(i);
            boolean keep = !(p instanceof VerticalConnectingPortal)
                || RiftPortalProximity.shouldLoadPortal(world, pos, p);
            if (!keep) {
                if (filtered == null) {
                    filtered = new ArrayList<>(portals.size() - 1);
                    for (int j = 0; j < i; j++) {
                        filtered.add(portals.get(j));
                    }
                }
            } else if (filtered != null) {
                filtered.add(p);
            }
        }

        if (filtered != null) {
            cir.setReturnValue(filtered);
        }
    }
}
