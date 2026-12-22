package com.murllo.beacon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.murllo.beacon.BeaconBeamKinematics;
import com.murllo.beacon.BeaconRules;
import com.murllo.beacon.network.SyncBeaconBeamsPayload;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

public final class BeaconCloudRenderer {
    private static final int MAX_LAYERS = 10;
    private static final double BASE_MIN_HEIGHT = 1500.0;
    private static final double MID_MIN_HEIGHT = 10000.0;
    private static final double MAX_MIN_HEIGHT = 100000.0;
    private static final double MID_BEACON_RADIUS = 20000.0;
    private static final double MID_CLOUD_HEIGHT = 100000.0;
    private static final double MAX_CLOUD_HEIGHT = 500000.0;
    private static final double BASE_RADIUS = 80.0;
    private static final double RADIUS_EXP = 1.08;
    private static final double LAYER_RADIUS_STEP = 0.6;
    private static final double BASE_THICKNESS = 15.0;
    private static final double THICKNESS_EXP = 0.7;
    private static final double BASE_OMEGA = 0.22;
    private static final double OMEGA_EXP = 0.65;
    private static final double SHELL_K = 4000.0;
    private static final double CLOUD_APPEAR_DELAY_SEC = 2.0;
    private static final double CLOUD_GROW_DURATION_BASE = 22.0;
    private static final double CLOUD_GROW_DURATION_PER_LEVEL = 0.35;
    private static final double DISSIPATE_DURATION_SEC = 40.0;
    private static final double COLOR_WAVE_SPREAD_SEC = 4.0;
    private static final double COLOR_BLEND_DURATION_SEC = 3.0;
    private static final float ADDITIVE_GLOW_GAIN = 1.6f;
    private static final float SHADE_TOP = 1.0f;
    private static final float SHADE_NS = 0.92f;
    private static final float SHADE_EW = 0.85f;
    private static final float SHADE_BOTTOM = 0.76f;

    private static final Map<Long, CachedLayers> CACHE = new HashMap<>();
    private static final Map<Long, LayerColorState[]> COLOR_STATES = new HashMap<>();

    private BeaconCloudRenderer() {
    }

    public static void clearCache() {
        CACHE.clear();
        COLOR_STATES.clear();
    }

    private static LayerColorState[] getOrCreateColorStates(BlockPos pos) {
        long key = pos.asLong();
        LayerColorState[] states = COLOR_STATES.get(key);
        if (states == null) {
            if (COLOR_STATES.size() > 256) {
                COLOR_STATES.clear();
            }
            states = new LayerColorState[MAX_LAYERS];
            for (int i = 0; i < MAX_LAYERS; i++) {
                states[i] = new LayerColorState();
            }
            COLOR_STATES.put(key, states);
        }
        return states;
    }

    private static double computeMinHeight(int beaconRadius) {
        double r = Math.max(0.0, (double) beaconRadius);
        if (r <= MID_BEACON_RADIUS) {
            double t = r / MID_BEACON_RADIUS;
            return BASE_MIN_HEIGHT + (MID_MIN_HEIGHT - BASE_MIN_HEIGHT) * t;
        }
        double maxNetheriteRadius = 1770.0 * BeaconRules.getBlockWeight(BeaconRules.BLOCK_NETHERITE) + BeaconRules.BASE_RADIUS;
        if (maxNetheriteRadius <= MID_BEACON_RADIUS) {
            return MAX_MIN_HEIGHT;
        }
        double t = Math.min(1.0, (r - MID_BEACON_RADIUS) / (maxNetheriteRadius - MID_BEACON_RADIUS));
        return MID_MIN_HEIGHT + (MAX_MIN_HEIGHT - MID_MIN_HEIGHT) * t;
    }

    private static double computeMaxHeight(int beaconRadius) {
        double r = Math.max(0.0, (double) beaconRadius);
        if (r <= MID_BEACON_RADIUS) {
            double t = r / MID_BEACON_RADIUS;
            return BASE_MIN_HEIGHT + (MID_CLOUD_HEIGHT - BASE_MIN_HEIGHT) * t;
        }
        double maxNetheriteRadius = 1770.0 * BeaconRules.getBlockWeight(BeaconRules.BLOCK_NETHERITE) + BeaconRules.BASE_RADIUS;
        if (maxNetheriteRadius <= MID_BEACON_RADIUS) {
            return MAX_CLOUD_HEIGHT;
        }
        double t = Math.min(1.0, (r - MID_BEACON_RADIUS) / (maxNetheriteRadius - MID_BEACON_RADIUS));
        return MID_CLOUD_HEIGHT + (MAX_CLOUD_HEIGHT - MID_CLOUD_HEIGHT) * t;
    }

    private static boolean isPureWhite(int argb) {
        return (argb & 0xFFFFFF) == 0xFFFFFF;
    }

    private static float computeAdditiveScale(float r, float g, float b) {
        float luma = 0.2126f * r + 0.7152f * g + 0.0722f * b;
        return Math.max(0.0f, Math.min(1.0f, (1.0f - luma) * ADDITIVE_GLOW_GAIN));
    }

    public static void renderClouds(
        PoseStack poseStack,
        MultiBufferSource bufferSource,
        SyncBeaconBeamsPayload.BeamEntry beam,
        Vec3 worldBase,
        double camX,
        double camY,
        double camZ,
        double elapsedTicks,
        double deathElapsedTicks,
        double worldTimeSec,
        double maxRenderDist,
        float depthFar
    ) {
        int levels = Math.max(0, Math.min(MAX_LAYERS, beam.pyramidLevels()));
        if (levels <= 0) {
            return;
        }
        boolean dying = deathElapsedTicks >= 0.0;
        double deathSec = dying ? deathElapsedTicks / 20.0 : 0.0;
        if (dying && deathSec >= DISSIPATE_DURATION_SEC) {
            return;
        }
        double elapsedSec = Double.isInfinite(elapsedTicks) ? Double.POSITIVE_INFINITY : elapsedTicks / 20.0;
        double minHeight = computeMinHeight(beam.radius());
        double firstAppearSec = BeaconBeamKinematics.secondsAtHeight(minHeight) + CLOUD_APPEAR_DELAY_SEC;
        if (elapsedSec <= firstAppearSec) {
            return;
        }

        LayerSpec[] allLayers = getOrCreateLayers(beam.pos(), beam.radius());
        LayerColorState[] colorStates = getOrCreateColorStates(beam.pos());
        double dx = worldBase.x - camX;
        double baseDy = worldBase.y - camY;
        double dz = worldBase.z - camZ;
        double horizDist = Math.hypot(dx, dz);
        double dProj = Math.min((double) depthFar * 0.45, Math.max(64.0, maxRenderDist));
        double dMax = Math.max(dProj + 16.0, (double) depthFar * 0.72);
        boolean distantBeam = horizDist > maxRenderDist;
        double beamScale = distantBeam ? maxRenderDist / horizDist : 1.0;

        BeaconClientConfig cfg = BeaconClientConfig.get();
        boolean coloredClouds = cfg.coloredCloudsEnabled;
        boolean glowBoostEnabled = cfg.coloredCloudGlowBoost;
        float lum = (float) cfg.getCloudLuminance();
        double q = dying ? Math.max(0.0, Math.min(1.0, deathSec / DISSIPATE_DURATION_SEC)) : 0.0;
        double driftCurve = dying ? Math.pow(q, 1.3) : 0.0;
        double deathWorldTime = worldTimeSec - deathSec;
        double angularDecayTime = dying ? 20.0 * Math.log(1.0 + deathSec / 20.0) : 0.0;

        PoseStack.Pose pose = poseStack.last();
        RenderType opaqueType = RenderType.beaconBeam(BeaconRenderer.BEAM_LOCATION, false);
        // Use translucent beaconBeam instead of RenderType.eyes so Complementary's gbuffers_spidereyes.glsl
        // cannot tint or break the glow boost pass.
        RenderType glowType = RenderType.beaconBeam(BeaconRenderer.BEAM_LOCATION, true);

        for (int i = 0; i < levels; i++) {
            LayerSpec layer = allLayers[i];
            if (elapsedSec <= layer.arriveSeconds()) {
                continue;
            }
            double p = Double.isInfinite(elapsedSec)
                ? 1.0
                : Math.max(0.0, Math.min(1.0, (elapsedSec - layer.arriveSeconds()) / layer.growDuration()));
            double smooth = p * p * (3.0 - 2.0 * p);
            double baseSizeGrow = Math.pow(smooth, 1.35);
            if (baseSizeGrow <= 0.005) {
                continue;
            }
            double baseExpand = 0.25 + 0.75 * smooth;
            int desiredColor = coloredClouds ? beam.colorAtHeight(layer.relHeight()) : -1;
            LayerColorState colorState = colorStates[i];
            if (!colorState.initialized) {
                colorState.prevColor = desiredColor;
                colorState.targetColor = desiredColor;
                colorState.changeTimeSec = -1.0E9;
                colorState.initialized = true;
            } else if (colorState.targetColor != desiredColor) {
                if (worldTimeSec < colorState.changeTimeSec) {
                    colorState.prevColor = desiredColor;
                    colorState.targetColor = desiredColor;
                    colorState.changeTimeSec = -1.0E9;
                } else {
                    colorState.prevColor = colorState.targetColor;
                    colorState.targetColor = desiredColor;
                    colorState.changeTimeSec = worldTimeSec;
                }
            } else if (worldTimeSec < colorState.changeTimeSec) {
                colorState.prevColor = desiredColor;
                colorState.changeTimeSec = -1.0E9;
            }

            double colorElapsed = worldTimeSec - colorState.changeTimeSec;
            boolean colorTransitioning = colorState.prevColor != colorState.targetColor
                && colorElapsed >= 0.0
                && colorElapsed < (COLOR_WAVE_SPREAD_SEC + COLOR_BLEND_DURATION_SEC);

            float rawPrevR = (float) ((colorState.prevColor >> 16) & 0xFF) / 255.0f;
            float rawPrevG = (float) ((colorState.prevColor >> 8) & 0xFF) / 255.0f;
            float rawPrevB = (float) (colorState.prevColor & 0xFF) / 255.0f;
            float rawTargR = (float) ((colorState.targetColor >> 16) & 0xFF) / 255.0f;
            float rawTargG = (float) ((colorState.targetColor >> 8) & 0xFF) / 255.0f;
            float rawTargB = (float) (colorState.targetColor & 0xFF) / 255.0f;
            float prevR = rawPrevR * lum;
            float prevG = rawPrevG * lum;
            float prevB = rawPrevB * lum;
            float targR = rawTargR * lum;
            float targG = rawTargG * lum;
            float targB = rawTargB * lum;

            int staticTop = packColor(targR * SHADE_TOP, targG * SHADE_TOP, targB * SHADE_TOP, 255);
            int staticNs = packColor(targR * SHADE_NS, targG * SHADE_NS, targB * SHADE_NS, 255);
            int staticEw = packColor(targR * SHADE_EW, targG * SHADE_EW, targB * SHADE_EW, 255);
            int staticBot = packColor(targR * SHADE_BOTTOM, targG * SHADE_BOTTOM, targB * SHADE_BOTTOM, 255);

            boolean needsGlowPass = glowBoostEnabled
                && (!isPureWhite(colorState.targetColor) || (colorTransitioning && !isPureWhite(colorState.prevColor)));
            float staticAddScale = computeAdditiveScale(rawTargR, rawTargG, rawTargB);
            int staticAddColor = packColor(
                Math.min(1.0f, targR * (1.0f + staticAddScale)),
                Math.min(1.0f, targG * (1.0f + staticAddScale)),
                Math.min(1.0f, targB * (1.0f + staticAddScale)),
                Math.max(24, Math.round(110.0f * staticAddScale))
            );

            double dy = baseDy + layer.relHeight();
            double layerDist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            double scaledOuter = layer.outerRadius() * baseExpand * (dying ? 1.0 + 3.0 * driftCurve : 1.0);
            boolean useUnifiedBeamScale = !dying && distantBeam && (layerDist + scaledOuter) * beamScale <= (double) depthFar * 0.85;
            boolean useTrueScale = !distantBeam && layerDist + scaledOuter <= (double) depthFar * 0.85;
            double layerRadius = Math.max(1.0, layer.orbitRadius());
            double liftY = dying ? layer.thickness() * 0.45 * q : 0.0;

            renderLayerPass(
                pose, bufferSource.getBuffer(opaqueType), layer.clusters(),
                dx, dy, dz, layerRadius, baseExpand, baseSizeGrow, liftY,
                dProj, dMax, depthFar, useUnifiedBeamScale, useTrueScale, beamScale,
                dying, q, driftCurve, deathWorldTime, angularDecayTime, worldTimeSec,
                colorTransitioning, colorElapsed,
                rawPrevR, rawPrevG, rawPrevB, rawTargR, rawTargG, rawTargB,
                prevR, prevG, prevB, targR, targG, targB,
                staticTop, staticBot, staticNs, staticEw, false
            );

            if (needsGlowPass) {
                renderLayerPass(
                    pose, bufferSource.getBuffer(glowType), layer.clusters(),
                    dx, dy, dz, layerRadius, baseExpand, baseSizeGrow, liftY,
                    dProj, dMax, depthFar, useUnifiedBeamScale, useTrueScale, beamScale,
                    dying, q, driftCurve, deathWorldTime, angularDecayTime, worldTimeSec,
                    colorTransitioning, colorElapsed,
                    rawPrevR, rawPrevG, rawPrevB, rawTargR, rawTargG, rawTargB,
                    prevR, prevG, prevB, targR, targG, targB,
                    staticAddColor, staticAddColor, staticAddColor, staticAddColor, true
                );
            }
        }
    }

    private static void renderLayerPass(
        PoseStack.Pose pose, VertexConsumer buffer, CloudCluster[] clusters,
        double dx, double finalDy, double dz, double finalLayerRadius, double finalExpand,
        double finalSizeGrow, double finalLiftY, double finalDProj, double finalDMax,
        double finalDepthFar, boolean finalUnified, boolean finalTrue, double finalBeamScale,
        boolean finalDying, double finalQ, double finalDriftCurve, double finalDeathWorldTime,
        double finalAngularDecayTime, double worldTimeSec, boolean finalColorTransitioning,
        double finalColorElapsed, float rawPrevR, float rawPrevG, float rawPrevB,
        float rawTargR, float rawTargG, float rawTargB, float prevR, float prevG, float prevB,
        float targR, float targG, float targB, int staticTop, int staticBot, int staticNs,
        int staticEw, boolean glowPass
    ) {
        for (CloudCluster cluster : clusters) {
            int cTop = staticTop;
            int cBot = staticBot;
            int cNs = staticNs;
            int cEw = staticEw;
            if (finalColorTransitioning) {
                double relOrbit = cluster.orbitRadius() / finalLayerRadius;
                double radialU = Math.max(0.0, Math.min(1.0, (relOrbit - 0.67) / 0.7000000000000001));
                double localT = Math.max(0.0, Math.min(1.0, (finalColorElapsed - radialU * COLOR_WAVE_SPREAD_SEC) / COLOR_BLEND_DURATION_SEC));
                float mix = (float) (localT * localT * (3.0 - 2.0 * localT));
                float cr = prevR + (targR - prevR) * mix;
                float cg = prevG + (targG - prevG) * mix;
                float cb = prevB + (targB - prevB) * mix;
                if (glowPass) {
                    float rr = rawPrevR + (rawTargR - rawPrevR) * mix;
                    float rg = rawPrevG + (rawTargG - rawPrevG) * mix;
                    float rb = rawPrevB + (rawTargB - rawPrevB) * mix;
                    float addScale = computeAdditiveScale(rr, rg, rb);
                    int cAdd = packColor(
                        Math.min(1.0f, cr * (1.0f + addScale)),
                        Math.min(1.0f, cg * (1.0f + addScale)),
                        Math.min(1.0f, cb * (1.0f + addScale)),
                        Math.max(24, Math.round(110.0f * addScale))
                    );
                    cTop = cAdd;
                    cNs = cAdd;
                    cEw = cAdd;
                    cBot = cAdd;
                } else {
                    cTop = packColor(cr * SHADE_TOP, cg * SHADE_TOP, cb * SHADE_TOP, 255);
                    cNs = packColor(cr * SHADE_NS, cg * SHADE_NS, cb * SHADE_NS, 255);
                    cEw = packColor(cr * SHADE_EW, cg * SHADE_EW, cb * SHADE_EW, 255);
                    cBot = packColor(cr * SHADE_BOTTOM, cg * SHADE_BOTTOM, cb * SHADE_BOTTOM, 255);
                }
            }

            double angle = finalDying
                ? cluster.initialAngle() + cluster.angularSpeed() * (finalDeathWorldTime + finalAngularDecayTime)
                : cluster.initialAngle() + cluster.angularSpeed() * worldTimeSec;
            double driftFactor = finalDying ? 1.0 + (cluster.driftMultiplier() - 1.0) * finalDriftCurve : 1.0;
            double r = cluster.orbitRadius() * finalExpand * driftFactor;
            double cosD = Math.cos(angle);
            double sinD = Math.sin(angle);
            double cx = dx + r * cosD;
            double cy = finalDy + cluster.yOffset() * finalExpand + finalLiftY;
            double cz = dz + r * sinD;
            double cDist = Math.sqrt(cx * cx + cy * cy + cz * cz);
            double cRad = cluster.boundRadius() * finalSizeGrow;

            double scale;
            if (finalUnified) {
                scale = finalBeamScale;
            } else if (finalTrue || (cDist <= finalDProj && cDist + cRad <= finalDepthFar * 0.85)) {
                scale = 1.0;
            } else {
                double dRender = cDist <= finalDProj
                    ? cDist
                    : finalDProj + (finalDMax - finalDProj) * ((cDist - finalDProj) / (cDist - finalDProj + SHELL_K));
                double shellScale = dRender / Math.max(1.0, cDist);
                double maxSafeScale = finalDepthFar * 0.88 / Math.max(1.0, cDist + cRad);
                scale = Math.min(shellScale, maxSafeScale);
            }

            float projCx = (float) (cx * scale);
            float projCy = (float) (cy * scale);
            float projCz = (float) (cz * scale);
            float cos = (float) cosD;
            float sin = (float) sinD;
            float glowPad = glowPass ? 1.06f : 1.0f;
            CloudPart[] parts = cluster.parts();
            for (int pi = 0; pi < parts.length; pi++) {
                double horizEvap = 1.0;
                double vertEvap = 1.0;
                if (finalDying) {
                    double startQ = pi == 0 ? 0.08 : 0.0;
                    double endQ = pi == 0 ? 1.0 - cluster.evapOffset() : 0.76 - cluster.evapOffset() * 0.8;
                    double localQ = Math.max(0.0, Math.min(1.0, (finalQ - startQ) / Math.max(0.1, endQ - startQ)));
                    if (localQ >= 1.0) continue;
                    double remain = 1.0 - localQ * localQ * (3.0 - 2.0 * localQ);
                    horizEvap = Math.pow(remain, 0.85);
                    vertEvap = Math.pow(remain, 1.55);
                    if (horizEvap <= 0.01 || vertEvap <= 0.01) continue;
                }
                float horizScale = (float) (finalSizeGrow * horizEvap * scale);
                float vertScale = (float) (finalSizeGrow * vertEvap * scale);
                CloudPart part = parts[pi];
                emitRotatedBox(
                    pose, buffer, projCx, projCy, projCz, cos, sin,
                    part.radialOff() * horizScale, part.yOff() * vertScale, part.tangOff() * horizScale,
                    part.halfRadial() * horizScale * glowPad, part.halfY() * vertScale * glowPad, part.halfTang() * horizScale * glowPad,
                    cTop, cBot, cNs, cEw
                );
            }
        }
    }

    private static void emitRotatedBox(
        PoseStack.Pose pose, VertexConsumer buffer,
        float cx, float cy, float cz, float cos, float sin,
        float uCenter, float vCenter, float wCenter,
        float hu, float hv, float hw,
        int cTop, int cBot, int cNs, int cEw
    ) {
        float u0 = uCenter - hu;
        float u1 = uCenter + hu;
        float v0 = vCenter - hv;
        float v1 = vCenter + hv;
        float w0 = wCenter - hw;
        float w1 = wCenter + hw;
        float x00 = cx + u0 * cos - w0 * sin;
        float z00 = cz + u0 * sin + w0 * cos;
        float x01 = cx + u0 * cos - w1 * sin;
        float z01 = cz + u0 * sin + w1 * cos;
        float x10 = cx + u1 * cos - w0 * sin;
        float z10 = cz + u1 * sin + w0 * cos;
        float x11 = cx + u1 * cos - w1 * sin;
        float z11 = cz + u1 * sin + w1 * cos;
        float y0 = cy + v0;
        float y1 = cy + v1;
        if (y1 < 0.0f) {
            addQuad(pose, buffer, cTop, x00, y1, z00, x01, y1, z01, x11, y1, z11, x10, y1, z10, 0.0f, 1.0f, 0.0f);
        }
        if (y0 > 0.0f) {
            addQuad(pose, buffer, cBot, x01, y0, z01, x00, y0, z00, x10, y0, z10, x11, y0, z11, 0.0f, -1.0f, 0.0f);
        }
        if (-x01 * sin + z01 * cos < 0.0f) {
            addQuad(pose, buffer, cNs, x01, y1, z01, x01, y0, z01, x11, y0, z11, x11, y1, z11, -sin, 0.0f, cos);
        }
        if (x00 * sin - z00 * cos < 0.0f) {
            addQuad(pose, buffer, cNs, x10, y1, z10, x10, y0, z10, x00, y0, z00, x00, y1, z00, sin, 0.0f, -cos);
        }
        if (x10 * cos + z10 * sin < 0.0f) {
            addQuad(pose, buffer, cEw, x11, y1, z11, x11, y0, z11, x10, y0, z10, x10, y1, z10, cos, 0.0f, sin);
        }
        if (-x00 * cos - z00 * sin < 0.0f) {
            addQuad(pose, buffer, cEw, x00, y1, z00, x00, y0, z00, x01, y0, z01, x01, y1, z01, -cos, 0.0f, -sin);
        }
    }

    private static void addQuad(
        PoseStack.Pose pose, VertexConsumer buffer, int color,
        float x0, float y0, float z0, float x1, float y1, float z1,
        float x2, float y2, float z2, float x3, float y3, float z3,
        float nx, float ny, float nz
    ) {
        addVertex(pose, buffer, color, x0, y0, z0, nx, ny, nz);
        addVertex(pose, buffer, color, x1, y1, z1, nx, ny, nz);
        addVertex(pose, buffer, color, x2, y2, z2, nx, ny, nz);
        addVertex(pose, buffer, color, x3, y3, z3, nx, ny, nz);
    }

    private static void addVertex(
        PoseStack.Pose pose, VertexConsumer buffer, int color,
        float x, float y, float z, float nx, float ny, float nz
    ) {
        buffer.addVertex(pose, x, y, z)
            .setColor(color)
            .setUv(0.5f, 0.5f)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(0xF000F0)
            .setNormal(pose, nx, ny, nz);
    }

    private static int packColor(float r, float g, float b, int alpha) {
        int ai = Math.max(0, Math.min(255, alpha));
        int ri = Math.max(0, Math.min(255, Math.round(r * 255.0f)));
        int gi = Math.max(0, Math.min(255, Math.round(g * 255.0f)));
        int bi = Math.max(0, Math.min(255, Math.round(b * 255.0f)));
        return (ai << 24) | (ri << 16) | (gi << 8) | bi;
    }

    private static LayerSpec[] getOrCreateLayers(BlockPos pos, int beaconRadius) {
        long key = pos.asLong();
        CachedLayers cached = CACHE.get(key);
        if (cached != null && cached.beaconRadius() == beaconRadius) {
            return cached.layers();
        }
        if (CACHE.size() > 256) {
            CACHE.clear();
        }
        double minHeight = computeMinHeight(beaconRadius);
        double maxHeight = computeMaxHeight(beaconRadius);
        double heightSpanRatio = Math.max(1.0, maxHeight / minHeight);
        double topRadius = BASE_RADIUS * Math.pow(maxHeight / BASE_MIN_HEIGHT, RADIUS_EXP);
        LayerSpec[] layers = new LayerSpec[MAX_LAYERS];
        for (int n = 1; n <= MAX_LAYERS; n++) {
            double t = (double) (n - 1) / 9.0;
            double height = minHeight * Math.pow(heightSpanRatio, t);
            double absRatio = height / BASE_MIN_HEIGHT;
            double radius = Math.max(BASE_RADIUS, topRadius * Math.pow(LAYER_RADIUS_STEP, MAX_LAYERS - n));
            double thickness = BASE_THICKNESS * Math.pow(absRatio, THICKNESS_EXP);
            double omega = BASE_OMEGA * Math.pow(BASE_RADIUS / radius, OMEGA_EXP);
            double arriveSec = BeaconBeamKinematics.secondsAtHeight(height) + CLOUD_APPEAR_DELAY_SEC;
            double growDuration = CLOUD_GROW_DURATION_BASE + CLOUD_GROW_DURATION_PER_LEVEL * (double) n;
            long[] seed = new long[]{mix64(key ^ -7046029254386353131L * (long) n)};
            int innerCount = 5;
            int mainCount = 7;
            int outerCount = 6;
            CloudCluster[] clusters = new CloudCluster[innerCount + mainCount + outerCount];
            int idx = 0;
            for (int i = 0; i < innerCount; i++) {
                double baseAngle = Math.PI * 2.0 * (double) i / (double) innerCount + nextRange(seed, -0.25, 0.25);
                double r = radius * (0.72 + nextRange(seed, -0.05, 0.06));
                double yOff = thickness * nextRange(seed, -0.65, 0.65);
                double spd = omega * (1.28 + nextRange(seed, -0.14, 0.18));
                double driftMult = nextRange(seed, 3.2, 4.0);
                double evapOff = nextRange(seed, 0.04, 0.14);
                float len = (float) (radius * nextRange(seed, 0.26, 0.42));
                float wid = (float) (radius * nextRange(seed, 0.1, 0.17));
                float thk = (float) (thickness * nextRange(seed, 0.55, 0.8));
                CloudPart[] parts = new CloudPart[]{
                    new CloudPart(0.0f, 0.0f, 0.0f, wid * 0.5f, thk * 0.5f, len * 0.5f),
                    new CloudPart(wid * (float) nextRange(seed, -0.32, 0.32), thk * 0.32f, len * (float) nextRange(seed, -0.3, 0.3), wid * 0.34f, thk * 0.32f, len * 0.34f)
                };
                clusters[idx++] = new CloudCluster(r, yOff, baseAngle, spd, Math.hypot((double) len * 0.7, (double) wid * 0.7), driftMult, evapOff, parts);
            }
            for (int i = 0; i < mainCount; i++) {
                double baseAngle = Math.PI * 2.0 * (double) i / (double) mainCount + nextRange(seed, -0.2, 0.2);
                double r = radius * (1.0 + nextRange(seed, -0.07, 0.07));
                double yOff = thickness * nextRange(seed, -0.45, 0.45);
                double spd = omega * (1.0 + nextRange(seed, -0.12, 0.12));
                double driftMult = nextRange(seed, 3.0, 3.7);
                double evapOff = nextRange(seed, 0.0, 0.08);
                float len = (float) (radius * nextRange(seed, 0.32, 0.52));
                float wid = (float) (radius * nextRange(seed, 0.17, 0.27));
                float thk = (float) (thickness * nextRange(seed, 0.8, 1.0));
                CloudPart[] parts = new CloudPart[]{
                    new CloudPart(0.0f, 0.0f, 0.0f, wid * 0.5f, thk * 0.5f, len * 0.5f),
                    new CloudPart(wid * (float) nextRange(seed, -0.28, 0.28), thk * 0.34f, len * (float) nextRange(seed, -0.22, 0.22), wid * 0.36f, thk * 0.32f, len * 0.32f),
                    new CloudPart(wid * (float) nextRange(seed, -0.36, 0.36), -thk * 0.34f, len * (float) nextRange(seed, 0.25, 0.48) * (nextDouble(seed) < 0.5 ? -1.0f : 1.0f), wid * 0.3f, thk * 0.32f, len * 0.28f)
                };
                clusters[idx++] = new CloudCluster(r, yOff, baseAngle, spd, Math.hypot((double) len * 0.8, (double) wid * 0.8), driftMult, evapOff, parts);
            }
            for (int i = 0; i < outerCount; i++) {
                double baseAngle = Math.PI * 2.0 * (double) i / (double) outerCount + nextRange(seed, -0.28, 0.28);
                double r = radius * (1.28 + nextRange(seed, -0.06, 0.09));
                double yOff = thickness * nextRange(seed, -0.8, 0.8);
                double spd = omega * (0.7 + nextRange(seed, -0.1, 0.12));
                double driftMult = nextRange(seed, 3.3, 4.0);
                double evapOff = nextRange(seed, 0.05, 0.14);
                float len = (float) (radius * nextRange(seed, 0.36, 0.58));
                float wid = (float) (radius * nextRange(seed, 0.14, 0.24));
                float thk = (float) (thickness * nextRange(seed, 0.6, 0.85));
                float sign = nextDouble(seed) < 0.5 ? -1.0f : 1.0f;
                CloudPart[] parts = new CloudPart[]{
                    new CloudPart(0.0f, 0.0f, 0.0f, wid * 0.5f, thk * 0.5f, len * 0.5f),
                    new CloudPart(wid * (float) nextRange(seed, -0.32, 0.32), thk * 0.3f * sign, len * (float) nextRange(seed, -0.36, 0.36), wid * 0.34f, thk * 0.3f, len * 0.34f)
                };
                clusters[idx++] = new CloudCluster(r, yOff, baseAngle, spd, Math.hypot((double) len * 0.75, (double) wid * 0.75), driftMult, evapOff, parts);
            }
            layers[n - 1] = new LayerSpec(n, height, radius, radius * 1.48, thickness, arriveSec, growDuration, clusters);
        }
        CACHE.put(key, new CachedLayers(beaconRadius, layers));
        return layers;
    }

    private static long mix64(long z) {
        z = (z ^ (z >>> 30)) * -4658895280553007687L;
        z = (z ^ (z >>> 27)) * -7723592293110705685L;
        return z ^ (z >>> 31);
    }

    private static double nextDouble(long[] state) {
        state[0] = mix64(state[0] + -7046029254386353131L);
        return (double) ((state[0] >>> 11) & 0x1FFFFFFFFFFFFFL) / 9.007199254740992E15;
    }

    private static double nextRange(long[] state, double min, double max) {
        return min + (max - min) * nextDouble(state);
    }

    private static final class LayerColorState {
        int prevColor = -1;
        int targetColor = -1;
        double changeTimeSec = -1.0E9;
        boolean initialized = false;
    }

    private record LayerSpec(int levelIndex, double relHeight, double orbitRadius, double outerRadius, double thickness, double arriveSeconds, double growDuration, CloudCluster[] clusters) {}
    private record CloudCluster(double orbitRadius, double yOffset, double initialAngle, double angularSpeed, double boundRadius, double driftMultiplier, double evapOffset, CloudPart[] parts) {}
    private record CachedLayers(int beaconRadius, LayerSpec[] layers) {}
    private record CloudPart(float radialOff, float yOff, float tangOff, float halfRadial, float halfY, float halfTang) {}
}
