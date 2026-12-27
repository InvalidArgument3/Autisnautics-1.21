package com.murllo.beacon.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.murllo.beacon.BeaconBridgeRules;
import com.murllo.beacon.network.SyncBeaconBeamsPayload;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

import java.util.List;

/**
 * Renders luminous sky-arc beams connecting pairs of active, non-paused beacons within
 * the configured distance, updating live frame-by-frame for moving/tilted
 * Sable grids and remaining compatible with Iris/Complementary shaders and Voxy LODs.
 *
 * <p>Geometry is computed once per visible bridge into reusable primitive pools,
 * frustum-culled by projected control-hull AABB, emitted as outward-facing backface-culled
 * prisms, and merged into the frame's single opaque and translucent draw passes.
 */
public final class BeaconLinkRenderer {
    private static final double MIN_LINK_DISTANCE = 2.0;
    private static final double ANCHOR_UP_OFFSET = BeaconSkyEffects.BRIDGE_HEIGHT;
    private static final int MAX_BRIDGES = 64;
    private static final int MAX_SEGMENTS = 36;
    private static final double SHELL_K = 2400.0;
    private static final float INV_SQRT2 = 0.70710678f;

    private static int[] order = new int[32];
    private static float[] linkAlphas = new float[32];
    private static final PreparedBridge[] BRIDGE_POOL = new PreparedBridge[MAX_BRIDGES];
    private static int preparedCount = 0;

    private BeaconLinkRenderer() {
    }

    static double range(BeaconEffects fx, SyncBeaconBeamsPayload.BeamEntry a, SyncBeaconBeamsPayload.BeamEntry b) {
        return range(fx, fx, a, b);
    }

    static double range(BeaconEffects fxA, BeaconEffects fxB,
                        SyncBeaconBeamsPayload.BeamEntry a, SyncBeaconBeamsPayload.BeamEntry b) {
        double anchorA = BeaconBridgeRules.anchorHeight(a.optics());
        double anchorB = BeaconBridgeRules.anchorHeight(b.optics());
        return BeaconBridgeRules.maxRange(
            fxA.bridges, fxA.matchingLinks, fxA.useCombinedReach,
            a.paused(), a.optics(), a.colorAtHeight(anchorA), a.radius(),
            fxB.bridges, fxB.matchingLinks, fxB.useCombinedReach,
            b.paused(), b.optics(), b.colorAtHeight(anchorB), b.radius()
        );
    }

    /**
     * Evaluates and frustum-culls sky bridges for the current frame using the transforms
     * already resolved by {@code LevelRendererMixin}.
     */
    public static int prepareLinks(
        BeaconFrustum frustum,
        BeaconEffects[] perBeamFx,
        List<SyncBeaconBeamsPayload.BeamEntry> beams,
        double[] relBaseX,
        double[] relBaseY,
        double[] relBaseZ,
        double[] upX,
        double[] upY,
        double[] upZ,
        double[] horizDist,
        float[] visAlpha,
        double[] elapsedTicks,
        float effectiveFar,
        double worldTimeSec
    ) {
        double dProj = BeaconDepthProjection.shellStart(effectiveFar, 0);
        double dMax = BeaconDepthProjection.shellMax(effectiveFar, dProj);
        return prepareLinks(
            frustum, perBeamFx, beams, relBaseX, relBaseY, relBaseZ,
            upX, upY, upZ, horizDist, visAlpha, elapsedTicks, dProj, dMax, worldTimeSec
        );
    }

    public static int prepareLinks(
        BeaconFrustum frustum,
        BeaconEffects[] perBeamFx,
        List<SyncBeaconBeamsPayload.BeamEntry> beams,
        double[] relBaseX,
        double[] relBaseY,
        double[] relBaseZ,
        double[] upX,
        double[] upY,
        double[] upZ,
        double[] horizDist,
        float[] visAlpha,
        double[] elapsedTicks,
        double dProj,
        double dMax,
        double worldTimeSec
    ) {
        preparedCount = 0;
        if (beams.size() < 2) {
            return 0;
        }
        int n = beams.size();
        if (order.length < n) {
            order = new int[n];
            linkAlphas = new float[n];
        }

        int visible = 0;
        for (int i = 0; i < n; i++) {
            SyncBeaconBeamsPayload.BeamEntry b = beams.get(i);
            if (!perBeamFx[i].bridges || b.paused() || !BeaconBridgeRules.canBridge(b.optics())) {
                continue;
            }
            double anchorH = BeaconBridgeRules.anchorHeight(b.optics());
            double formation = Math.clamp((elapsedTicks[i] - anchorH / 5.0) / 12.0, 0.0, 1.0);
            float alpha = (float) formation * visAlpha[i];
            if (alpha > 0.01f) {
                linkAlphas[i] = alpha;
                order[visible++] = i;
            }
        }
        if (visible < 2) return 0;

        // Primitive insertion sort by viewer distance (zero boxing, near-linear for typical counts).
        if (visible > 11) {
            for (int k = 1; k < visible; k++) {
                int key = order[k];
                double keyDist = horizDist[key];
                int m = k - 1;
                while (m >= 0 && horizDist[order[m]] > keyDist) {
                    order[m + 1] = order[m];
                    m--;
                }
                order[m + 1] = key;
            }
        }

        float scrollOffset = (float) (-((worldTimeSec * 1.4) % 1024.0));

        for (int outer = 1; outer < visible; outer++) {
            int i = order[outer];
            SyncBeaconBeamsPayload.BeamEntry beamA = beams.get(i);
            for (int inner = 0; inner < outer; inner++) {
                int j = order[inner];
                SyncBeaconBeamsPayload.BeamEntry beamB = beams.get(j);

                double combinedReach = range(perBeamFx[i], perBeamFx[j], beamA, beamB);
                if (combinedReach <= MIN_LINK_DISTANCE) continue;

                double spanX = relBaseX[j] - relBaseX[i];
                double spanY = relBaseY[j] - relBaseY[i];
                double spanZ = relBaseZ[j] - relBaseZ[i];
                double worldDistSq = spanX * spanX + spanY * spanY + spanZ * spanZ;
                if (worldDistSq < MIN_LINK_DISTANCE * MIN_LINK_DISTANCE || worldDistSq > combinedReach * combinedReach) {
                    continue;
                }
                double worldDist = Math.sqrt(worldDistSq);

                float pairAlpha = Math.min(linkAlphas[i], linkAlphas[j]);
                double fadeStart = combinedReach * 0.85;
                if (worldDist > fadeStart) {
                    double u = Mth.clamp((combinedReach - worldDist) / Math.max(1.0, combinedReach - fadeStart), 0.0, 1.0);
                    pairAlpha *= (float) (u * u * (3.0 - 2.0 * u));
                }
                if (pairAlpha <= 0.01f) continue;

                // Camera-relative anchor and Bezier control points.
                double anchorA = BeaconBridgeRules.anchorHeight(beamA.optics());
                double anchorB = BeaconBridgeRules.anchorHeight(beamB.optics());
                double p0x = relBaseX[i] + upX[i] * anchorA;
                double p0y = relBaseY[i] + upY[i] * anchorA;
                double p0z = relBaseZ[i] + upZ[i] * anchorA;

                double p3x = relBaseX[j] + upX[j] * anchorB;
                double p3y = relBaseY[j] + upY[j] * anchorB;
                double p3z = relBaseZ[j] + upZ[j] * anchorB;

                double archHeight = Math.min(220.0, Math.max(6.5, worldDist * 0.30));
                double dxSpan = p3x - p0x;
                double dySpan = p3y - p0y;
                double dzSpan = p3z - p0z;

                double p1x = p0x + upX[i] * (archHeight * 0.78) + dxSpan * 0.18;
                double p1y = p0y + upY[i] * (archHeight * 0.78) + dySpan * 0.18;
                double p1z = p0z + upZ[i] * (archHeight * 0.78) + dzSpan * 0.18;

                double p2x = p3x + upX[j] * (archHeight * 0.78) - dxSpan * 0.18;
                double p2y = p3y + upY[j] * (archHeight * 0.78) - dySpan * 0.18;
                double p2z = p3z + upZ[j] * (archHeight * 0.78) - dzSpan * 0.18;

                double pmx = 0.125 * p0x + 0.375 * p1x + 0.375 * p2x + 0.125 * p3x;
                double pmy = 0.125 * p0y + 0.375 * p1y + 0.375 * p2y + 0.125 * p3y;
                double pmz = 0.125 * p0z + 0.375 * p1z + 0.375 * p2z + 0.125 * p3z;

                // Frustum cull the projected control polygon + midpoint AABB before evaluating segments.
                double minX = Double.POSITIVE_INFINITY, minY = Double.POSITIVE_INFINITY, minZ = Double.POSITIVE_INFINITY;
                double maxX = Double.NEGATIVE_INFINITY, maxY = Double.NEGATIVE_INFINITY, maxZ = Double.NEGATIVE_INFINITY;
                double minCamDist = Double.POSITIVE_INFINITY;
                for (int c = 0; c < 5; c++) {
                    double cx, cy, cz;
                    switch (c) {
                        case 0 -> { cx = p0x; cy = p0y; cz = p0z; }
                        case 1 -> { cx = p1x; cy = p1y; cz = p1z; }
                        case 2 -> { cx = p2x; cy = p2y; cz = p2z; }
                        case 3 -> { cx = p3x; cy = p3y; cz = p3z; }
                        default -> { cx = pmx; cy = pmy; cz = pmz; }
                    }
                    double d = Math.sqrt(cx * cx + cy * cy + cz * cz);
                    if (d < minCamDist) minCamDist = d;
                    double sc = shellScale(d, dProj, dMax);
                    double sx = cx * sc, sy = cy * sc, sz = cz * sc;
                    if (sx < minX) minX = sx;
                    if (sy < minY) minY = sy;
                    if (sz < minZ) minZ = sz;
                    if (sx > maxX) maxX = sx;
                    if (sy > maxY) maxY = sy;
                    if (sz > maxZ) maxZ = sz;
                }
                if (!frustum.testAab(minX - 6.0, minY - 6.0, minZ - 6.0, maxX + 6.0, maxY + 6.0, maxZ + 6.0)) {
                    continue;
                }

                if (preparedCount >= MAX_BRIDGES) return preparedCount;
                PreparedBridge br = BRIDGE_POOL[preparedCount];
                if (br == null) {
                    br = new PreparedBridge();
                    BRIDGE_POOL[preparedCount] = br;
                }
                preparedCount++;

                int maxSegs = minCamDist < 256.0 ? MAX_SEGMENTS : minCamDist < 768.0 ? 24 : 16;
                int segments = Mth.clamp((int) Math.ceil(worldDist / 3.0), 12, maxSegs);
                br.segments = segments;
                br.pairAlpha = pairAlpha;
                br.coreTranslucent = pairAlpha < 0.995f;
                br.scrollOffset = scrollOffset;
                br.vScale = (float) Math.max(4.0, worldDist * 0.35);

                int colorA = FastColor.ARGB32.opaque(beamA.colorAtHeight(anchorA));
                int colorB = FastColor.ARGB32.opaque(beamB.colorAtHeight(anchorB));
                br.rA = FastColor.ARGB32.red(colorA);
                br.gA = FastColor.ARGB32.green(colorA);
                br.bA = FastColor.ARGB32.blue(colorA);
                br.rB = FastColor.ARGB32.red(colorB);
                br.gB = FastColor.ARGB32.green(colorB);
                br.bB = FastColor.ARGB32.blue(colorB);

                float invSegs = 1.0f / segments;
                for (int s = 0; s <= segments; s++) {
                    double t = (double) s * invSegs;
                    double u = 1.0 - t;
                    double uu = u * u;
                    double tt = t * t;
                    double b0 = uu * u;
                    double b1 = 3.0 * uu * t;
                    double b2 = 3.0 * u * tt;
                    double b3 = tt * t;
                    double rx = b0 * p0x + b1 * p1x + b2 * p2x + b3 * p3x;
                    double ry = b0 * p0y + b1 * p1y + b2 * p2y + b3 * p3y;
                    double rz = b0 * p0z + b1 * p1z + b2 * p2z + b3 * p3z;
                    double dist = Math.sqrt(rx * rx + ry * ry + rz * rz);
                    double sc = shellScale(dist, dProj, dMax);
                    br.px[s] = (float) (rx * sc);
                    br.py[s] = (float) (ry * sc);
                    br.pz[s] = (float) (rz * sc);
                    br.distScale[s] = (float) (Math.max(1.0, dist / 156.0) * sc);
                }

                // Parallel-transport frames + pulse precomputed once for both core and glow passes.
                float prevRx = 0.0f, prevRy = 0.0f, prevRz = 0.0f;
                boolean hasPrev = false;
                double timePhase = -worldTimeSec * 0.65;
                for (int s = 0; s < segments; s++) {
                    float ddx = br.px[s + 1] - br.px[s];
                    float ddy = br.py[s + 1] - br.py[s];
                    float ddz = br.pz[s + 1] - br.pz[s];
                    float lenSq = ddx * ddx + ddy * ddy + ddz * ddz;
                    float dirX, dirY, dirZ;
                    if (lenSq > 1.0e-10f) {
                        float invLen = (float) (1.0 / Math.sqrt(lenSq));
                        dirX = ddx * invLen;
                        dirY = ddy * invLen;
                        dirZ = ddz * invLen;
                    } else {
                        dirX = 0.0f;
                        dirY = 1.0f;
                        dirZ = 0.0f;
                    }

                    float rgtX, rgtY, rgtZ;
                    if (!hasPrev) {
                        if (Math.abs(dirY) < 0.92f) {
                            // dir x (0, 1, 0) = (-dirZ, 0, dirX)
                            float inv = (float) (1.0 / Math.sqrt(dirX * dirX + dirZ * dirZ));
                            rgtX = -dirZ * inv;
                            rgtY = 0.0f;
                            rgtZ = dirX * inv;
                        } else {
                            // dir x (1, 0, 0) = (0, dirZ, -dirY)
                            float inv = (float) (1.0 / Math.sqrt(dirZ * dirZ + dirY * dirY));
                            rgtX = 0.0f;
                            rgtY = dirZ * inv;
                            rgtZ = -dirY * inv;
                        }
                    } else {
                        float dot = prevRx * dirX + prevRy * dirY + prevRz * dirZ;
                        float prx = prevRx - dirX * dot;
                        float pry = prevRy - dirY * dot;
                        float prz = prevRz - dirZ * dot;
                        float pLenSq = prx * prx + pry * pry + prz * prz;
                        if (pLenSq < 1.0e-6f) {
                            if (Math.abs(dirY) < 0.92f) {
                                float inv = (float) (1.0 / Math.sqrt(dirX * dirX + dirZ * dirZ));
                                rgtX = -dirZ * inv;
                                rgtY = 0.0f;
                                rgtZ = dirX * inv;
                            } else {
                                float inv = (float) (1.0 / Math.sqrt(dirZ * dirZ + dirY * dirY));
                                rgtX = 0.0f;
                                rgtY = dirZ * inv;
                                rgtZ = -dirY * inv;
                            }
                        } else {
                            float inv = (float) (1.0 / Math.sqrt(pLenSq));
                            rgtX = prx * inv;
                            rgtY = pry * inv;
                            rgtZ = prz * inv;
                        }
                    }
                    // ortho = dir x right (already unit length since dir and right are orthonormal).
                    float ortX = dirY * rgtZ - dirZ * rgtY;
                    float ortY = dirZ * rgtX - dirX * rgtZ;
                    float ortZ = dirX * rgtY - dirY * rgtX;

                    if (s == 0) {
                        br.rx[0] = rgtX; br.ry[0] = rgtY; br.rz[0] = rgtZ;
                        br.ox[0] = ortX; br.oy[0] = ortY; br.oz[0] = ortZ;
                    }
                    br.rx[s + 1] = rgtX; br.ry[s + 1] = rgtY; br.rz[s + 1] = rgtZ;
                    br.ox[s + 1] = ortX; br.oy[s + 1] = ortY; br.oz[s + 1] = ortZ;
                    prevRx = rgtX; prevRy = rgtY; prevRz = rgtZ;
                    hasPrev = true;

                    float tMid = (s + 0.5f) * invSegs;
                    br.pulse[s] = 0.5f + 0.5f * BeaconEffectMesh.sin(Math.PI * 2.0 * (tMid * 2.0 + timePhase));
                }
            }
        }
        return preparedCount;
    }

    /** Batched Pass 1: emits opaque bridge cores into the shared opaque buffer. */
    public static void renderPreparedOpaque(VertexConsumer opaqueBuf) {
        for (int b = 0; b < preparedCount; b++) {
            PreparedBridge br = BRIDGE_POOL[b];
            if (!br.coreTranslucent) {
                emitCore(opaqueBuf, br);
            }
        }
    }

    /** Batched Pass 2: emits fading translucent cores and all outer glow sheaths into the shared translucent buffer. */
    public static void renderPreparedTranslucent(VertexConsumer translucentBuf) {
        for (int b = 0; b < preparedCount; b++) {
            PreparedBridge br = BRIDGE_POOL[b];
            if (br.coreTranslucent) {
                emitCore(translucentBuf, br);
            }
            emitGlow(translucentBuf, br);
        }
    }

    private static void emitCore(VertexConsumer buf, PreparedBridge br) {
        int segs = br.segments;
        float invSegs = 1.0f / segs;
        int coreAlpha = br.coreTranslucent ? Math.max(1, Math.round(255.0f * br.pairAlpha)) : 255;
        float vScale = br.vScale;
        float scroll = br.scrollOffset;
        for (int s = 0; s < segs; s++) {
            float t0 = s * invSegs;
            float t1 = (s + 1) * invSegs;
            float tMid = 0.5f * (t0 + t1);
            float pulse = br.pulse[s];
            float widthScale = 0.105f * (1.0f + 0.22f * pulse);
            float rad0 = widthScale * br.distScale[s];
            float rad1 = widthScale * br.distScale[s + 1];
            int color = lerpColor(br.rA, br.gA, br.bA, br.rB, br.gB, br.bB, tMid, 0.22f + 0.22f * pulse, coreAlpha);
            emitPrismSegment(buf, br, s, rad0, rad1, color, t0 * vScale + scroll, t1 * vScale + scroll);
        }
    }

    private static void emitGlow(VertexConsumer buf, PreparedBridge br) {
        int segs = br.segments;
        float invSegs = 1.0f / segs;
        float vScale = br.vScale * 0.6f;
        float scroll = br.scrollOffset;
        float pairAlpha = br.pairAlpha;
        for (int s = 0; s < segs; s++) {
            float t0 = s * invSegs;
            float t1 = (s + 1) * invSegs;
            float tMid = 0.5f * (t0 + t1);
            float pulse = br.pulse[s];
            float widthScale = 0.24f * (1.0f + 0.35f * pulse);
            float rad0 = widthScale * br.distScale[s];
            float rad1 = widthScale * br.distScale[s + 1];
            int glowAlpha = Math.max(14, Math.round((56.0f + 28.0f * pulse) * pairAlpha));
            int color = lerpColor(br.rA, br.gA, br.bA, br.rB, br.gB, br.bB, tMid, 0.20f * pulse, glowAlpha);
            emitPrismSegment(buf, br, s, rad0, rad1, color, t0 * vScale + scroll, t1 * vScale + scroll);
        }
    }

    private static double shellScale(double dist, double dProj, double dMax) {
        return BeaconDepthProjection.shellScale(dist, dProj, dMax);
    }

    private static int lerpColor(float rA, float gA, float bA, float rB, float gB, float bB,
                                 float t, float whiteBoost, int alpha) {
        float r = rA + (rB - rA) * t;
        float g = gA + (gB - gA) * t;
        float b = bA + (bB - bA) * t;
        r += (255.0f - r) * whiteBoost;
        g += (255.0f - g) * whiteBoost;
        b += (255.0f - b) * whiteBoost;
        int ri = Math.clamp(Math.round(r), 0, 255);
        int gi = Math.clamp(Math.round(g), 0, 255);
        int bi = Math.clamp(Math.round(b), 0, 255);
        return (alpha << 24) | (ri << 16) | (gi << 8) | bi;
    }

    /**
     * Emits outward-facing CCW prism quads only, using pre-normalized {@code INV_SQRT2}
     * normals and conservative CPU backface culling to cut bridge vertex output by ~75%.
     */
    private static void emitPrismSegment(
        VertexConsumer buf, PreparedBridge br, int s,
        float rad0, float rad1, int color, float v0, float v1
    ) {
        float ax = br.px[s], ay = br.py[s], az = br.pz[s];
        float bx = br.px[s + 1], by = br.py[s + 1], bz = br.pz[s + 1];

        float rAx = br.rx[s] * rad0, rAy = br.ry[s] * rad0, rAz = br.rz[s] * rad0;
        float oAx = br.ox[s] * rad0, oAy = br.oy[s] * rad0, oAz = br.oz[s] * rad0;

        float rBUnitX = br.rx[s + 1], rBUnitY = br.ry[s + 1], rBUnitZ = br.rz[s + 1];
        float oBUnitX = br.ox[s + 1], oBUnitY = br.oy[s + 1], oBUnitZ = br.oz[s + 1];
        float rBx = rBUnitX * rad1, rBy = rBUnitY * rad1, rBz = rBUnitZ * rad1;
        float oBx = oBUnitX * rad1, oBy = oBUnitY * rad1, oBz = oBUnitZ * rad1;

        float a0x = ax + rAx, a0y = ay + rAy, a0z = az + rAz;
        float a1x = ax + oAx, a1y = ay + oAy, a1z = az + oAz;
        float a2x = ax - rAx, a2y = ay - rAy, a2z = az - rAz;
        float a3x = ax - oAx, a3y = ay - oAy, a3z = az - oAz;

        float b0x = bx + rBx, b0y = by + rBy, b0z = bz + rBz;
        float b1x = bx + oBx, b1y = by + oBy, b1z = bz + oBz;
        float b2x = bx - rBx, b2y = by - rBy, b2z = bz - rBz;
        float b3x = bx - oBx, b3y = by - oBy, b3z = bz - oBz;

        float margin = Math.max(rad0, rad1) * 1.5f + 0.05f;

        // Face 0: normal = (+r + o) / sqrt(2), outward CCW = (a1, b1, b0, a0)
        float n0x = (rBUnitX + oBUnitX) * INV_SQRT2;
        float n0y = (rBUnitY + oBUnitY) * INV_SQRT2;
        float n0z = (rBUnitZ + oBUnitZ) * INV_SQRT2;
        if (n0x * a1x + n0y * a1y + n0z * a1z <= margin || n0x * b0x + n0y * b0y + n0z * b0z <= margin) {
            emitOutwardQuad(buf, a1x, a1y, a1z, b1x, b1y, b1z, b0x, b0y, b0z, a0x, a0y, a0z, n0x, n0y, n0z, color, v0, v1);
        }

        // Face 1: normal = (-r + o) / sqrt(2), outward CCW = (a2, b2, b1, a1)
        float n1x = (oBUnitX - rBUnitX) * INV_SQRT2;
        float n1y = (oBUnitY - rBUnitY) * INV_SQRT2;
        float n1z = (oBUnitZ - rBUnitZ) * INV_SQRT2;
        if (n1x * a2x + n1y * a2y + n1z * a2z <= margin || n1x * b1x + n1y * b1y + n1z * b1z <= margin) {
            emitOutwardQuad(buf, a2x, a2y, a2z, b2x, b2y, b2z, b1x, b1y, b1z, a1x, a1y, a1z, n1x, n1y, n1z, color, v0, v1);
        }

        // Face 2: normal = (-r - o) / sqrt(2), outward CCW = (a3, b3, b2, a2)
        float n2x = -n0x, n2y = -n0y, n2z = -n0z;
        if (n2x * a3x + n2y * a3y + n2z * a3z <= margin || n2x * b2x + n2y * b2y + n2z * b2z <= margin) {
            emitOutwardQuad(buf, a3x, a3y, a3z, b3x, b3y, b3z, b2x, b2y, b2z, a2x, a2y, a2z, n2x, n2y, n2z, color, v0, v1);
        }

        // Face 3: normal = (+r - o) / sqrt(2), outward CCW = (a0, b0, b3, a3)
        float n3x = -n1x, n3y = -n1y, n3z = -n1z;
        if (n3x * a0x + n3y * a0y + n3z * a0z <= margin || n3x * b3x + n3y * b3y + n3z * b3z <= margin) {
            emitOutwardQuad(buf, a0x, a0y, a0z, b0x, b0y, b0z, b3x, b3y, b3z, a3x, a3y, a3z, n3x, n3y, n3z, color, v0, v1);
        }
    }

    private static void emitOutwardQuad(
        VertexConsumer buf,
        float x0, float y0, float z0,
        float x1, float y1, float z1,
        float x2, float y2, float z2,
        float x3, float y3, float z3,
        float nx, float ny, float nz,
        int color, float v0, float v1
    ) {
        buf.addVertex(x0, y0, z0, color, 1.0f, v0, OverlayTexture.NO_OVERLAY, 0xF000F0, nx, ny, nz);
        buf.addVertex(x1, y1, z1, color, 1.0f, v1, OverlayTexture.NO_OVERLAY, 0xF000F0, nx, ny, nz);
        buf.addVertex(x2, y2, z2, color, 0.0f, v1, OverlayTexture.NO_OVERLAY, 0xF000F0, nx, ny, nz);
        buf.addVertex(x3, y3, z3, color, 0.0f, v0, OverlayTexture.NO_OVERLAY, 0xF000F0, nx, ny, nz);
    }

    private static final class PreparedBridge {
        int segments;
        float pairAlpha;
        boolean coreTranslucent;
        float vScale;
        float scrollOffset;
        float rA, gA, bA, rB, gB, bB;
        final float[] px = new float[MAX_SEGMENTS + 1];
        final float[] py = new float[MAX_SEGMENTS + 1];
        final float[] pz = new float[MAX_SEGMENTS + 1];
        final float[] rx = new float[MAX_SEGMENTS + 1];
        final float[] ry = new float[MAX_SEGMENTS + 1];
        final float[] rz = new float[MAX_SEGMENTS + 1];
        final float[] ox = new float[MAX_SEGMENTS + 1];
        final float[] oy = new float[MAX_SEGMENTS + 1];
        final float[] oz = new float[MAX_SEGMENTS + 1];
        final float[] distScale = new float[MAX_SEGMENTS + 1];
        final float[] pulse = new float[MAX_SEGMENTS];
    }
}
