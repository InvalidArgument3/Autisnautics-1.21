package com.murllo.beacon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.murllo.beacon.BeaconOptics;
import com.murllo.beacon.network.SyncBeaconBeamsPayload.BeamEntry;
import com.murllo.beacon.network.SyncBeaconBeamsPayload.InheritedFunnel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.FrustumIntersection;

import java.util.List;

import static com.murllo.beacon.client.BeaconEffectMesh.TAU;
import static com.murllo.beacon.client.BeaconEffectMesh.clamp;

/** Age drives one-shot events. World time drives idle motion, including on already active beacons. */
public final class BeaconPowerRenderer {
    private static final int CURVE_LUT_SIZE = 128;
    private static final int MAX_VORTEX = 600;
    private static final int MAX_DEBRIS = 200;
    private static final double GLINT_SIN_THRESHOLD = 0.4641588833612779; // 0.01^(1/6)
    private static final double GLINT_STEP_BASE = 0.85;
    private static final int[] SHAPE_SIDES = {0, 3, 4, 5, 6, 8};
    private static final double INHERITED_FUNNEL_MAX_HEIGHT = BeaconSkyEffects.BRIDGE_HEIGHT - 3.0;

    private static final BeaconEffectMesh.BufferSink SHARED_SINK = new BeaconEffectMesh.BufferSink();
    private static final BeaconEffectMesh LOCAL_MESH = new BeaconEffectMesh();
    private static final float[] CURVE_LUT = new float[CURVE_LUT_SIZE + 1];
    private static double cachedCurveValue = Double.NaN;

    // Static per-index pseudo-random lookup tables (eliminates ~2,500 Math.floor/fract calls per beacon per frame).
    private static final float[] VORTEX_EXTENT_MUL = new float[MAX_VORTEX];
    private static final float[] VORTEX_SPEED_MUL = new float[MAX_VORTEX];
    private static final float[] VORTEX_U0 = new float[MAX_VORTEX];
    private static final float[] VORTEX_ANG0 = new float[MAX_VORTEX];
    private static final float[] VORTEX_SIZE = new float[MAX_VORTEX];

    private static final float[] DEBRIS_SEED = new float[MAX_DEBRIS];
    private static final float[] DEBRIS_SPEED_MUL = new float[MAX_DEBRIS];
    private static final float[] DEBRIS_RAD_MUL = new float[MAX_DEBRIS];
    private static final float[] DEBRIS_ANG0 = new float[MAX_DEBRIS];
    private static final float[] DEBRIS_WOBBLE0 = new float[MAX_DEBRIS];
    private static final float[] DEBRIS_SIZE_MUL = new float[MAX_DEBRIS];

    static {
        for (int i = 0; i < MAX_VORTEX; i++) {
            double seed = fract((i + 1) * 0.75487766);
            VORTEX_EXTENT_MUL[i] = (float) (0.45 + 0.55 * seed);
            VORTEX_SPEED_MUL[i] = (float) (0.21 + 0.08 * seed);
            VORTEX_U0[i] = (float) fract(i * 0.56984);
            VORTEX_ANG0[i] = (float) fract(i * 0.61803);
            VORTEX_SIZE[i] = (float) (0.043 + seed * 0.074);
        }
        for (int i = 0; i < MAX_DEBRIS; i++) {
            double seed = fract((i + 1) * 0.75487766);
            DEBRIS_SEED[i] = (float) seed;
            DEBRIS_SPEED_MUL[i] = (float) (0.44 + seed * 0.08);
            DEBRIS_RAD_MUL[i] = (float) (0.94 + 0.12 * seed);
            DEBRIS_ANG0[i] = (float) (i * 2.399963);
            DEBRIS_WOBBLE0[i] = (float) (i * 2.14);
            DEBRIS_SIZE_MUL[i] = (float) (0.65 + 0.6 * fract(i * 0.437));
        }
    }

    private BeaconPowerRenderer() {}

    public static void render(PoseStack.Pose pose, MultiBufferSource buffers, BeamEntry beam,
                              Vec3 base, Vec3 up, double ticks, double time, double maxDist, float visibility, long dayTime) {
        if (base.lengthSqr() >= 4096.0 * 4096.0 || visibility < 0.005f) return;
        VertexConsumer buffer = buffers.getBuffer(BeaconRenderTypes.TRANSLUCENT);
        BeaconEffects globalFx = BeaconClientConfig.get().effects;
        SHARED_SINK.bind(pose, buffer);
        try {
            drawInternal(SHARED_SINK, BeaconFrustum.NONE, globalFx, globalFx.shape.sides, beam,
                base.x, base.y, base.z, up.x, up.y, up.z, ticks, time, maxDist, visibility, BeaconSkyEffects.night(dayTime));
        } finally {
            SHARED_SINK.unbind();
        }
    }

    public static double nightFactor(long dayTime) {
        return BeaconSkyEffects.night(dayTime);
    }

    /** Batched zero-allocation entry point invoked by {@code LevelRendererMixin} on the shared translucent buffer. */
    public static void renderBatched(VertexConsumer translucentBuffer, BeaconFrustum frustum, BeaconEffects fx,
                                     BeamEntry beam, double baseX, double baseY, double baseZ,
                                     double upX, double upY, double upZ,
                                     double ticks, double time, double maxDist, float visibility, double night) {
        renderBatched(translucentBuffer, frustum, fx, fx.shape.sides, beam,
            baseX, baseY, baseZ, upX, upY, upZ, ticks, time, maxDist, visibility, night);
    }

    /** Batched zero-allocation entry point with explicit global default shape sides and unified shell depth mapping. */
    public static void renderBatched(VertexConsumer translucentBuffer, BeaconFrustum frustum, BeaconEffects fx,
                                     int defaultShapeSides, BeamEntry beam,
                                     double baseX, double baseY, double baseZ,
                                     double upX, double upY, double upZ,
                                     double ticks, double time, double shellStart, double shellMax,
                                     float effectiveFar, float visibility, double night) {
        if (baseX * baseX + baseY * baseY + baseZ * baseZ >= 4096.0 * 4096.0 || visibility < 0.005f) return;
        SHARED_SINK.bindIdentity(translucentBuffer);
        try {
            drawInternal(SHARED_SINK, frustum, fx, defaultShapeSides, beam, baseX, baseY, baseZ, upX, upY, upZ,
                ticks, time, shellStart, shellMax, effectiveFar, visibility, night);
        } finally {
            SHARED_SINK.unbind();
        }
    }

    /** Batched zero-allocation entry point with explicit global default shape sides for uncustomized inherited rings. */
    public static void renderBatched(VertexConsumer translucentBuffer, BeaconFrustum frustum, BeaconEffects fx,
                                     int defaultShapeSides, BeamEntry beam,
                                     double baseX, double baseY, double baseZ,
                                     double upX, double upY, double upZ,
                                     double ticks, double time, double maxDist, float visibility, double night) {
        if (baseX * baseX + baseY * baseY + baseZ * baseZ >= 4096.0 * 4096.0 || visibility < 0.005f) return;
        SHARED_SINK.bindIdentity(translucentBuffer);
        try {
            drawInternal(SHARED_SINK, frustum, fx, defaultShapeSides, beam, baseX, baseY, baseZ, upX, upY, upZ,
                ticks, time, maxDist, visibility, night);
        } finally {
            SHARED_SINK.unbind();
        }
    }

    static void draw(BeaconEffectMesh.Sink sink, BeaconEffects fx, BeamEntry beam, Vec3 base, Vec3 up,
                     double ticks, double time, double maxDist, double visibility, double night) {
        drawInternal(sink, BeaconFrustum.NONE, fx, fx.shape.sides, beam, base.x, base.y, base.z, up.x, up.y, up.z,
            ticks, time, maxDist, visibility, night);
    }

    static void draw(BeaconEffectMesh.Sink sink, BeaconFrustum frustum, BeaconEffects fx, BeamEntry beam, Vec3 base, Vec3 up,
                     double ticks, double time, double maxDist, double visibility, double night) {
        drawInternal(sink, frustum, fx, fx.shape.sides, beam, base.x, base.y, base.z, up.x, up.y, up.z,
            ticks, time, maxDist, visibility, night);
    }

    static double inheritedRingStep(int ownLevels, int extraCount) {
        if (extraCount <= 0) return 5.6;
        double baseTopH = 11.0 + 5.6 * (ownLevels - 1);
        double available = Math.max(0.0, INHERITED_FUNNEL_MAX_HEIGHT - baseTopH);
        return (extraCount * 5.6 <= available) ? 5.6 : (available / extraCount);
    }

    private static void drawInternal(BeaconEffectMesh.Sink sink, BeaconFrustum frustum, BeaconEffects fx,
                                     int defaultShapeSides, BeamEntry beam,
                                     double baseX, double baseY, double baseZ, double upX, double upY, double upZ,
                                     double ticks, double time, double maxDist, double visibility, double night) {
        drawInternal(sink, frustum, fx, defaultShapeSides, beam, baseX, baseY, baseZ, upX, upY, upZ,
            ticks, time, maxDist, maxDist, (float) Math.max(64.0, maxDist / 0.86), visibility, night);
    }

    private static void drawInternal(BeaconEffectMesh.Sink sink, BeaconFrustum frustum, BeaconEffects fx,
                                     int defaultShapeSides, BeamEntry beam,
                                     double baseX, double baseY, double baseZ, double upX, double upY, double upZ,
                                     double ticks, double time, double shellStart, double shellMax,
                                     float effectiveFar, double visibility, double night) {
        int tiers = Math.min(10, beam.pyramidLevels());
        if (tiers < 1 || ticks <= 0.0 || beam.paused() || visibility < 0.005) return;

        BeaconSkyEffects.draw(sink, frustum, baseX, baseY, baseZ, upX, upY, upZ,
            shellStart, shellMax, effectiveFar, beam, fx, ticks, time, night, visibility);

        double distSq = baseX * baseX + baseY * baseY + baseZ * baseZ;
        if (distSq >= 1024.0 * 1024.0) return;
        double distance = Math.sqrt(distSq);
        double alpha = visibility * clamp((1024.0 - distance) / 256.0);
        if (alpha < 0.005) return;

        double near = clamp((256.0 - distance) / 64.0);
        boolean anyLocal = fx.funnel || fx.debris || (near > 0.0 && (fx.vortex || fx.pyramidGlint
            || fx.nozzle || fx.pressureRings || fx.containment
            || (ticks < 56.0 && (fx.ignition || fx.plates || fx.sparks))));
        if (!anyLocal) return;

        double scale = BeaconDepthProjection.shellScale(distance, shellStart, shellMax);
        BeaconEffectMesh g = LOCAL_MESH;
        g.reset(sink, frustum, baseX, baseY, baseZ, upX, upY, upZ, scale, alpha);

        // Coarse whole-local-volume cylinder/AABB frustum rejection before descending into sub-effects.
        int extraCount = beam.inheritedFunnels().size();
        double baseTopH = 11.0 + 5.6 * (tiers - 1);
        double funnelTopH = extraCount > 0 ? baseTopH + inheritedRingStep(tiers, extraCount) * extraCount : baseTopH;
        double topConeIdx = (funnelTopH - 11.0) / 5.6;
        double topH = funnelTopH + 5.6 + 2.0;
        double maxR = Math.max((4.35 + 2.85 * Math.max(tiers, topConeIdx)) * 1.18, fx.radius + 2.0);
        if (ticks < 34.0 && fx.ignition) {
            maxR = Math.max(maxR, 36.0 + tiers * 1.5);
        }
        if (!g.cylinderInFrustum(-tiers - 1.0, topH, maxR + 2.0)) return;

        if (fx.funnel) funnel(g, beam, fx, defaultShapeSides, tiers, ticks, time, fx.funnelLongRange ? 1.0 : near);
        if (fx.debris) orbit(g, beam, fx, tiers, ticks, time, fx.debrisLongRange ? 1.0 : near);
        if (near <= 0.0) return;
        if (ticks < 56.0) ignite(g, beam, fx, tiers, ticks, near);
        if (fx.nozzle || fx.pressureRings || fx.containment) shaft(g, beam, fx, tiers, ticks, time, near);
        if (fx.vortex || fx.pyramidGlint) particles(g, beam, fx, tiers, ticks, time, near);
    }

    static int color(BeaconEffects.Tint mode, BeamEntry beam, double height) {
        return color(mode, beam, height, 0xffffff);
    }

    static int color(BeaconEffects.Tint mode, BeamEntry beam, double height, int customRgb) {
        return switch (mode) {
            case BEAM -> beam.colorAtHeight(height);
            case WHITE -> 0xffffff;
            case BLOCK -> beam.optics().baseColor();
            case SPECTRUM -> Mth.hsvToRgb((float) fract(height / 49.0), 0.75f, 1.0f);
            case CUSTOM -> customRgb & 0xffffff;
        };
    }

    /** Returns a constant RGB if the tint mode does not vary with height, or -1 if per-height sampling is needed. */
    private static int constantColorOrDynamic(BeaconEffects.Tint mode, BeamEntry beam, int customRgb) {
        return switch (mode) {
            case WHITE -> 0xffffff;
            case BLOCK -> beam.optics().baseColor() & 0xffffff;
            case CUSTOM -> customRgb & 0xffffff;
            case BEAM -> (beam.colorBands() == null || beam.colorBands().size() <= 1)
                ? (beam.colorAtHeight(0.0) & 0xffffff)
                : -1;
            case SPECTRUM -> -1;
        };
    }

    private static float[] ensureCurveLut(double curve) {
        if (curve != cachedCurveValue) {
            double exp = 1.0 + curve;
            for (int i = 0; i <= CURVE_LUT_SIZE; i++) {
                double x = (double) i / CURVE_LUT_SIZE;
                CURVE_LUT[i] = (float) Math.pow(x, exp);
            }
            cachedCurveValue = curve;
        }
        return CURVE_LUT;
    }

    private static double evalCurve(float[] lut, double oneMinusU) {
        if (oneMinusU <= 0.0) return 0.0;
        if (oneMinusU >= 1.0) return 1.0;
        double scaled = oneMinusU * CURVE_LUT_SIZE;
        int idx = (int) scaled;
        double frac = scaled - idx;
        float a = lut[idx];
        return a + (lut[idx + 1] - a) * frac;
    }

    private static void ignite(BeaconEffectMesh g, BeamEntry beam, BeaconEffects fx, int n, double ticks, double near) {
        BeaconOptics optics = beam.optics();
        if (fx.ignition && ticks < 34.0) {
            int rgb = color(fx.ignitionColor, beam, 0.5, fx.ignitionRgb);
            // The two fronts stay at the beacon's equator. The second, high shockwave has its own timing.
            for (int i = 0; i < 2; i++) {
                double t = (ticks - i * 1.3) / 32.0;
                if (t <= 0.0 || t >= 1.0) continue;
                double r = 0.7 + (35.0 + n * 1.5) * t;
                int sides = fx.ignitionShape.sides == 0 ? circleSides(r, g.distance) : fx.ignitionShape.sides;
                g.loop(0.5, r, sides, Math.PI / sides, rgb, near * (1.0 - t * t), i == 0 ? 0.105 : 0.045);
            }
        }
        if (fx.plates && g.sphereInFrustum(25.0, 27.0)) {
            int constRgb = constantColorOrDynamic(fx.ignitionColor, beam, fx.ignitionRgb);
            for (int i = 0; i < 8; i++) {
                double t = (ticks - 1.0 - i * 1.4) / 42.0;
                double h = 0.8 + 49.0 * t;
                if (t <= 0.0 || t >= 1.0 || !optics.visibleAt(h)) continue;
                int rgb = constRgb >= 0 ? constRgb : color(fx.ignitionColor, beam, h, fx.ignitionRgb);
                g.loop(h, 0.53 + 1.8 * t, 4, i * 0.44 + t * 3.0, rgb, near * (1.0 - t * t), 0.023);
            }
        }
        if (!fx.sparks) return;
        int vis = g.intersectFrustum(7.0, 14.0 + n * 0.5);
        if (vis == FrustumIntersection.OUTSIDE) return;
        boolean cullPt = vis == FrustumIntersection.INTERSECT;
        int constRgb = constantColorOrDynamic(fx.ignitionColor, beam, fx.ignitionRgb);
        int count = 26 + 11 * n;
        for (int i = 0; i < count; i++) {
            double seed = fract((i + 1) * 0.754877666);
            double t = (ticks - 1.0 - fract(i * 0.3673) * 5.0) / (21.0 + 17.0 * seed);
            if (t <= 0.0 || t >= 1.0) continue;
            double h = 1.0 + (3.0 + 10.0 * seed) * (2.0 * t - t * t);
            if (!optics.visibleAt(h)) continue;
            double r = 0.24 + (3.0 + n * 0.5 + 6.0 * fract(i * 0.577)) * t;
            float ang = (float) (i * 2.39996);
            int rgb = constRgb >= 0 ? constRgb : color(fx.ignitionColor, beam, h, fx.ignitionRgb);
            g.sparkAt(h, r, Mth.cos(ang), Mth.sin(ang), 0.055 + 0.11 * seed, rgb, near * (1.0 - t * t), cullPt);
        }
    }

    private static void funnel(BeaconEffectMesh g, BeamEntry beam, BeaconEffects fx, int defaultShapeSides, int n,
                               double ticks, double time, double alpha) {
        if (alpha <= 0.0) return;
        List<InheritedFunnel> inherited = beam.inheritedFunnels();
        int extraCount = inherited.size();
        double baseTopH = 11.0 + 5.6 * (n - 1);
        double extraStep = inheritedRingStep(n, extraCount);
        double topH = (extraCount > 0 ? baseTopH + extraStep * extraCount : baseTopH) + 0.5;
        double midH = 0.5 * (11.0 + topH);
        double maxConeIdx = extraCount > 0 ? (baseTopH + extraStep * extraCount - 11.0) / 5.6 : (n - 1);
        double maxR = (4.35 + 2.85 * maxConeIdx) * 1.18;
        if (!g.sphereInFrustum(midH, Math.hypot(maxR, topH - midH) + 1.0)) return;

        BeaconOptics optics = beam.optics();
        int fixedSides = fx.shape.sides;
        int constRgb = constantColorOrDynamic(fx.funnelColor, beam, fx.funnelRgb);
        int totalRings = n + extraCount;
        boolean idle = ticks >= 21.0 + 7.0 * (totalRings - 1) + 15.0;
        double dist = g.distance;
        boolean clipped = false;
        int ownEffect = beam.effectIndex();
        for (int i = 0; i < n; i++) {
            double t = idle ? 1.0 : clamp((ticks - 21.0 - i * 7.0) / 15.0);
            if (t <= 0.0) {
                clipped = true;
                break;
            }
            double h = 11.0 + 5.6 * i;
            if (fx.resonance) h += 0.32 * BeaconEffectMesh.sin(time * 1.32 - i * 0.77);
            if (!optics.visibleAt(h)) {
                clipped = true;
                break;
            }
            double om = 1.0 - t;
            double r = (4.35 + 2.85 * i) * (1.0 - om * om * om);
            if (fx.contractions) {
                double s = BeaconEffectMesh.sin(time * 0.78 - 0.48 * i);
                if (s > 0.0) {
                    double s2 = s * s;
                    double s4 = s2 * s2;
                    r *= 1.0 - 0.12 * (s4 * s2 * s);
                }
            }
            int sides = fixedSides > 0 ? fixedSides : circleSides(r, Math.max(dist, h * 0.5));
            double angle = Math.PI / sides;
            if (fx.rotate) angle += time * ((i & 1) == 0 ? 0.19 : -0.16) + i * 0.31;
            int rgb = fx.funnelPerLevelColors
                ? fx.funnelLevelRgb[i]
                : (constRgb >= 0 ? constRgb : color(fx.funnelColor, beam, h, fx.funnelRgb));
            BeaconSpellCircleRenderer.draw(
                g, h, r, fixedSides, angle, ownEffect, i,
                rgb, alpha * t, 0.038 + i * 0.002, time, fx.rotate
            );
        }

        if (clipped || extraCount <= 0) return;

        // Extra spell-circle funnel rings continuing above the beacon's own funnel,
        // inheriting each connected source beacon's effect sigil, geometric shape, and color.
        for (int k = 0; k < extraCount; k++) {
            int ringIdx = n + k;
            double t = idle ? 1.0 : clamp((ticks - 21.0 - ringIdx * 7.0) / 15.0);
            if (t <= 0.0) break;
            double baseH = baseTopH + extraStep * (k + 1);
            double h = baseH;
            if (fx.resonance) h += 0.32 * BeaconEffectMesh.sin(time * 1.32 - ringIdx * 0.77);
            if (!optics.visibleAt(h)) break;
            double coneIdx = (baseH - 11.0) / 5.6;
            double om = 1.0 - t;
            double r = (4.35 + 2.85 * coneIdx) * (1.0 - om * om * om);
            if (fx.contractions) {
                double s = BeaconEffectMesh.sin(time * 0.78 - 0.48 * ringIdx);
                if (s > 0.0) {
                    double s2 = s * s;
                    double s4 = s2 * s2;
                    r *= 1.0 - 0.12 * (s4 * s2 * s);
                }
            }
            InheritedFunnel inh = inherited.get(k);
            int inhFixedSides = (inh.shape() >= 0 && inh.shape() < SHAPE_SIDES.length)
                ? SHAPE_SIDES[inh.shape()]
                : defaultShapeSides;
            int sides = inhFixedSides > 0 ? inhFixedSides : circleSides(r, Math.max(dist, baseH * 0.5));
            double angle = Math.PI / sides;
            if (fx.rotate) angle += time * ((ringIdx & 1) == 0 ? 0.19 : -0.16) + ringIdx * 0.31;
            int rgb = inh.rgb() & 0xFFFFFF;
            double thickness = 0.038 + Math.min(ringIdx, 16) * 0.002;
            BeaconSpellCircleRenderer.draw(
                g, h, r, inhFixedSides, angle, inh.effectIndex(), Math.min(9, ringIdx),
                rgb, alpha * t, thickness, time, fx.rotate
            );
        }
    }

    static int circleSides(double radius, double distance) {
        int raw = (int) Math.ceil(24.0 + 64.0 * Math.sqrt(radius / Math.max(4.0, distance)));
        int clamped = Math.clamp(raw, 24, 112);
        return (clamped + 1) & ~1;
    }

    private static void shaft(BeaconEffectMesh g, BeamEntry beam, BeaconEffects fx, int n,
                              double ticks, double time, double alpha) {
        alpha *= clamp(ticks / 12.0);
        if (alpha < 0.005) return;
        BeaconOptics optics = beam.optics();
        boolean customVortex = fx.vortexColor == BeaconEffects.Tint.CUSTOM;
        boolean customFunnel = fx.funnelColor == BeaconEffects.Tint.CUSTOM;
        if (fx.nozzle && optics.visibleAt(1.02)) {
            for (int i = 0; i < 2; i++) {
                double h = 1.02 + i * 0.10;
                g.loop(h, 0.59 + i * 0.11, 4, time * (i == 0 ? 1.2 : -0.8),
                    customVortex ? fx.vortexRgb : beam.colorAtHeight(h), alpha, 0.022);
            }
        }
        if (fx.pressureRings) {
            double span = 10.0 + 1.2 * n;
            if (g.sphereInFrustum(1.2 + 0.5 * span, 0.5 * span + 1.5)) {
                for (int i = 0; i < 3; i++) {
                    double u = fract(time * 0.29 + i * (1.0 / 3.0));
                    double h = 1.2 + u * span;
                    if (ticks * 5.0 < h || !optics.visibleAt(h)) continue;
                    g.loop(h, 0.35 + u * 0.38, 16, 0.0,
                        customVortex ? fx.vortexRgb : beam.colorAtHeight(h), alpha * Mth.sin((float) (Math.PI * u)), 0.019);
                }
            }
        }
        if (fx.containment) {
            int count = 1 + n / 3;
            double maxH = 13.0 + (count - 1) * 5.7 + 1.0;
            if (g.sphereInFrustum(0.5 * (13.0 + maxH), 0.5 * (maxH - 13.0) + 3.0)) {
                for (int i = 0; i < count; i++) {
                    double h = 13.0 + i * 5.7 + 0.38 * BeaconEffectMesh.sin(time + i);
                    if (!optics.visibleAt(h)) break;
                    double progress = clamp((ticks - 18.0 - i * 6.0) / 12.0);
                    if (progress <= 0.0) continue;
                    g.loop(h, 1.12 + 0.21 * i, 4, time * ((i & 1) == 0 ? 0.9 : -0.9) + i,
                        customFunnel ? fx.funnelRgb : beam.colorAtHeight(h), alpha * progress, 0.026);
                }
            }
        }
    }

    private static void particles(BeaconEffectMesh g, BeamEntry beam, BeaconEffects fx, int n,
                                  double ticks, double time, double alpha) {
        double start = clamp((ticks - 9.0) / 27.0);
        if (start <= 0.0) return;
        double startAlpha = start * alpha;
        if (startAlpha < 0.01) return;

        double dist = g.distance;
        int step = dist < 48.0 ? 1 : dist < 104.0 ? 2 : dist < 176.0 ? 4 : 8;
        double lodSizeBoost = step == 1 ? 1.0 : step == 2 ? 1.15 : 1.3;
        double phase = fract(beam.pos().getX() * 0.23 + beam.pos().getZ() * 0.51);
        BeaconOptics optics = beam.optics();

        if (fx.pyramidGlint) {
            int vis = g.intersectFrustum(-0.5 * n, n + 2.5);
            if (vis != FrustumIntersection.OUTSIDE) {
                boolean cullPt = vis == FrustumIntersection.INTERSECT;
                int baseRgb = fx.vortexColor == BeaconEffects.Tint.CUSTOM ? fx.vortexRgb : optics.baseColor();
                double stepAngle = GLINT_STEP_BASE * step;
                double sCos = Math.cos(stepAngle);
                double sSin = Math.sin(stepAngle);
                double curAngle = 2.4 * time;
                double sinV = Math.sin(curAngle);
                double cosV = Math.cos(curAngle);
                int total = n * 13;
                double size = 0.07 * lodSizeBoost;
                for (int i = 0; i < total; i += step) {
                    if (sinV > GLINT_SIN_THRESHOLD) {
                        double s2 = sinV * sinV;
                        double op = startAlpha * (s2 * s2 * s2);
                        if (op >= 0.01) {
                            int layer = i % n;
                            double edge = layer + 0.6 + 0.8 * fract(i * 0.317);
                            double x = (2.0 * fract(i * 0.618 + phase) - 1.0) * edge;
                            double z = (i & 2) == 0 ? edge : -edge;
                            double h = 0.045 - layer;
                            if ((i & 1) == 0) {
                                g.sparkOffset(h, x, z, size, baseRgb, op, cullPt);
                            } else {
                                g.sparkOffset(h, z, x, size, baseRgb, op, cullPt);
                            }
                        }
                    }
                    double nextSin = sinV * sCos + cosV * sSin;
                    double nextCos = cosV * sCos - sinV * sSin;
                    sinV = nextSin;
                    cosV = nextCos;
                }
            }
        }
        if (!fx.vortex) return;

        double maxH = 4.7 + n * 0.83;
        double minH = 0.7 - (n + 0.35);
        double midH = 0.5 * (minH + maxH);
        int vis = g.intersectFrustum(midH, Math.hypot(n + 1.0, maxH - midH) + 1.0);
        if (vis == FrustumIntersection.OUTSIDE) return;
        boolean cullPt = vis == FrustumIntersection.INTERSECT;

        int count = Math.min(MAX_VORTEX, fx.vortexByLevel ? fx.particles * n / 10 : fx.particles);
        int constRgb = constantColorOrDynamic(fx.vortexColor, beam, fx.vortexRgb);
        float[] curveLut = ensureCurveLut(fx.curve);
        double timeSpeed = time * fx.vortexSpeed;
        double spiralTimeOffset = fx.spiral ? fract(-timeSpeed * 0.13) : 0.0;
        double baseTurnOffset = phase + spiralTimeOffset;
        boolean spiral = fx.spiral;
        double extentBase = n + 0.35;
        double topBias = 4.0 + n * 0.83;
        double pSize = fx.particleSize * lodSizeBoost;
        int effLimit = optics.effectsLimit();

        double bx = g.bx, by = g.by, bz = g.bz;
        double rx = g.rx, ry = g.ry, rz = g.rz;
        double fxv = g.fx, fyv = g.fy, fzv = g.fz;
        double ux = g.ux, uy = g.uy, uz = g.uz;
        double scale = g.scale;
        BeaconFrustum fr = g.frustum;

        for (int i = 0; i < count; i += step) {
            double rawU = timeSpeed * VORTEX_SPEED_MUL[i] + VORTEX_U0[i] + phase;
            double u = rawU - Math.floor(rawU);
            double extent = extentBase * VORTEX_EXTENT_MUL[i];
            double h = 0.7 - extent + (extent + topBias) * u;
            if (effLimit != 0 && h >= effLimit) continue;

            double fade = 1.0;
            if (u < 0.2) fade = 5.0 * u;
            else if (u > 0.75) fade = 4.0 * (1.0 - u);
            double op = startAlpha * fade;
            if (op < 0.01) continue;

            double radius = 0.28 + extent * evalCurve(curveLut, 1.0 - u);
            double ang = TAU * (VORTEX_ANG0[i] + baseTurnOffset + (spiral ? u * 1.24 : 0.0));
            double lx = radius * BeaconEffectMesh.cos(ang);
            double lz = radius * BeaconEffectMesh.sin(ang);
            double px = bx + ux * h + rx * lx + fxv * lz;
            double py = by + uy * h + ry * lx + fyv * lz;
            double pz = bz + uz * h + rz * lx + fzv * lz;
            double sz = pSize * VORTEX_SIZE[i];
            if (cullPt && !fr.testSphere(px, py, pz, sz * scale * 1.6)) continue;

            int rgb = constRgb >= 0 ? constRgb : color(fx.vortexColor, beam, h > 0.0 ? h : 0.0, fx.vortexRgb);
            g.spark(px, py, pz, sz, rgb, op);
        }
    }

    private static void orbit(BeaconEffectMesh g, BeamEntry beam, BeaconEffects fx, int n,
                              double ticks, double time, double alpha) {
        if (alpha <= 0.0 || ticks <= 8.0) return;
        double radius = fx.radius * (fx.radiusByLevel ? 0.38 + 0.062 * n : 1.0);
        double beltCenterH = 5.7 + n * 0.33;
        double tiltSpread = fx.tilt ? radius * 0.07 : 0.0;
        double boundR = radius * 1.08 + 1.5;
        if (!g.cylinderInFrustum(0.5 - tiltSpread, beltCenterH + 2.0 + tiltSpread, boundR)) return;
        int vis = g.intersectFrustum(beltCenterH, boundR + tiltSpread + 1.0);
        if (vis == FrustumIntersection.OUTSIDE) return;
        boolean cullItem = vis == FrustumIntersection.INTERSECT;

        int count = Math.min(MAX_DEBRIS, fx.countByLevel ? fx.cubes * n / 10 : fx.cubes);
        double dist = g.distance;
        int step = dist < 128.0 ? 1 : dist < 320.0 ? 2 : dist < 640.0 ? 4 : 8;
        boolean drawCubes = dist < 64.0;
        double phase = (beam.pos().getX() * 0.76 + beam.pos().getZ() * 0.38) % TAU;
        boolean idle = ticks >= (fx.capture ? 75.0 : 32.0);
        double invCapture = fx.capture ? (1.0 / 53.0) : (1.0 / 10.0);
        boolean capture = fx.capture;
        boolean tilt = fx.tilt;
        double orbitTime = time * fx.orbitSpeed;
        double tumbleTime = time * 0.77;
        double baseH = 4.7 + n * 0.33;
        double cubeSize = fx.cubeSize;
        double minSparkSize = dist * 0.0011;
        int constRgb = constantColorOrDynamic(fx.debrisColor, beam, fx.debrisRgb);
        int effLimit = beam.optics().effectsLimit();

        double bx = g.bx, by = g.by, bz = g.bz;
        double rx = g.rx, ry = g.ry, rz = g.rz;
        double fxv = g.fx, fyv = g.fy, fzv = g.fz;
        double ux = g.ux, uy = g.uy, uz = g.uz;
        double scale = g.scale;
        BeaconFrustum fr = g.frustum;

        for (int i = 0; i < count; i += step) {
            double t;
            if (idle) {
                t = 1.0;
            } else {
                t = clamp((ticks - 8.0 - 14.0 * DEBRIS_SEED[i]) * invCapture);
                if (t <= 0.0) continue;
            }
            double angle = DEBRIS_ANG0[i] + phase + orbitTime * DEBRIS_SPEED_MUL[i];
            double r = radius * DEBRIS_RAD_MUL[i];
            if (!idle && capture) {
                double om = 1.0 - t;
                r *= 1.0 - om * om * om;
            }
            double h = 1.0 + t * (baseH + BeaconEffectMesh.sin(DEBRIS_WOBBLE0[i] + time) * 0.59);
            if (tilt) h += BeaconEffectMesh.sin(angle + phase) * r * 0.063;
            if (effLimit != 0 && h >= effLimit) continue;

            double lx = r * BeaconEffectMesh.cos(angle);
            double lz = r * BeaconEffectMesh.sin(angle);
            double px = bx + ux * h + rx * lx + fxv * lz;
            double py = by + uy * h + ry * lx + fyv * lz;
            double pz = bz + uz * h + rz * lx + fzv * lz;
            double size = cubeSize * DEBRIS_SIZE_MUL[i];
            if (cullItem && !fr.testSphere(px, py, pz, size * scale * 1.6)) continue;

            int rgb = constRgb >= 0 ? constRgb : color(fx.debrisColor, beam, h, fx.debrisRgb);
            if (drawCubes) {
                g.cube(px, py, pz, size, angle + i + tumbleTime, rgb, alpha * t);
            } else {
                g.spark(px, py, pz, Math.max(size * 0.78, minSparkSize), rgb, alpha * t);
            }
        }
    }

    private static double fract(double v) {
        return v - Math.floor(v);
    }
}
