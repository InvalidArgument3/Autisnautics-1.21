package dev.wyseman.ipsablecompat.mixin;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.logging.LogUtils;
import java.nio.ByteBuffer;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL21;
import org.lwjgl.opengl.GL30;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The compatibility renderer's deferred target must accept Iris' depth format. */
@Mixin(targets="qouteall.imm_ptl.core.compat.iris_compatibility.IPIrisHelper", remap=false)
public abstract class IrisFramebufferCopyMixin {
    @Inject(method="newCopyDepthStencil", at=@At("HEAD"), require=1)
    private static void ipsablecompat$matchDepth(RenderTarget from, RenderTarget to, CallbackInfo ci) {
        int bound=GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        int unpack=GL11.glGetInteger(GL21.GL_PIXEL_UNPACK_BUFFER_BINDING);
        int draw=GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        try {
            GL11.glBindTexture(GL11.GL_TEXTURE_2D,from.getDepthTextureId());
            int format=GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D,0,GL11.GL_TEXTURE_INTERNAL_FORMAT);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D,to.getDepthTextureId());
            int old=GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D,0,GL11.GL_TEXTURE_INTERNAL_FORMAT);
            if (format==old) return;
            boolean packed=format==GL30.GL_DEPTH24_STENCIL8 || format==GL30.GL_DEPTH32F_STENCIL8;
            int type=packed ? (format==GL30.GL_DEPTH32F_STENCIL8 ? GL30.GL_FLOAT_32_UNSIGNED_INT_24_8_REV : GL30.GL_UNSIGNED_INT_24_8)
                : (format==GL30.GL_DEPTH_COMPONENT32F ? GL11.GL_FLOAT : GL11.GL_UNSIGNED_INT);
            GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER,0);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D,0,format,to.width,to.height,0,
                packed?GL30.GL_DEPTH_STENCIL:GL11.GL_DEPTH_COMPONENT,type,(ByteBuffer)null);
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER,to.frameBufferId);
            if (!packed) GL30.glFramebufferTexture2D(GL30.GL_DRAW_FRAMEBUFFER,GL30.GL_STENCIL_ATTACHMENT,GL11.GL_TEXTURE_2D,0,0);
            if (GL30.glCheckFramebufferStatus(GL30.GL_DRAW_FRAMEBUFFER)!=GL30.GL_FRAMEBUFFER_COMPLETE)
                throw new IllegalStateException("IP compatibility framebuffer incomplete after matching depth format");
            LogUtils.getLogger().info("[IPSableCompat] Matched compatibility depth texture {} -> {}",Integer.toHexString(old),Integer.toHexString(format));
        } finally {
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER,draw);
            GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER,unpack);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D,bound);
        }
    }

    @Inject(method="copyColor", at=@At("HEAD"), cancellable=true, require=1)
    private static void ipsablecompat$blitColor(RenderTarget from, RenderTarget to, CallbackInfo ci) {
        int read=GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        int draw=GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        boolean scissor=GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        try {
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,from.frameBufferId);
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER,to.frameBufferId);
            GL30.glBlitFramebuffer(0,0,from.width,from.height,0,0,to.width,to.height,GL11.GL_COLOR_BUFFER_BIT,GL11.GL_NEAREST);
        } finally {
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,read);
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER,draw);
            if (scissor) GL11.glEnable(GL11.GL_SCISSOR_TEST);
        }
        ci.cancel();
    }
}
