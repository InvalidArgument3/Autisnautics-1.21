package com.murllo.beacon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Allocation-free beacon beam renderer using unsorted {@link BeaconRenderTypes}
 * and separate core/glow emitters so callers can batch opaque and translucent
 * passes without buffer-flush thrashing.
 */
public final class BeaconBeamRenderHelper {
    private static final float DEG_TO_RAD = (float) (Math.PI / 180.0);

    private BeaconBeamRenderHelper() {
    }

    public static void renderBeaconBeam(
        PoseStack poseStack, MultiBufferSource bufferSource, ResourceLocation beamLocation,
        float partialTick, float textureScale, long gameTime, int yOffset, int height,
        int color, float beamRadius, float glowRadius, float alpha
    ) {
        if (alpha <= 0.005f || height <= 0) return;
        float animTime = (float) Math.floorMod(gameTime, 40) + partialTick;
        boolean coreTranslucent = alpha < 0.995f;
        VertexConsumer coreConsumer = bufferSource.getBuffer(BeaconRenderTypes.get(beamLocation, coreTranslucent));
        renderBeamCore(poseStack.last(), coreConsumer, animTime, textureScale, (float) yOffset, (float) (yOffset + height),
            (float) height, color, beamRadius, alpha);
        VertexConsumer glowConsumer = bufferSource.getBuffer(BeaconRenderTypes.get(beamLocation, true));
        renderBeamGlow(poseStack.last(), glowConsumer, animTime, textureScale, (float) yOffset, (float) (yOffset + height),
            (float) height, color, glowRadius, alpha);
    }

    /** Emits only the spinning inner beam core relative to block origin (adds +0.5 X/Z offset). */
    public static void renderBeamCore(
        PoseStack.Pose pose, VertexConsumer consumer, float animTime, float textureScale,
        float yStart, float yEnd, float height, int color, float beamRadius, float alpha
    ) {
        if (alpha <= 0.005f || height <= 0.0f) return;
        float scroll = height < 0.0f ? animTime : -animTime;
        float texVOff = Mth.frac(scroll * 0.2f - (float) Mth.floor(scroll * 0.1f));
        float coreV2 = -1.0f + texVOff;
        float coreV1 = height * textureScale * (0.5f / beamRadius) + coreV2;
        int opaqueColor = FastColor.ARGB32.opaque(color);
        int coreColor = alpha < 0.995f
            ? FastColor.ARGB32.color(Math.max(1, Math.round(255.0f * alpha)), opaqueColor)
            : opaqueColor;

        float spinRad = (animTime * 2.25f - 45.0f) * DEG_TO_RAD;
        float sc = Mth.cos(spinRad);
        float ss = Mth.sin(spinRad);
        // Rotated diamond corners around Y: (0,r)->(r*ss, r*sc), (r,0)->(r*sc, -r*ss), (-r,0)->(-r*sc, r*ss), (0,-r)->(-r*ss, -r*sc)
        float rsc = beamRadius * sc;
        float rss = beamRadius * ss;
        renderPartTransformed(
            pose, consumer, coreColor, 0.5f, 0.5f, yStart, yEnd,
            rss, rsc, rsc, -rss, -rsc, rss, -rss, -rsc,
            coreV1, coreV2
        );
    }

    /** Emits only the outer translucent glow prism relative to block origin (adds +0.5 X/Z offset). */
    public static void renderBeamGlow(
        PoseStack.Pose pose, VertexConsumer consumer, float animTime, float textureScale,
        float yStart, float yEnd, float height, int color, float glowRadius, float alpha
    ) {
        if (alpha <= 0.005f || height <= 0.0f) return;
        float scroll = height < 0.0f ? animTime : -animTime;
        float texVOff = Mth.frac(scroll * 0.2f - (float) Mth.floor(scroll * 0.1f));
        float glowV2 = -1.0f + texVOff;
        float glowV1 = height * textureScale + glowV2;
        int opaqueColor = FastColor.ARGB32.opaque(color);
        int glowColor = FastColor.ARGB32.color(Math.max(1, Math.round(32.0f * alpha)), opaqueColor);
        renderPartTransformed(
            pose, consumer, glowColor, 0.5f, 0.5f, yStart, yEnd,
            -glowRadius, -glowRadius, glowRadius, -glowRadius, -glowRadius, glowRadius, glowRadius, glowRadius,
            glowV1, glowV2
        );
    }

    private static void renderPartTransformed(
        PoseStack.Pose pose, VertexConsumer builder, int color,
        float centerX, float centerZ, float yStart, float yEnd,
        float wnx, float wnz, float enx, float enz, float wsx, float wsz, float esx, float esz,
        float vv1, float vv2
    ) {
        Matrix4f m = pose.pose();
        float m00 = m.m00(), m01 = m.m01(), m02 = m.m02();
        float m10 = m.m10(), m11 = m.m11(), m12 = m.m12();
        float m20 = m.m20(), m21 = m.m21(), m22 = m.m22();
        float m30 = m.m30() + m00 * centerX + m20 * centerZ;
        float m31 = m.m31() + m01 * centerX + m21 * centerZ;
        float m32 = m.m32() + m02 * centerX + m22 * centerZ;
        Matrix3f nm = pose.normal();
        float nx = nm.m10(), ny = nm.m11(), nz = nm.m12();

        renderQuad(builder, color, yStart, yEnd, wnx, wnz, enx, enz, vv1, vv2, m00, m01, m02, m10, m11, m12, m20, m21, m22, m30, m31, m32, nx, ny, nz);
        renderQuad(builder, color, yStart, yEnd, esx, esz, wsx, wsz, vv1, vv2, m00, m01, m02, m10, m11, m12, m20, m21, m22, m30, m31, m32, nx, ny, nz);
        renderQuad(builder, color, yStart, yEnd, enx, enz, esx, esz, vv1, vv2, m00, m01, m02, m10, m11, m12, m20, m21, m22, m30, m31, m32, nx, ny, nz);
        renderQuad(builder, color, yStart, yEnd, wsx, wsz, wnx, wnz, vv1, vv2, m00, m01, m02, m10, m11, m12, m20, m21, m22, m30, m31, m32, nx, ny, nz);
    }

    private static void renderQuad(
        VertexConsumer builder, int color, float yStart, float yEnd,
        float x1, float z1, float x2, float z2, float vv1, float vv2,
        float m00, float m01, float m02, float m10, float m11, float m12,
        float m20, float m21, float m22, float m30, float m31, float m32,
        float nx, float ny, float nz
    ) {
        addVertex(builder, color, x1, yEnd, z1, 1.0f, vv1, m00, m01, m02, m10, m11, m12, m20, m21, m22, m30, m31, m32, nx, ny, nz);
        addVertex(builder, color, x1, yStart, z1, 1.0f, vv2, m00, m01, m02, m10, m11, m12, m20, m21, m22, m30, m31, m32, nx, ny, nz);
        addVertex(builder, color, x2, yStart, z2, 0.0f, vv2, m00, m01, m02, m10, m11, m12, m20, m21, m22, m30, m31, m32, nx, ny, nz);
        addVertex(builder, color, x2, yEnd, z2, 0.0f, vv1, m00, m01, m02, m10, m11, m12, m20, m21, m22, m30, m31, m32, nx, ny, nz);
    }

    private static void addVertex(
        VertexConsumer builder, int color, float x, float y, float z, float u, float v,
        float m00, float m01, float m02, float m10, float m11, float m12,
        float m20, float m21, float m22, float m30, float m31, float m32,
        float nx, float ny, float nz
    ) {
        float tx = m00 * x + m10 * y + m20 * z + m30;
        float ty = m01 * x + m11 * y + m21 * z + m31;
        float tz = m02 * x + m12 * y + m22 * z + m32;
        builder.addVertex(tx, ty, tz, color, u, v, OverlayTexture.NO_OVERLAY, 0xF000F0, nx, ny, nz);
    }
}
