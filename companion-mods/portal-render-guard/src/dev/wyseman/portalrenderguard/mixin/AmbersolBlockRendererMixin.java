package dev.wyseman.portalrenderguard.mixin;

import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.server.block.blockentity.AmbersolBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import qouteall.imm_ptl.core.render.context_management.PortalRendering;

/**
 * Prevents nested Immersive Portals render passes from populating or clearing
 * {@code AmbersolBlockRenderer}'s static {@code allOnScreen} batch before the
 * primary world's {@code AFTER_TRANSLUCENT_BLOCKS} stage runs, and ensures
 * the {@code ambersol_shine} buffer flushes cleanly at the end of the batch.
 */
@Mixin(targets = "com.github.alexmodguy.alexscaves.client.render.blockentity.AmbersolBlockRenderer", remap = false)
public abstract class AmbersolBlockRendererMixin {
    @Inject(
        method = "render(Lcom/github/alexmodguy/alexscaves/server/block/blockentity/AmbersolBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
        at = @At("HEAD"),
        cancellable = true
    )
    private void portalrenderguard$skipInPortalPass(
        AmbersolBlockEntity entity,
        float partialTick,
        PoseStack poseStack,
        MultiBufferSource bufferSource,
        int packedLight,
        int packedOverlay,
        CallbackInfo ci
    ) {
        if (PortalRendering.isRendering()) {
            ci.cancel();
        }
    }

    @Inject(method = "renderEntireBatch", at = @At("HEAD"), cancellable = true)
    private static void portalrenderguard$skipBatchInPortalPass(
        LevelRenderer levelRenderer,
        PoseStack poseStack,
        int renderTick,
        Camera camera,
        float partialTick,
        CallbackInfo ci
    ) {
        if (PortalRendering.isRendering()) {
            ci.cancel();
        }
    }

    @Inject(method = "renderEntireBatch", at = @At("RETURN"))
    private static void portalrenderguard$flushBatch(
        LevelRenderer levelRenderer,
        PoseStack poseStack,
        int renderTick,
        Camera camera,
        float partialTick,
        CallbackInfo ci
    ) {
        Minecraft.getInstance().renderBuffers().bufferSource().endBatch(ACRenderTypes.getAmbersolShine());
    }

    public boolean shouldRenderOffScreen(BlockEntity entity) {
        return true;
    }
}
