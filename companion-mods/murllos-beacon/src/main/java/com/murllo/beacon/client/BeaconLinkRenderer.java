package com.murllo.beacon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.murllo.beacon.api.BeaconHooks;
import com.murllo.beacon.network.SyncBeaconBeamsPayload;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Renders luminous sky-arc beams connecting pairs of active, non-paused beacons within
 * combined reach (radiusA + radiusB), updating live frame-by-frame for moving/tilted
 * Sable grids and remaining compatible with Iris/Complementary shaders and Voxy LODs.
 */
public final class BeaconLinkRenderer {
    private static final double MIN_LINK_DISTANCE = 2.0;
    private static final double ANCHOR_UP_OFFSET = 3.0;
    private static final double SHELL_K = 2400.0;

    private BeaconLinkRenderer() {
    }

    public static void renderLinks(
        PoseStack poseStack,
        MultiBufferSource bufferSource,
        ClientLevel level,
        List<SyncBeaconBeamsPayload.BeamEntry> beams,
        double camX,
        double camY,
        double camZ,
        int loadedRadius,
        float effectiveFar,
        float partialTicks,
        double worldTimeSec
    ) {
        if (!BeaconClientConfig.get().interBeaconLinksEnabled || beams.size() < 2) {
            return;
        }
        int n = beams.size();
        BeaconHooks.ClientBeaconTransform[] transforms = new BeaconHooks.ClientBeaconTransform[n];
        float[] alphas = new float[n];
        for (int i = 0; i < n; i++) {
            SyncBeaconBeamsPayload.BeamEntry b = beams.get(i);
            if (b.paused()) {
                continue;
            }
            BeaconHooks.ClientBeaconTransform tx = ClientBeaconBeams.resolveTransform(level, b.pos(), b, partialTicks);
            transforms[i] = tx;
            double hDist = Math.hypot(tx.worldBase().x - camX, tx.worldBase().z - camZ);
            alphas[i] = ClientBeaconBeams.getVisibilityAlpha(hDist, loadedRadius, b.radius());
        }

        PoseStack.Pose pose = poseStack.last();
        double dProj = Math.max(48.0, (double) effectiveFar * 0.64);
        double dMax = Math.max(dProj + 16.0, (double) effectiveFar * 0.84);
        float scrollOffset = (float) (-worldTimeSec * 1.4);

        for (int i = 0; i < n; i++) {
            if (transforms[i] == null) continue;
            SyncBeaconBeamsPayload.BeamEntry beamA = beams.get(i);
            BeaconHooks.ClientBeaconTransform txA = transforms[i];
            for (int j = i + 1; j < n; j++) {
                if (transforms[j] == null) continue;
                SyncBeaconBeamsPayload.BeamEntry beamB = beams.get(j);
                BeaconHooks.ClientBeaconTransform txB = transforms[j];

                double combinedReach = (double) Math.max(0, beamA.radius()) + (double) Math.max(0, beamB.radius());
                if (combinedReach <= MIN_LINK_DISTANCE) continue;

                double worldDist = txA.worldBase().distanceTo(txB.worldBase());
                if (worldDist < MIN_LINK_DISTANCE || worldDist > combinedReach) {
                    continue;
                }

                float pairAlpha = Math.max(alphas[i], alphas[j]);
                double fadeStart = combinedReach * 0.85;
                if (worldDist > fadeStart) {
                    double u = Mth.clamp((combinedReach - worldDist) / Math.max(1.0, combinedReach - fadeStart), 0.0, 1.0);
                    pairAlpha *= (float) (u * u * (3.0 - 2.0 * u));
                }
                if (pairAlpha <= 0.01f) {
                    continue;
                }

                Vec3 upA = txA.upVector().lengthSqr() > 1.0E-6 ? txA.upVector().normalize() : new Vec3(0.0, 1.0, 0.0);
                Vec3 upB = txB.upVector().lengthSqr() > 1.0E-6 ? txB.upVector().normalize() : new Vec3(0.0, 1.0, 0.0);
                Vec3 p0 = txA.worldBase().add(upA.scale(ANCHOR_UP_OFFSET));
                Vec3 p3 = txB.worldBase().add(upB.scale(ANCHOR_UP_OFFSET));

                double archHeight = Math.min(220.0, Math.max(6.5, worldDist * 0.30));
                Vec3 span = p3.subtract(p0);
                Vec3 p1 = p0.add(upA.scale(archHeight * 0.78)).add(span.scale(0.18));
                Vec3 p2 = p3.add(upB.scale(archHeight * 0.78)).subtract(span.scale(0.18));

                int segments = Mth.clamp((int) Math.ceil(worldDist / 2.5), 18, 44);
                Vec3[] projPts = new Vec3[segments + 1];
                double[] scaleAt = new double[segments + 1];
                double[] distAt = new double[segments + 1];

                for (int s = 0; s <= segments; s++) {
                    double t = (double) s / (double) segments;
                    Vec3 worldPt = evalCubic(p0, p1, p2, p3, t);
                    double rx = worldPt.x - camX;
                    double ry = worldPt.y - camY;
                    double rz = worldPt.z - camZ;
                    double dist = Math.sqrt(rx * rx + ry * ry + rz * rz);
                    double scale = 1.0;
                    if (dist > dProj) {
                        double dRender = dProj + (dMax - dProj) * ((dist - dProj) / (dist - dProj + SHELL_K));
                        scale = Math.min(1.0, dRender / Math.max(1.0, dist));
                    }
                    projPts[s] = new Vec3(rx * scale, ry * scale, rz * scale);
                    scaleAt[s] = scale;
                    distAt[s] = dist;
                }

                // Precompute parallel-transport frames once so core & glow passes share identical geometry
                // without interleaving MultiBufferSource.getBuffer(...) calls on the shared buffer!
                Vec3[] rights = new Vec3[segments + 1];
                Vec3[] orthos = new Vec3[segments + 1];
                Vec3 prevRight = null;
                for (int s = 0; s < segments; s++) {
                    Vec3 segVec = projPts[s + 1].subtract(projPts[s]);
                    double segLen = segVec.length();
                    Vec3 dir = segLen > 1.0E-5 ? segVec.scale(1.0 / segLen) : new Vec3(0.0, 1.0, 0.0);
                    Vec3 right;
                    if (prevRight == null) {
                        Vec3 ref = Math.abs(dir.y) < 0.92 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.0, 0.0);
                        right = dir.cross(ref).normalize();
                    } else {
                        Vec3 projected = prevRight.subtract(dir.scale(prevRight.dot(dir)));
                        if (projected.lengthSqr() < 1.0E-6) {
                            Vec3 ref = Math.abs(dir.y) < 0.92 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.0, 0.0);
                            right = dir.cross(ref).normalize();
                        } else {
                            right = projected.normalize();
                        }
                    }
                    Vec3 ortho = dir.cross(right).normalize();
                    if (s == 0) {
                        rights[0] = right;
                        orthos[0] = ortho;
                    }
                    rights[s + 1] = right;
                    orthos[s + 1] = ortho;
                    prevRight = right;
                }

                int colorA = FastColor.ARGB32.opaque(beamA.color());
                int colorB = FastColor.ARGB32.opaque(beamB.color());
                boolean coreTranslucent = pairAlpha < 0.995f;
                double vScale = Math.max(4.0, worldDist * 0.35);

                // Pass 1: Solid opaque (or alpha-faded) luminous core
                VertexConsumer coreBuf = bufferSource.getBuffer(RenderType.beaconBeam(BeaconRenderer.BEAM_LOCATION, coreTranslucent));
                for (int s = 0; s < segments; s++) {
                    double t0 = (double) s / (double) segments;
                    double t1 = (double) (s + 1) / (double) segments;
                    double tMid = 0.5 * (t0 + t1);
                    double pulse = 0.5 + 0.5 * Math.sin(Math.PI * 2.0 * (tMid * 2.0 - worldTimeSec * 0.65));
                    float coreWidthScale = (float) (1.0 + 0.22 * pulse);
                    float distScale0 = (float) (Math.max(1.0, distAt[s] / 88.0) * scaleAt[s]);
                    float distScale1 = (float) (Math.max(1.0, distAt[s + 1] / 88.0) * scaleAt[s + 1]);
                    float coreR0 = 0.16f * coreWidthScale * distScale0;
                    float coreR1 = 0.16f * coreWidthScale * distScale1;

                    int baseRgb = lerpColor(colorA, colorB, (float) tMid, (float) (0.22 + 0.22 * pulse));
                    int coreAlpha = coreTranslucent ? Math.max(1, Math.round(255.0f * pairAlpha)) : 255;
                    int coreColor = FastColor.ARGB32.color(coreAlpha, baseRgb);
                    float v0 = (float) (t0 * vScale) + scrollOffset;
                    float v1 = (float) (t1 * vScale) + scrollOffset;

                    emitPrismSegment(pose, coreBuf, projPts[s], projPts[s + 1], rights[s], orthos[s], rights[s + 1], orthos[s + 1], coreR0, coreR1, coreColor, v0, v1);
                }

                // Pass 2: Translucent outer glow sheath (separate getBuffer call so Pass 1 is never truncated!)
                VertexConsumer glowBuf = bufferSource.getBuffer(RenderType.beaconBeam(BeaconRenderer.BEAM_LOCATION, true));
                for (int s = 0; s < segments; s++) {
                    double t0 = (double) s / (double) segments;
                    double t1 = (double) (s + 1) / (double) segments;
                    double tMid = 0.5 * (t0 + t1);
                    double pulse = 0.5 + 0.5 * Math.sin(Math.PI * 2.0 * (tMid * 2.0 - worldTimeSec * 0.65));
                    float glowWidthScale = (float) (1.0 + 0.35 * pulse);
                    float distScale0 = (float) (Math.max(1.0, distAt[s] / 88.0) * scaleAt[s]);
                    float distScale1 = (float) (Math.max(1.0, distAt[s + 1] / 88.0) * scaleAt[s + 1]);
                    float glowR0 = 0.34f * glowWidthScale * distScale0;
                    float glowR1 = 0.34f * glowWidthScale * distScale1;

                    int baseRgb = lerpColor(colorA, colorB, (float) tMid, (float) (0.20 * pulse));
                    int glowAlpha = Math.max(14, Math.round((56.0f + 28.0f * (float) pulse) * pairAlpha));
                    int glowColor = FastColor.ARGB32.color(glowAlpha, baseRgb);
                    float v0 = (float) (t0 * vScale * 0.6) + scrollOffset;
                    float v1 = (float) (t1 * vScale * 0.6) + scrollOffset;

                    emitPrismSegment(pose, glowBuf, projPts[s], projPts[s + 1], rights[s], orthos[s], rights[s + 1], orthos[s + 1], glowR0, glowR1, glowColor, v0, v1);
                }
            }
        }
    }

    private static Vec3 evalCubic(Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, double t) {
        double u = 1.0 - t;
        double b0 = u * u * u;
        double b1 = 3.0 * u * u * t;
        double b2 = 3.0 * u * t * t;
        double b3 = t * t * t;
        return new Vec3(
            b0 * p0.x + b1 * p1.x + b2 * p2.x + b3 * p3.x,
            b0 * p0.y + b1 * p1.y + b2 * p2.y + b3 * p3.y,
            b0 * p0.z + b1 * p1.z + b2 * p2.z + b3 * p3.z
        );
    }

    private static int lerpColor(int colorA, int colorB, float t, float whiteBoost) {
        float rA = (float) FastColor.ARGB32.red(colorA);
        float gA = (float) FastColor.ARGB32.green(colorA);
        float bA = (float) FastColor.ARGB32.blue(colorA);
        float rB = (float) FastColor.ARGB32.red(colorB);
        float gB = (float) FastColor.ARGB32.green(colorB);
        float bB = (float) FastColor.ARGB32.blue(colorB);
        float r = Mth.lerp(t, rA, rB);
        float g = Mth.lerp(t, gA, gB);
        float b = Mth.lerp(t, bA, bB);
        r = Mth.lerp(whiteBoost, r, 255.0f);
        g = Mth.lerp(whiteBoost, g, 255.0f);
        b = Mth.lerp(whiteBoost, b, 255.0f);
        return FastColor.ARGB32.color(255, Mth.clamp(Math.round(r), 0, 255), Mth.clamp(Math.round(g), 0, 255), Mth.clamp(Math.round(b), 0, 255));
    }

    private static void emitPrismSegment(
        PoseStack.Pose pose,
        VertexConsumer buf,
        Vec3 a,
        Vec3 b,
        Vec3 rA,
        Vec3 oA,
        Vec3 rB,
        Vec3 oB,
        float rad0,
        float rad1,
        int color,
        float v0,
        float v1
    ) {
        Vec3 a0 = a.add(rA.scale(rad0));
        Vec3 a1 = a.add(oA.scale(rad0));
        Vec3 a2 = a.subtract(rA.scale(rad0));
        Vec3 a3 = a.subtract(oA.scale(rad0));

        Vec3 b0 = b.add(rB.scale(rad1));
        Vec3 b1 = b.add(oB.scale(rad1));
        Vec3 b2 = b.subtract(rB.scale(rad1));
        Vec3 b3 = b.subtract(oB.scale(rad1));

        Vec3 n0 = rB.add(oB).normalize();
        Vec3 n1 = oB.subtract(rB).normalize();
        Vec3 n2 = rB.add(oB).scale(-1.0).normalize();
        Vec3 n3 = rB.subtract(oB).normalize();

        emitQuadDoubleSided(pose, buf, a0, b0, b1, a1, n0, color, v0, v1);
        emitQuadDoubleSided(pose, buf, a1, b1, b2, a2, n1, color, v0, v1);
        emitQuadDoubleSided(pose, buf, a2, b2, b3, a3, n2, color, v0, v1);
        emitQuadDoubleSided(pose, buf, a3, b3, b0, a0, n3, color, v0, v1);
    }

    private static void emitQuadDoubleSided(
        PoseStack.Pose pose,
        VertexConsumer buf,
        Vec3 p0,
        Vec3 p1,
        Vec3 p2,
        Vec3 p3,
        Vec3 n,
        int color,
        float v0,
        float v1
    ) {
        float nx = (float) n.x;
        float ny = (float) n.y;
        float nz = (float) n.z;
        putVertex(pose, buf, p0, color, 0.0f, v0, nx, ny, nz);
        putVertex(pose, buf, p1, color, 0.0f, v1, nx, ny, nz);
        putVertex(pose, buf, p2, color, 1.0f, v1, nx, ny, nz);
        putVertex(pose, buf, p3, color, 1.0f, v0, nx, ny, nz);

        putVertex(pose, buf, p3, color, 1.0f, v0, -nx, -ny, -nz);
        putVertex(pose, buf, p2, color, 1.0f, v1, -nx, -ny, -nz);
        putVertex(pose, buf, p1, color, 0.0f, v1, -nx, -ny, -nz);
        putVertex(pose, buf, p0, color, 0.0f, v0, -nx, -ny, -nz);
    }

    private static void putVertex(
        PoseStack.Pose pose, VertexConsumer buf, Vec3 p, int color,
        float u, float v, float nx, float ny, float nz
    ) {
        buf.addVertex(pose, (float) p.x, (float) p.y, (float) p.z)
            .setColor(color)
            .setUv(u, v)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(0xF000F0)
            .setNormal(pose, nx, ny, nz);
    }
}
