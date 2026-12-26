package com.murllo.beacon.client;

import com.murllo.beacon.network.SyncBeaconBeamsPayload.BeamEntry;
import net.minecraft.util.Mth;
import org.joml.FrustumIntersection;

import static com.murllo.beacon.client.BeaconEffectMesh.TAU;
import static com.murllo.beacon.client.BeaconEffectMesh.clamp;

/**
 * Sky effects centered on each beam, independent of the bridge graph.
 * Uses hierarchical frustum culling, zero-allocation primitive column buffers,
 * and deterministic back-to-front aurora emission so {@code sortOnUpload} is unnecessary.
 */
final class BeaconSkyEffects {
    static final double BRIDGE_HEIGHT = 104.0;
    private static final double AURORA_HEIGHT = 184.0;
    private static final double HALO_HEIGHT = 325.0;
    private static final int ROWS = 6;
    private static final int MAX_AURORA_SEGS = 64;
    private static final int[] BANDS = {0x55ffcf, 0x42ecbf, 0x39caff, 0x7962f5, 0xd55aef, 0x7577f8};
    private static final double[] OPACITY = {0.0, 0.56, 0.87, 0.63, 0.42, 0.0};

    private static final BeaconEffectMesh SKY_MESH = new BeaconEffectMesh();
    private static final int[] BAND_RGB = new int[ROWS];
    private static final double[] COS_TABLE = new double[MAX_AURORA_SEGS];
    private static final double[] SIN_TABLE = new double[MAX_AURORA_SEGS];
    private static int cachedTableSegments = -1;
    private static final double[] COL_X = new double[2 * MAX_AURORA_SEGS * ROWS];
    private static final double[] COL_Y = new double[2 * MAX_AURORA_SEGS * ROWS];
    private static final double[] COL_Z = new double[2 * MAX_AURORA_SEGS * ROWS];
    private static final int[] COL_TINT = new int[2 * MAX_AURORA_SEGS * ROWS];
    private static final boolean[] COL_VIS = new boolean[2 * MAX_AURORA_SEGS];

    private BeaconSkyEffects() {}

    static double night(long dayTime) {
        long t = Math.floorMod(dayTime, 24000);
        return clamp((t - 12000) / 1600.0) * clamp((24000 - t) / 1500.0);
    }

    static void draw(BeaconEffectMesh.Sink sink, BeaconFrustum frustum,
                     double baseX, double baseY, double baseZ, double upX, double upY, double upZ,
                     double shellStart, double shellMax, float effectiveFar, BeamEntry beam, BeaconEffects fx,
                     double age, double time, double night, double alpha) {
        double distSq = baseX * baseX + baseY * baseY + baseZ * baseZ;
        if (distSq >= 4096.0 * 4096.0) return;
        double distance = Math.sqrt(distSq);
        double fade = clamp((4096.0 - distance) / 1024.0);
        if (fade * alpha < 0.005) return;

        boolean drawWave = fx.skyWave && age > 20.0 && age < 112.0 && beam.optics().visibleAt(96.0);
        boolean drawHalo = fx.halo && age > 65.0 && beam.optics().visibleAt(HALO_HEIGHT);
        double auroraOpacity = (1.0 - fx.transparency) * (fx.nightOnly ? night : 1.0) * clamp((age - 52.0) / 56.0);
        boolean drawAurora = fx.aurora && auroraOpacity >= 0.005 && beam.optics().visibleAt(AURORA_HEIGHT);
        if (!drawWave && !drawHalo && !drawAurora) return;

        int level = Math.clamp(beam.pyramidLevels(), 1, 10);
        // Project the sky volume with the shared monotonic shell curve so closer Voxy mountains
        // properly occlude distant auroras/halos while keeping curtains safely inside effectiveFar.
        double shellScale = BeaconDepthProjection.shellScale(distance, shellStart, shellMax);
        double safeFarScale = Math.max(64.0, (double) effectiveFar * 0.90) / (distance + 390.0);
        double scale = Math.min(1.0, Math.min(shellScale, safeFarScale));
        BeaconEffectMesh sky = SKY_MESH;
        sky.reset(sink, frustum, baseX, baseY, baseZ, upX, upY, upZ, scale, alpha * fade);

        if (drawWave) {
            double t = (age - 20.0) / 92.0;
            double r = 1.0 + (265.0 + level * 10.0) * t * t;
            int sides = fx.ignitionShape.sides == 0 ? BeaconPowerRenderer.circleSides(r, Math.max(distance, 96.0)) : fx.ignitionShape.sides;
            int color = BeaconPowerRenderer.color(fx.ignitionColor, beam, 96.0, fx.ignitionRgb);
            sky.loop(96.0, r, sides, Math.PI / sides, color, clamp(t * 15.0) * clamp((1.0 - t) * 3.5), 0.15);
        }

        if (drawHalo) {
            double progress = clamp((age - 65.0) / 52.0);
            double radius = (30.0 + 7.0 * level) * progress;
            if (sky.cylinderInFrustum(HALO_HEIGHT - 2.0, HALO_HEIGHT + 2.0, radius * 1.28 + 2.0)) {
                int rgb = fx.auroraColor == BeaconEffects.AuroraColor.CUSTOM
                    ? fx.auroraRgb
                    : (fx.funnelColor == BeaconEffects.Tint.CUSTOM ? fx.funnelRgb : beam.colorAtHeight(HALO_HEIGHT));
                int segments = distance < 256.0 ? 56 : distance < 640.0 ? 40 : distance < 1400.0 ? 28 : 20;
                int outerSegs = Math.max(4, segments / 6);
                int innerSegs = Math.max(3, segments / 9);
                sky.loop(HALO_HEIGHT, radius, segments, 0.0, rgb, progress * 0.7, 0.35);
                for (int i = 0; i < 4; i++) {
                    double angle = i * (TAU * 0.25) + time * 0.135;
                    sky.arc(HALO_HEIGHT, radius * 1.22, outerSegs, angle, 0.94, rgb, progress * 0.83, 0.58);
                    sky.arc(HALO_HEIGHT, radius * 0.87, innerSegs, -angle, 0.43, rgb, progress, 0.47);
                }
            }
        }

        if (!drawAurora) return;
        drawAurora(sky, beam, fx, level, distance, time, auroraOpacity);
    }

    private static void drawAurora(BeaconEffectMesh sky, BeamEntry beam, BeaconEffects fx,
                                   int level, double distance, double time, double opacity) {
        double size = fx.scaleByLevel ? level / 10.0 : 1.0;
        double minAuroraH = AURORA_HEIGHT - 18.0 * size;
        double maxAuroraH = AURORA_HEIGHT + 86.0 * size;
        double maxAuroraR = 192.0 * size;
        if (!sky.cylinderInFrustum(minAuroraH, maxAuroraH, maxAuroraR)) return;
        double boundCenterH = 0.5 * (minAuroraH + maxAuroraH);
        double boundRadius = Math.hypot(maxAuroraR, 0.5 * (maxAuroraH - minAuroraH));
        int auroraVis = sky.intersectFrustum(boundCenterH, boundRadius);
        if (auroraVis == FrustumIntersection.OUTSIDE) return;
        boolean cullSegs = auroraVis == FrustumIntersection.INTERSECT;

        for (int row = 0; row < ROWS; row++) {
            BAND_RGB[row] = bandColor(fx, beam, row);
        }

        // Always a multiple of 4 (<= MAX_AURORA_SEGS) for symmetric far-to-near painter's traversal.
        int segments = distance < 256.0 ? 64 : distance < 640.0 ? 44 : distance < 1400.0 ? 28 : 20;
        double step = TAU / segments;
        if (cachedTableSegments != segments) {
            double stepCos = Math.cos(step);
            double stepSin = Math.sin(step);
            double c = 1.0, s = 0.0;
            for (int i = 0; i < segments; i++) {
                COS_TABLE[i] = c;
                SIN_TABLE[i] = s;
                double nc = c * stepCos - s * stepSin;
                double ns = s * stepCos + c * stepSin;
                c = nc;
                s = ns;
            }
            cachedTableSegments = segments;
        }

        double seed = (beam.pos().getX() * 0.47 + beam.pos().getZ() * 0.87) % TAU;
        double bx = sky.bx, by = sky.by, bz = sky.bz;
        double rx = sky.rx, ry = sky.ry, rz = sky.rz;
        double fxv = sky.fx, fyv = sky.fy, fzv = sky.fz;
        double ux = sky.ux, uy = sky.uy, uz = sky.uz;
        double scale = sky.scale;
        BeaconFrustum frustum = sky.frustum;
        int visibleCols = 0;

        for (int layer = 0; layer < 2; layer++) {
            double phase = seed + layer * 2.9 + time * (layer == 0 ? 0.072 : -0.055);
            double radius = (160.0 - 42.0 * layer) * size;
            double approxMidH = AURORA_HEIGHT + size * (25.5 + 12.0 * layer);
            double approxPad = (radius * step * 1.6 + 52.0 * size + radius * 0.18) * scale;
            int layerColOffset = layer * MAX_AURORA_SEGS;

            for (int i = 0; i < segments; i++) {
                double ca = COS_TABLE[i];
                double sa = SIN_TABLE[i];
                double radX = rx * ca + fxv * sa;
                double radY = ry * ca + fyv * sa;
                double radZ = rz * ca + fzv * sa;
                int cIdx = layerColOffset + i;

                if (cullSegs) {
                    double approxX = bx + ux * approxMidH + radX * radius;
                    double approxY = by + uy * approxMidH + radY * radius;
                    double approxZ = bz + uz * approxMidH + radZ * radius;
                    if (!frustum.testSphere(approxX, approxY, approxZ, approxPad)) {
                        COL_VIS[cIdx] = false;
                        continue;
                    }
                }
                COL_VIS[cIdx] = true;
                visibleCols++;

                double a = step * i;
                double fold = BeaconEffectMesh.sin(3.0 * a + phase) + 0.52 * BeaconEffectMesh.sin(7.0 * a - 1.7 * phase);
                double r = radius * (1.0 + 0.115 * fold);
                double h = AURORA_HEIGHT + size * (11.0 * BeaconEffectMesh.cos(2.0 * a - phase) + 4.0 * fold + 12.0 * layer);
                double depth = size * (51.0 + 8.0 * BeaconEffectMesh.sin(4.0 * a + 2.0 * phase));
                double strength = opacity * (0.72 + 0.18 * BeaconEffectMesh.sin(5.0 * a - phase) + 0.10 * BeaconEffectMesh.sin(13.0 * a + phase));

                double rowStepH = depth * (1.0 / (ROWS - 1));
                double tiltStepR = (7.0 * fold * size) * (1.0 / (ROWS - 1));
                double curR = r - 3.5 * fold * size;
                double curX = bx + ux * h + radX * curR;
                double curY = by + uy * h + radY * curR;
                double curZ = bz + uz * h + radZ * curR;
                double stepX = ux * rowStepH + radX * tiltStepR;
                double stepY = uy * rowStepH + radY * tiltStepR;
                double stepZ = uz * rowStepH + radZ * tiltStepR;

                int baseSlot = cIdx * ROWS;
                for (int row = 0; row < ROWS; row++) {
                    int slot = baseSlot + row;
                    COL_X[slot] = curX;
                    COL_Y[slot] = curY;
                    COL_Z[slot] = curZ;
                    COL_TINT[slot] = sky.tint(BAND_RGB[row], strength * OPACITY[row]);
                    curX += stepX;
                    curY += stepY;
                    curZ += stepZ;
                }
            }
        }
        if (visibleCols < 2) return;

        // Compute camera azimuth in beacon-local (right, forward) space for exact back-to-front ordering.
        double invScaleSq = 1.0 / Math.max(1.0e-12, scale * scale);
        double camLocalR = -(bx * rx + by * ry + bz * rz) * invScaleSq;
        double camLocalF = -(bx * fxv + by * fyv + bz * fzv) * invScaleSq;
        double camAngle = Math.atan2(camLocalF, camLocalR);
        int farIdx = Math.floorMod((int) Math.round(((camAngle + Math.PI) / TAU) * segments), segments);
        double innerR = 118.0 * size;
        boolean insideInner = (camLocalR * camLocalR + camLocalF * camLocalF) < innerR * innerR;

        if (insideInner) {
            emitLayerBack(sky, 0, segments, farIdx);
            emitLayerFront(sky, 0, segments, farIdx);
            emitLayerBack(sky, 1, segments, farIdx);
            emitLayerFront(sky, 1, segments, farIdx);
        } else {
            emitLayerBack(sky, 0, segments, farIdx);
            emitLayerBack(sky, 1, segments, farIdx);
            emitLayerFront(sky, 1, segments, farIdx);
            emitLayerFront(sky, 0, segments, farIdx);
        }
    }

    private static void emitLayerBack(BeaconEffectMesh sky, int layer, int segments, int farIdx) {
        int quarter = segments >> 2;
        emitSegment(sky, layer, farIdx, segments);
        for (int k = 1; k <= quarter; k++) {
            int p = farIdx + k;
            if (p >= segments) p -= segments;
            int m = farIdx - k;
            if (m < 0) m += segments;
            emitSegment(sky, layer, p, segments);
            emitSegment(sky, layer, m, segments);
        }
    }

    private static void emitLayerFront(BeaconEffectMesh sky, int layer, int segments, int farIdx) {
        int quarter = segments >> 2;
        int half = segments >> 1;
        for (int k = quarter + 1; k < half; k++) {
            int p = farIdx + k;
            if (p >= segments) p -= segments;
            int m = farIdx - k;
            if (m < 0) m += segments;
            emitSegment(sky, layer, p, segments);
            emitSegment(sky, layer, m, segments);
        }
        int nearIdx = farIdx + half;
        if (nearIdx >= segments) nearIdx -= segments;
        emitSegment(sky, layer, nearIdx, segments);
    }

    private static void emitSegment(BeaconEffectMesh sky, int layer, int seg, int segments) {
        int layerOff = layer * MAX_AURORA_SEGS;
        int c0 = layerOff + seg;
        int c1 = layerOff + (seg + 1 == segments ? 0 : seg + 1);
        if (!COL_VIS[c0] || !COL_VIS[c1]) return;

        int b0 = c0 * ROWS;
        int b1 = c1 * ROWS;
        // One unit normal shared across all 5 vertical quads in this segment column.
        double dx = COL_X[b1] - COL_X[b0];
        double dy = COL_Y[b1] - COL_Y[b0];
        double dz = COL_Z[b1] - COL_Z[b0];
        double vx = COL_X[b0 + ROWS - 1] - COL_X[b0];
        double vy = COL_Y[b0 + ROWS - 1] - COL_Y[b0];
        double vz = COL_Z[b0 + ROWS - 1] - COL_Z[b0];
        double nx = dy * vz - dz * vy;
        double ny = dz * vx - dx * vz;
        double nz = dx * vy - dy * vx;
        double nLenSq = nx * nx + ny * ny + nz * nz;
        if (nLenSq < 1.0e-12) return;
        double invN = 1.0 / Math.sqrt(nLenSq);
        float fnx = (float) (nx * invN);
        float fny = (float) (ny * invN);
        float fnz = (float) (nz * invN);

        for (int row = 1; row < ROWS; row++) {
            int aIdx = b0 + row - 1;
            int bbIdx = b1 + row - 1;
            int cIdx = b1 + row;
            int dIdx = b0 + row;
            sky.curtainQuad(
                COL_X[aIdx], COL_Y[aIdx], COL_Z[aIdx],
                COL_X[bbIdx], COL_Y[bbIdx], COL_Z[bbIdx],
                COL_X[cIdx], COL_Y[cIdx], COL_Z[cIdx],
                COL_X[dIdx], COL_Y[dIdx], COL_Z[dIdx],
                COL_TINT[aIdx], COL_TINT[bbIdx], COL_TINT[cIdx], COL_TINT[dIdx],
                fnx, fny, fnz
            );
        }
    }

    private static int bandColor(BeaconEffects fx, BeamEntry beam, int row) {
        return switch (fx.auroraColor) {
            case DEFAULT -> BANDS[row];
            case WHITE -> 0xffffff;
            case BEAM -> beam.colorAtHeight(AURORA_HEIGHT + row * 10);
            case CUSTOM -> customAuroraBand(fx.auroraRgb, row);
        };
    }

    static int previewAuroraBand(BeaconEffects fx, int row) {
        return switch (fx.auroraColor) {
            case DEFAULT -> BANDS[Math.clamp(row, 0, ROWS - 1)];
            case WHITE -> 0xffffff;
            case BEAM -> 0x9de6ff;
            case CUSTOM -> customAuroraBand(fx.auroraRgb, Math.clamp(row, 0, ROWS - 1));
        };
    }

    static int customAuroraBand(int baseRgb, int row) {
        float r = ((baseRgb >> 16) & 0xff) / 255.0f;
        float g = ((baseRgb >> 8) & 0xff) / 255.0f;
        float b = (baseRgb & 0xff) / 255.0f;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float delta = max - min;
        if (delta < 0.04f) {
            return baseRgb & 0xffffff;
        }
        float hue;
        if (max == r) {
            hue = ((g - b) / delta) / 6.0f;
        } else if (max == g) {
            hue = ((b - r) / delta + 2.0f) / 6.0f;
        } else {
            hue = ((r - g) / delta + 4.0f) / 6.0f;
        }
        hue -= (float) Math.floor(hue);
        float sat = max > 0.0f ? delta / max : 0.0f;
        float[] shifts = {-0.06f, -0.025f, 0.0f, 0.035f, 0.075f, 0.04f};
        float[] valBoost = {0.92f, 1.0f, 1.0f, 0.96f, 0.90f, 0.85f};
        float shiftedHue = hue + shifts[row];
        shiftedHue -= (float) Math.floor(shiftedHue);
        float s = Math.clamp(sat * (row == 2 ? 0.92f : 1.04f), 0.0f, 1.0f);
        float v = Math.clamp(max * valBoost[row] + (row == 2 ? 0.08f : 0.0f), 0.0f, 1.0f);
        return Mth.hsvToRgb(shiftedHue, s, v) & 0xffffff;
    }
}
