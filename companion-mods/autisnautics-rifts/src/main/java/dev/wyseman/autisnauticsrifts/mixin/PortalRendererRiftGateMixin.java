package dev.wyseman.autisnauticsrifts.mixin;

import dev.wyseman.autisnauticsrifts.RiftConfig;
import java.util.function.Supplier;
import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import qouteall.imm_ptl.core.portal.Portal;
import qouteall.imm_ptl.core.portal.global_portals.VerticalConnectingPortal;
import qouteall.imm_ptl.core.render.TransformationManager;
import qouteall.imm_ptl.core.render.renderer.PortalRenderer;

/**
 * Skips client-side rendering of a DimStack {@link VerticalConnectingPortal} when
 * the destination dimension has no loaded chunks near the camera (which happens
 * automatically whenever the server's rift-proximity gate keeps that dimension
 * unloaded). Avoids wasted portal render passes and void-plane artifacts when
 * mining near bedrock away from rifts.
 */
@Mixin(value = PortalRenderer.class, remap = false)
public class PortalRendererRiftGateMixin {
    @Inject(
        method = "shouldSkipRenderingPortal",
        at = @At("HEAD"),
        cancellable = true,
        remap = false,
        require = 0
    )
    private static void autisnautics$skipUnloadedDimStackPortal(
        Portal portal,
        Supplier<Frustum> frustumSupplier,
        CallbackInfoReturnable<Boolean> cir
    ) {
        if (!(portal instanceof VerticalConnectingPortal)) {
            return;
        }
        if (!RiftConfig.RIFT_ONLY_PORTAL_LOADING.get() || !RiftConfig.SKIP_CLIENT_RENDER_WITHOUT_CHUNKS.get()) {
            return;
        }

        Level destWorld = portal.getDestinationWorld();
        if (!(destWorld instanceof ClientLevel clientDest)) {
            cir.setReturnValue(true);
            return;
        }

        Vec3 cameraPos = TransformationManager.getIsometricAdjustedCameraPos();
        Vec3 destPos = portal.transformPoint(cameraPos);
        int cx = SectionPos.blockToSectionCoord(destPos.x);
        int cz = SectionPos.blockToSectionCoord(destPos.z);

        ClientChunkCache chunkSource = clientDest.getChunkSource();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (chunkSource.hasChunk(cx + dx, cz + dz)) {
                    return;
                }
            }
        }
        cir.setReturnValue(true);
    }
}
