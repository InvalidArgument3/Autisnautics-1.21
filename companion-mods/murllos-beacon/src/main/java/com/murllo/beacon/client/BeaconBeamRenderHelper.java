package com.murllo.beacon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

public final class BeaconBeamRenderHelper {
    private BeaconBeamRenderHelper() {
    }

    public static void renderBeaconBeam(
        PoseStack poseStack, MultiBufferSource bufferSource, ResourceLocation beamLocation,
        float partialTick, float textureScale, long gameTime, int yOffset, int height,
        int color, float beamRadius, float glowRadius, float alpha
    ) {
        if (alpha <= 0.005f || height <= 0) return;
        int opaqueColor = FastColor.ARGB32.opaque(color);
        if (alpha >= 0.995f) {
            BeaconRenderer.renderBeaconBeam(
                poseStack, bufferSource, beamLocation, partialTick, textureScale,
                gameTime, yOffset, height, opaqueColor, beamRadius, glowRadius
            );
            return;
        }
        int beamEnd = yOffset + height;
        poseStack.pushPose();
        poseStack.translate(0.5, 0.0, 0.5);
        float animTime = (float) Math.floorMod(gameTime, 40) + partialTick;
        float scroll = height < 0 ? animTime : -animTime;
        float texVOff = Mth.frac(scroll * 0.2f - (float) Mth.floor(scroll * 0.1f));

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(animTime * 2.25f - 45.0f));
        float coreV2 = -1.0f + texVOff;
        float coreV1 = (float) height * textureScale * (0.5f / beamRadius) + coreV2;
        int coreColor = FastColor.ARGB32.color(Math.max(1, Math.round(255.0f * alpha)), opaqueColor);
        VertexConsumer coreConsumer = bufferSource.getBuffer(RenderType.beaconBeam(beamLocation, true));
        renderPart(
            poseStack.last(), coreConsumer, coreColor, yOffset, beamEnd,
            0.0f, beamRadius, beamRadius, 0.0f, -beamRadius, 0.0f, 0.0f, -beamRadius,
            coreV1, coreV2
        );
        poseStack.popPose();

        float glowV2 = -1.0f + texVOff;
        float glowV1 = (float) height * textureScale + glowV2;
        int glowColor = FastColor.ARGB32.color(Math.max(1, Math.round(32.0f * alpha)), opaqueColor);
        VertexConsumer glowConsumer = bufferSource.getBuffer(RenderType.beaconBeam(beamLocation, true));
        renderPart(
            poseStack.last(), glowConsumer, glowColor, yOffset, beamEnd,
            -glowRadius, -glowRadius, glowRadius, -glowRadius, -glowRadius, glowRadius, glowRadius, glowRadius,
            glowV1, glowV2
        );
        poseStack.popPose();
    }

    private static void renderPart(
        PoseStack.Pose pose, VertexConsumer builder, int color, int beamStart, int beamEnd,
        float wnx, float wnz, float enx, float enz, float wsx, float wsz, float esx, float esz,
        float vv1, float vv2
    ) {
        renderQuad(pose, builder, color, beamStart, beamEnd, wnx, wnz, enx, enz, vv1, vv2);
        renderQuad(pose, builder, color, beamStart, beamEnd, esx, esz, wsx, wsz, vv1, vv2);
        renderQuad(pose, builder, color, beamStart, beamEnd, enx, enz, esx, esz, vv1, vv2);
        renderQuad(pose, builder, color, beamStart, beamEnd, wsx, wsz, wnx, wnz, vv1, vv2);
    }

    private static void renderQuad(
        PoseStack.Pose pose, VertexConsumer builder, int color, int beamStart, int beamEnd,
        float wnx, float wnz, float enx, float enz, float vv1, float vv2
    ) {
        addVertex(pose, builder, color, beamEnd, wnx, wnz, 1.0f, vv1);
        addVertex(pose, builder, color, beamStart, wnx, wnz, 1.0f, vv2);
        addVertex(pose, builder, color, beamStart, enx, enz, 0.0f, vv2);
        addVertex(pose, builder, color, beamEnd, enx, enz, 0.0f, vv1);
    }

    private static void addVertex(
        PoseStack.Pose pose, VertexConsumer builder, int color, int y, float x, float z, float u, float v
    ) {
        builder.addVertex(pose, x, (float) y, z)
            .setColor(color)
            .setUv(u, v)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(0xF000F0)
            .setNormal(pose, 0.0f, 1.0f, 0.0f);
    }
}
