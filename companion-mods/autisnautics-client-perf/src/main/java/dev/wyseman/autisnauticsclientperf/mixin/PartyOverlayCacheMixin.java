package dev.wyseman.autisnauticsclientperf.mixin;

import com.cobblemon.mod.common.client.CobblemonClient;
import com.cobblemon.mod.common.client.gui.PartyOverlay;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Caches Cobblemon's PartyOverlay (which otherwise re-renders up to 6 full 3D Pokemon models
 * and forces HUD batch flushes every frame) into an offscreen TextureTarget refreshed at 4 Hz
 * (every 5 ticks) and immediately on selected-slot change, resize, or battle/screen transitions.
 */
@Mixin(value = PartyOverlay.class, remap = false)
public abstract class PartyOverlayCacheMixin {

    @Unique
    private static final long AUTISNAUTICS$REFRESH_INTERVAL_TICKS = 5L;

    @Unique
    private TextureTarget autisnautics$cacheFbo;

    @Unique
    private int autisnautics$cacheW = -1;

    @Unique
    private int autisnautics$cacheH = -1;

    @Unique
    private long autisnautics$lastBakeTick = Long.MIN_VALUE;

    @Unique
    private int autisnautics$lastSelectedSlot = Integer.MIN_VALUE;

    @Unique
    private boolean autisnautics$reentrant = false;

    @Inject(
        method = "render(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V",
        at = @At("HEAD"),
        cancellable = true
    )
    private void autisnautics$cachedPartyOverlay(GuiGraphics guiGraphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        if (this.autisnautics$reentrant) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.level == null || mc.options.hideGui) {
            return;
        }
        // Bypass cache during battles or when a GUI screen is open so transitions stay instant.
        if (mc.screen != null || CobblemonClient.INSTANCE.getBattle() != null) {
            this.autisnautics$lastBakeTick = Long.MIN_VALUE;
            return;
        }

        int w = mc.getWindow().getWidth();
        int h = mc.getWindow().getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }

        boolean needsBake = false;
        if (this.autisnautics$cacheFbo == null || this.autisnautics$cacheW != w || this.autisnautics$cacheH != h) {
            if (this.autisnautics$cacheFbo != null) {
                this.autisnautics$cacheFbo.destroyBuffers();
            }
            this.autisnautics$cacheFbo = new TextureTarget(w, h, true, Minecraft.ON_OSX);
            this.autisnautics$cacheFbo.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
            this.autisnautics$cacheW = w;
            this.autisnautics$cacheH = h;
            needsBake = true;
        }

        long gameTime = mc.level.getGameTime();
        int selectedSlot = CobblemonClient.INSTANCE.getStorage().getSelectedSlot();
        long elapsed = gameTime - this.autisnautics$lastBakeTick;
        if (selectedSlot != this.autisnautics$lastSelectedSlot
                || elapsed < 0L
                || elapsed >= AUTISNAUTICS$REFRESH_INTERVAL_TICKS) {
            needsBake = true;
        }

        // Flush any pending ImmediatelyFast/vanilla HUD geometry before touching FBO state.
        guiGraphics.flush();

        if (needsBake) {
            RenderTarget mainTarget = mc.getMainRenderTarget();
            this.autisnautics$cacheFbo.clear(Minecraft.ON_OSX);
            this.autisnautics$cacheFbo.bindWrite(true);
            this.autisnautics$reentrant = true;
            try {
                ((PartyOverlay) (Object) this).render(guiGraphics, deltaTracker);
                guiGraphics.flush();
            } finally {
                this.autisnautics$reentrant = false;
                mainTarget.bindWrite(true);
            }
            this.autisnautics$lastBakeTick = gameTime;
            this.autisnautics$lastSelectedSlot = selectedSlot;
        }

        // Blit the cached transparent overlay texture onto the main framebuffer.
        int scaledW = mc.getWindow().getGuiScaledWidth();
        int scaledH = mc.getWindow().getGuiScaledHeight();
        Matrix4f mat = guiGraphics.pose().last().pose();

        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.setShaderTexture(0, this.autisnautics$cacheFbo.getColorTextureId());

        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        bb.addVertex(mat, 0.0F, (float) scaledH, 0.0F).setUv(0.0F, 0.0F);
        bb.addVertex(mat, (float) scaledW, (float) scaledH, 0.0F).setUv(1.0F, 0.0F);
        bb.addVertex(mat, (float) scaledW, 0.0F, 0.0F).setUv(1.0F, 1.0F);
        bb.addVertex(mat, 0.0F, 0.0F, 0.0F).setUv(0.0F, 1.0F);
        BufferUploader.drawWithShader(bb.buildOrThrow());

        RenderSystem.enableDepthTest();
        ci.cancel();
    }
}
