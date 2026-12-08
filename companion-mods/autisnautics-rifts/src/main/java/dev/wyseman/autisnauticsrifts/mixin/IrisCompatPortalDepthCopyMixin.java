package dev.wyseman.autisnauticsrifts.mixin;

import com.mojang.blaze3d.pipeline.RenderTarget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import qouteall.imm_ptl.core.compat.iris_compatibility.IPIrisHelper;
import qouteall.imm_ptl.core.compat.iris_compatibility.IrisCompatibilityPortalRenderer;

/**
 * Fixes Iris shader depth occlusion in Immersive Portals' {@link IrisCompatibilityPortalRenderer}
 * (active when {@code compatibilityRenderMode: true} + Iris shaders are enabled).
 *
 * <p>{@code IrisCompatibilityPortalRenderer.onBeforeHandRendering} calls
 * {@code IPIrisHelper.newCopyDepthStencil}, which uses {@code GL43C.glCopyImageSubData} and
 * silently fails with {@code GL_INVALID_OPERATION} whenever Iris's main depth texture format
 * ({@code GL_DEPTH_COMPONENT32F} / {@code GL_DEPTH32F_STENCIL8}) differs from
 * {@code deferredBuffer.fb}'s depth format ({@code GL_DEPTH_COMPONENT24}). Leaving
 * {@code deferredBuffer.fb}'s depth at 1.0 causes horizontal dimstack portals to overwrite
 * the entire lower 180-degree hemisphere and block terrain from the current dimension.
 *
 * <p>Redirecting to {@link IPIrisHelper#copyDepthStencil(RenderTarget, RenderTarget, boolean, boolean)}
 * with {@code (true, false)} uses {@code GL30.glBlitFramebuffer(GL_DEPTH_BUFFER_BIT)}, which
 * converts across mismatched depth formats cleanly.
 */
@Mixin(value = IrisCompatibilityPortalRenderer.class, remap = false)
public abstract class IrisCompatPortalDepthCopyMixin {

    @Redirect(
        method = "onBeforeHandRendering",
        at = @At(
            value = "INVOKE",
            target = "Lqouteall/imm_ptl/core/compat/iris_compatibility/IPIrisHelper;newCopyDepthStencil(Lcom/mojang/blaze3d/pipeline/RenderTarget;Lcom/mojang/blaze3d/pipeline/RenderTarget;)V"
        ),
        remap = false,
        require = 0
    )
    private static void autisnautics$blitDepthInsteadOfCopyImage(RenderTarget src, RenderTarget dst) {
        IPIrisHelper.copyDepthStencil(src, dst, true, false);
    }
}
