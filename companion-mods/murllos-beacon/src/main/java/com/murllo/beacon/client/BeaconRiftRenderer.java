package com.murllo.beacon.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.murllo.beacon.BeaconBeamKinematics;
import com.murllo.beacon.network.SyncBeaconBeamsPayload.BeamEntry;
import net.minecraft.util.Mth;

/**
 * Renders the End-Portal-like Dimensional Rift at the ceiling block (64+ blocks headroom)
 * or at {@code buildLimit + 100} in open sky whenever a beacon has unlocked its Dimensional Rift.
 *
 * <p>Uses two batched passes with zero steady-state heap allocations:
 * <ol>
 *   <li>{@link #renderEndPortals}: emits the swirling organic 16-gon aperture into vanilla's
 *       {@code RenderType.endPortal()} (1 batch/frame, full parallax starfield & Iris/Complementary support).</li>
 *   <li>{@link #renderRiftGlows}: emits the glowing Ender-violet/cyan rift rim, space-time cracks,
 *       orbiting containment arcs, and beam-receding absorption funnel into Pass 2's
 *       {@link BeaconRenderTypes#TRANSLUCENT} buffer (0 extra draw calls).</li>
 * </ol>
 */
public final class BeaconRiftRenderer {
    private static final int RIM_SIDES = 16;
    private static final int MAX_PREPARED = 64;
    private static final double SHELL_K = 2400.0;
    private static final int RIFT_VIOLET = 0x9B4DFF;
    private static final int RIFT_BRIGHT = 0xE2C4FF;
    private static final int RIFT_CYAN = 0x4CE8FF;

    private static final PreparedRift[] POOL = new PreparedRift[MAX_PREPARED];
    private static int preparedCount = 0;

    private static final BeaconEffectMesh.BufferSink GLOW_SINK = new BeaconEffectMesh.BufferSink();
    private static final PosSink PORTAL_ADAPTER = new PosSink();

    // Scratch arrays for headless testing & per-rift rendering.
    private static final float[] RIM_X = new float[RIM_SIDES + 1];
    private static final float[] RIM_Y = new float[RIM_SIDES + 1];
    private static final float[] RIM_Z = new float[RIM_SIDES + 1];

    private BeaconRiftRenderer() {
    }

    /** Minimal position-only vertex sink matching {@code RenderType.endPortal()}'s POSITION format. */
    interface PortalSink {
        void pos(float x, float y, float z);
    }

    private static final class PosSink implements PortalSink {
        private VertexConsumer buf;

        void bind(VertexConsumer buf) { this.buf = buf; }
        void unbind() { this.buf = null; }

        @Override
        public void pos(float x, float y, float z) {
            this.buf.addVertex(x, y, z);
        }
    }

    /**
     * Collects, projects, and frustum-culls all visible Dimensional Rifts for the current frame.
     * Returns the number of rifts ready to emit in Pass 1.5 (End Portal) and Pass 2 (Translucent).
     */
    public static int prepareRifts(
        BeaconFrustum frustum,
        BeamEntry[] entries,
        int activeCount,
        double[] relBaseX,
        double[] relBaseY,
        double[] relBaseZ,
        double[] upX,
        double[] upY,
        double[] upZ,
        double[] elapsedTicks,
        float[] visAlpha,
        float effectiveFar,
        double worldTimeSec
    ) {
        double dProj = BeaconDepthProjection.shellStart(effectiveFar, 0);
        double dMax = BeaconDepthProjection.shellMax(effectiveFar, dProj);
        return prepareRifts(
            frustum, entries, activeCount, relBaseX, relBaseY, relBaseZ,
            upX, upY, upZ, elapsedTicks, visAlpha, dProj, dMax, worldTimeSec
        );
    }

    public static int prepareRifts(
        BeaconFrustum frustum,
        BeamEntry[] entries,
        int activeCount,
        double[] relBaseX,
        double[] relBaseY,
        double[] relBaseZ,
        double[] upX,
        double[] upY,
        double[] upZ,
        double[] elapsedTicks,
        float[] visAlpha,
        double dProj,
        double dMax,
        double worldTimeSec
    ) {
        preparedCount = 0;
        if (activeCount <= 0) return 0;

        for (int i = 0; i < activeCount; i++) {
            BeamEntry beam = entries[i];
            if (beam == null || beam.paused() || !beam.optics().riftReachable()) continue;
            float alpha = visAlpha[i];
            if (alpha <= 0.01f) continue;

            int riftHeight = beam.optics().riftHeight();
            double beamTop = Double.isInfinite(elapsedTicks[i])
                ? (double) riftHeight
                : BeaconBeamKinematics.heightAtTicks(elapsedTicks[i]);
            if (beamTop < riftHeight - 6.0) continue;

            double openT = clamp01((beamTop - (riftHeight - 6.0)) / 14.0);
            if (openT <= 0.01) continue;

            double ux = upX[i], uy = upY[i], uz = upZ[i];
            double anchorH = riftHeight - 0.04;
            double ax = relBaseX[i] + ux * anchorH;
            double ay = relBaseY[i] + uy * anchorH;
            double az = relBaseZ[i] + uz * anchorH;

            double dist = Math.sqrt(ax * ax + ay * ay + az * az);
            double sc = shellScale(dist, dProj, dMax);
            double cx = ax * sc, cy = ay * sc, cz = az * sc;

            int tiers = Math.clamp(beam.pyramidLevels(), 1, 10);
            double heightFactor = clamp01((riftHeight - 64.0) / 260.0);
            double baseRadius = (4.6 + 0.45 * tiers) + heightFactor * (6.2 + 0.55 * tiers);
            double ease = 1.0 - (1.0 - openT) * (1.0 - openT) * (1.0 - openT);
            double radius = baseRadius * ease;
            double projRadius = radius * sc;

            if (!frustum.testSphere(cx, cy, cz, projRadius * 1.9 + 16.0 * sc)) {
                continue;
            }

            if (preparedCount >= MAX_PREPARED) break;
            PreparedRift rift = POOL[preparedCount];
            if (rift == null) {
                rift = new PreparedRift();
                POOL[preparedCount] = rift;
            }
            preparedCount++;

            // Orthonormal basis (right, ortho) in the portal plane such that right x ortho = -up (downward face).
            double rx, ry, rz;
            if (Math.abs(uz) < 0.95) {
                double inv = 1.0 / Math.sqrt(ux * ux + uy * uy);
                rx = uy * inv; ry = -ux * inv; rz = 0.0;
            } else {
                double inv = 1.0 / Math.sqrt(uy * uy + uz * uz);
                rx = 0.0; ry = uz * inv; rz = -uy * inv;
            }
            // ortho = right x up -> right x ortho = right x (right x up) = -up!
            double ox = ry * uz - rz * uy;
            double oy = rz * ux - rx * uz;
            double oz = rx * uy - ry * ux;

            rift.cx = (float) cx; rift.cy = (float) cy; rift.cz = (float) cz;
            rift.ux = (float) ux; rift.uy = (float) uy; rift.uz = (float) uz;
            rift.rx = (float) rx; rift.ry = (float) ry; rift.rz = (float) rz;
            rift.ox = (float) ox; rift.oy = (float) oy; rift.oz = (float) oz;
            rift.projRadius = (float) projRadius;
            rift.shellScale = (float) sc;
            rift.distScale = (float) (Math.max(1.0, dist / 140.0) * sc);
            rift.collarLenProj = (float) (Math.min(18.0, riftHeight * 0.22) * sc);
            rift.alpha = (float) (alpha * openT);
            rift.beamColor = beam.colorAtHeight(Math.max(1, riftHeight - 1)) & 0xFFFFFF;
            rift.seed = beam.pos().getX() * 31 + beam.pos().getZ() * 97 + beam.pos().getY();
            rift.worldTimeSec = worldTimeSec;

            // Precompute the 16-gon organic portal tear rim shared by both End Portal & Glow passes.
            computeRimPoints(rift);
        }
        return preparedCount;
    }

    /** Pass 1.5: Emits the genuine End-Portal parallax cosmic void discs (both underside and topside). */
    public static void renderEndPortals(VertexConsumer endPortalBuf) {
        if (preparedCount <= 0) return;
        PORTAL_ADAPTER.bind(endPortalBuf);
        try {
            for (int i = 0; i < preparedCount; i++) {
                emitPortalDisc(PORTAL_ADAPTER, POOL[i]);
            }
        } finally {
            PORTAL_ADAPTER.unbind();
        }
    }

    /** Pass 2: Emits glowing Ender-violet/cyan rift rims, cracks, orbiting rings, and beam-receding funnel. */
    public static void renderRiftGlows(VertexConsumer translucentBuf) {
        if (preparedCount <= 0) return;
        GLOW_SINK.bindIdentity(translucentBuf);
        try {
            for (int i = 0; i < preparedCount; i++) {
                emitRiftGlow(GLOW_SINK, POOL[i]);
            }
        } finally {
            GLOW_SINK.unbind();
        }
    }

    /** Headless-testable entry point emitting both End-Portal quads and translucent rift glow quads. */
    static void emitRiftGeometry(
        PortalSink portalSink,
        BeaconEffectMesh.Sink glowSink,
        BeaconFrustum frustum,
        double baseX, double baseY, double baseZ,
        double upX, double upY, double upZ,
        int riftHeight, int pyramidLevels, int beamColor,
        float effectiveFar, double worldTimeSec, int seed
    ) {
        if (riftHeight <= 0) return;
        double dProj = Math.max(48.0, (double) effectiveFar * 0.64);
        double dMax = Math.max(dProj + 16.0, (double) effectiveFar * 0.84);
        double upLen = Math.sqrt(upX * upX + upY * upY + upZ * upZ);
        double ux = upLen > 1.0e-6 ? upX / upLen : 0.0;
        double uy = upLen > 1.0e-6 ? upY / upLen : 1.0;
        double uz = upLen > 1.0e-6 ? upZ / upLen : 0.0;

        double anchorH = riftHeight - 0.04;
        double ax = baseX + ux * anchorH;
        double ay = baseY + uy * anchorH;
        double az = baseZ + uz * anchorH;
        double dist = Math.sqrt(ax * ax + ay * ay + az * az);
        double sc = shellScale(dist, dProj, dMax);
        double cx = ax * sc, cy = ay * sc, cz = az * sc;

        int tiers = Math.clamp(pyramidLevels, 1, 10);
        double heightFactor = clamp01((riftHeight - 64.0) / 260.0);
        double radius = (4.6 + 0.45 * tiers) + heightFactor * (6.2 + 0.55 * tiers);
        double projRadius = radius * sc;
        if (!frustum.testSphere(cx, cy, cz, projRadius * 1.9 + 16.0 * sc)) return;

        double rx, ry, rz;
        if (Math.abs(uz) < 0.95) {
            double inv = 1.0 / Math.sqrt(ux * ux + uy * uy);
            rx = uy * inv; ry = -ux * inv; rz = 0.0;
        } else {
            double inv = 1.0 / Math.sqrt(uy * uy + uz * uz);
            rx = 0.0; ry = uz * inv; rz = -uy * inv;
        }
        double ox = ry * uz - rz * uy;
        double oy = rz * ux - rx * uz;
        double oz = rx * uy - ry * ux;

        PreparedRift r = POOL[0];
        if (r == null) {
            r = new PreparedRift();
            POOL[0] = r;
        }
        r.cx = (float) cx; r.cy = (float) cy; r.cz = (float) cz;
        r.ux = (float) ux; r.uy = (float) uy; r.uz = (float) uz;
        r.rx = (float) rx; r.ry = (float) ry; r.rz = (float) rz;
        r.ox = (float) ox; r.oy = (float) oy; r.oz = (float) oz;
        r.projRadius = (float) projRadius;
        r.shellScale = (float) sc;
        r.distScale = (float) (Math.max(1.0, dist / 140.0) * sc);
        r.collarLenProj = (float) (Math.min(18.0, riftHeight * 0.22) * sc);
        r.alpha = 1.0f;
        r.beamColor = beamColor & 0xFFFFFF;
        r.seed = seed;
        r.worldTimeSec = worldTimeSec;

        computeRimPoints(r);
        emitPortalDisc(portalSink, r);
        emitRiftGlow(glowSink, r);
    }

    private static void computeRimPoints(PreparedRift r) {
        double time = r.worldTimeSec;
        double phase = (r.seed & 0xFF) * 0.02454369;
        float cx = r.cx, cy = r.cy, cz = r.cz;
        float rx = r.rx, ry = r.ry, rz = r.rz;
        float ox = r.ox, oy = r.oy, oz = r.oz;
        float baseR = r.projRadius;

        for (int i = 0; i <= RIM_SIDES; i++) {
            int idx = i == RIM_SIDES ? 0 : i;
            double ang = (Math.PI * 2.0 * idx) / RIM_SIDES + time * 0.14 + phase;
            double wave = 1.0
                + 0.14 * Math.sin(3.0 * ang - time * 0.95)
                + 0.085 * Math.cos(5.0 * ang + time * 1.45)
                + 0.045 * Math.sin(7.0 * ang - time * 2.05);
            float rad = (float) (baseR * wave);
            float ca = (float) Math.cos(ang) * rad;
            float sa = (float) Math.sin(ang) * rad;
            r.rimX[i] = cx + rx * ca + ox * sa;
            r.rimY[i] = cy + ry * ca + oy * sa;
            r.rimZ[i] = cz + rz * ca + oz * sa;
        }
    }

    private static void emitPortalDisc(PortalSink sink, PreparedRift r) {
        // Emit 8 wedge quads facing DOWN (-up, viewed from ground/cavern) and 8 facing UP (+up, viewed from above).
        float eps = 0.02f * r.shellScale;
        float offX = r.ux * eps, offY = r.uy * eps, offZ = r.uz * eps;
        float dcx = r.cx - offX, dcy = r.cy - offY, dcz = r.cz - offZ;
        float ucx = r.cx + offX, ucy = r.cy + offY, ucz = r.cz + offZ;

        for (int k = 0; k < RIM_SIDES; k += 2) {
            int i0 = k;
            int i1 = k + 1;
            int i2 = k + 2;

            // Downward-facing CCW quad (right x ortho = -up -> normal points toward viewer below).
            sink.pos(dcx, dcy, dcz);
            sink.pos(r.rimX[i0] - offX, r.rimY[i0] - offY, r.rimZ[i0] - offZ);
            sink.pos(r.rimX[i1] - offX, r.rimY[i1] - offY, r.rimZ[i1] - offZ);
            sink.pos(r.rimX[i2] - offX, r.rimY[i2] - offY, r.rimZ[i2] - offZ);

            // Upward-facing CCW quad (reversed winding -> normal points +up toward viewer above).
            sink.pos(ucx, ucy, ucz);
            sink.pos(r.rimX[i2] + offX, r.rimY[i2] + offY, r.rimZ[i2] + offZ);
            sink.pos(r.rimX[i1] + offX, r.rimY[i1] + offY, r.rimZ[i1] + offZ);
            sink.pos(r.rimX[i0] + offX, r.rimY[i0] + offY, r.rimZ[i0] + offZ);
        }
    }

    private static void emitRiftGlow(BeaconEffectMesh.Sink sink, PreparedRift r) {
        double time = r.worldTimeSec;
        float alpha = r.alpha;
        float ds = r.distScale;
        float sc = r.shellScale;
        float pulse = 0.82f + 0.18f * BeaconEffectMesh.sin(time * 3.1);

        int outerRimColor = (Math.clamp(Math.round(165.0f * alpha * pulse), 12, 235) << 24) | RIFT_VIOLET;
        int innerRimColor = (Math.clamp(Math.round(235.0f * alpha), 18, 255) << 24) | RIFT_BRIGHT;
        int cyanRimColor = (Math.clamp(Math.round(190.0f * alpha), 14, 245) << 24) | RIFT_CYAN;

        // 1) Glowing Ender-violet + bright lavender portal rim tracing the organic tear aperture.
        float outerW = Math.max(0.28f * ds, r.projRadius * 0.095f);
        float innerW = Math.max(0.11f * ds, r.projRadius * 0.036f);
        for (int i = 0; i < RIM_SIDES; i++) {
            emitCameraRibbon(sink,
                r.rimX[i], r.rimY[i], r.rimZ[i],
                r.rimX[i + 1], r.rimY[i + 1], r.rimZ[i + 1],
                outerW, outerRimColor);
            emitCameraRibbon(sink,
                r.rimX[i], r.rimY[i], r.rimZ[i],
                r.rimX[i + 1], r.rimY[i + 1], r.rimZ[i + 1],
                innerW, (i & 1) == 0 ? innerRimColor : cyanRimColor);
        }

        // 2) Jagged space-time fracture cracks radiating outward from the rim.
        int crackStep = (int) Math.floor(time * 8.0);
        for (int c = 0; c < 6; c++) {
            int idx = (c * 3 + (r.seed & 3)) % RIM_SIDES;
            float px = r.rimX[idx], py = r.rimY[idx], pz = r.rimZ[idx];
            float dirX = px - r.cx, dirY = py - r.cy, dirZ = pz - r.cz;
            float dLen = (float) Math.sqrt(dirX * dirX + dirY * dirY + dirZ * dirZ);
            if (dLen < 1.0e-5f) continue;
            dirX /= dLen; dirY /= dLen; dirZ /= dLen;

            float crackLen = r.projRadius * (0.28f + 0.24f * hash01(r.seed + c * 37 + crackStep * 13));
            float flicker = 0.55f + 0.45f * hash01(r.seed + c * 71 + crackStep * 29);
            int cGlow = (Math.clamp(Math.round(135.0f * alpha * flicker), 10, 215) << 24) | RIFT_VIOLET;
            int cCore = (Math.clamp(Math.round(230.0f * alpha * flicker), 16, 255) << 24) | RIFT_BRIGHT;

            for (int seg = 1; seg <= 3; seg++) {
                float j1 = (hash01(r.seed + c * 101 + seg * 19 + crackStep * 7) * 2.0f - 1.0f) * crackLen * 0.22f;
                float j2 = (hash01(r.seed + c * 149 + seg * 31 + crackStep * 11) * 2.0f - 1.0f) * crackLen * 0.14f;
                float step = crackLen * 0.36f;
                float nx = px + dirX * step + (r.ox * j1 - r.ux * Math.abs(j2));
                float ny = py + dirY * step + (r.oy * j1 - r.uy * Math.abs(j2));
                float nz = pz + dirZ * step + (r.oz * j1 - r.uz * Math.abs(j2));
                float taper = 1.0f - (seg - 1) * 0.28f;
                emitCameraRibbon(sink, px, py, pz, nx, ny, nz, 0.18f * ds * taper, cGlow);
                emitCameraRibbon(sink, px, py, pz, nx, ny, nz, 0.065f * ds * taper, cCore);
                px = nx; py = ny; pz = nz;
            }
        }

        // 3) Beam-receding absorption funnel: converging vortex rings + spiraling intake tendrils pulling beam into the rift!
        float collarLen = r.collarLenProj;
        if (collarLen > 0.25f) {
            int ringCount = 4;
            for (int k = 0; k < ringCount; k++) {
                double u = fract(time * 0.62 + (double) k / ringCount); // 0 = bottom of collar, 1 = inside portal
                double uCurve = u * u;
                float distBelow = (float) (collarLen * (1.0 - u));
                float ringR = (float) ((0.42f * sc) + (r.projRadius * 0.78f - 0.42f * sc) * uCurve);
                float ringA = alpha * Mth.sin((float) (Math.PI * u)) * 0.82f;
                if (ringA <= 0.02f) continue;

                float rcx = r.cx - r.ux * distBelow;
                float rcy = r.cy - r.uy * distBelow;
                float rcz = r.cz - r.uz * distBelow;
                int ringRgb = lerpRgb(r.beamColor, k % 2 == 0 ? RIFT_VIOLET : RIFT_CYAN, (float) u);
                int ringArgb = (Math.clamp(Math.round(185.0f * ringA), 10, 230) << 24) | ringRgb;
                float ringW = Math.max(0.08f * ds, r.projRadius * 0.024f);

                int segs = 16;
                float prevX = 0, prevY = 0, prevZ = 0;
                for (int s = 0; s <= segs; s++) {
                    double a = (Math.PI * 2.0 * s) / segs + time * (k % 2 == 0 ? 0.55 : -0.45);
                    float ca = (float) Math.cos(a) * ringR;
                    float sa = (float) Math.sin(a) * ringR;
                    float vx = rcx + r.rx * ca + r.ox * sa;
                    float vy = rcy + r.ry * ca + r.oy * sa;
                    float vz = rcz + r.rz * ca + r.oz * sa;
                    if (s > 0) {
                        emitCameraRibbon(sink, prevX, prevY, prevZ, vx, vy, vz, ringW, ringArgb);
                    }
                    prevX = vx; prevY = vy; prevZ = vz;
                }
            }

            // 6 spiraling intake tendrils wrapping around the top of the beam and flaring into the End-Portal void.
            int tendrilSegs = 8;
            for (int t = 0; t < 6; t++) {
                double baseAng = (Math.PI * 2.0 * t) / 6.0 + time * 0.9;
                int rgb = (t & 1) == 0 ? RIFT_CYAN : RIFT_VIOLET;
                float prevX = 0, prevY = 0, prevZ = 0;
                for (int s = 0; s <= tendrilSegs; s++) {
                    double u = (double) s / tendrilSegs;
                    double ang = baseAng + u * 2.4;
                    float distBelow = (float) (collarLen * (1.0 - u));
                    float rad = (float) ((0.35f * sc) + (r.projRadius * 0.82f - 0.35f * sc) * (u * u * u));
                    float ca = (float) Math.cos(ang) * rad;
                    float sa = (float) Math.sin(ang) * rad;
                    float vx = r.cx - r.ux * distBelow + r.rx * ca + r.ox * sa;
                    float vy = r.cy - r.uy * distBelow + r.ry * ca + r.oy * sa;
                    float vz = r.cz - r.uz * distBelow + r.rz * ca + r.oz * sa;
                    if (s > 0) {
                        float segA = alpha * Mth.sin((float) (Math.PI * Math.min(0.95, u))) * 0.78f;
                        int segRgb = lerpRgb(r.beamColor, rgb, (float) u);
                        int argb = (Math.clamp(Math.round(195.0f * segA), 8, 235) << 24) | segRgb;
                        emitCameraRibbon(sink, prevX, prevY, prevZ, vx, vy, vz, Math.max(0.08f * ds, r.projRadius * 0.022f), argb);
                    }
                    prevX = vx; prevY = vy; prevZ = vz;
                }
            }
        }

        // 4) Counter-rotating segmented containment arcs orbiting just outside the rift perimeter.
        float haloR = r.projRadius * 1.18f;
        float haloDrop = 0.55f * sc;
        float hcx = r.cx - r.ux * haloDrop;
        float hcy = r.cy - r.uy * haloDrop;
        float hcz = r.cz - r.uz * haloDrop;
        int arcArgb = (Math.clamp(Math.round(175.0f * alpha), 10, 225) << 24) | RIFT_CYAN;
        float arcW = Math.max(0.11f * ds, r.projRadius * 0.028f);
        for (int arc = 0; arc < 4; arc++) {
            double startA = arc * (Math.PI * 0.5) - time * 0.32;
            double spanA = 0.72;
            int sub = 5;
            float prevX = 0, prevY = 0, prevZ = 0;
            for (int s = 0; s <= sub; s++) {
                double a = startA + (spanA * s) / sub;
                float ca = (float) Math.cos(a) * haloR;
                float sa = (float) Math.sin(a) * haloR;
                float vx = hcx + r.rx * ca + r.ox * sa;
                float vy = hcy + r.ry * ca + r.oy * sa;
                float vz = hcz + r.rz * ca + r.oz * sa;
                if (s > 0) {
                    emitCameraRibbon(sink, prevX, prevY, prevZ, vx, vy, vz, arcW, arcArgb);
                }
                prevX = vx; prevY = vy; prevZ = vz;
            }
        }
    }

    private static void emitCameraRibbon(
        BeaconEffectMesh.Sink sink,
        float ax, float ay, float az,
        float bx, float by, float bz,
        float halfWidth, int argb
    ) {
        float dx = bx - ax, dy = by - ay, dz = bz - az;
        float lenSq = dx * dx + dy * dy + dz * dz;
        if (lenSq < 1.0e-10f) return;

        float toCamX = -(ax + bx) * 0.5f;
        float toCamY = -(ay + by) * 0.5f;
        float toCamZ = -(az + bz) * 0.5f;

        float sx = dy * toCamZ - dz * toCamY;
        float sy = dz * toCamX - dx * toCamZ;
        float sz = dx * toCamY - dy * toCamX;
        float sLenSq = sx * sx + sy * sy + sz * sz;
        if (sLenSq < 1.0e-10f) {
            if (Math.abs(dy) < 0.9f * Math.sqrt(lenSq)) {
                sx = -dz; sy = 0.0f; sz = dx;
            } else {
                sx = 0.0f; sy = dz; sz = -dy;
            }
            sLenSq = sx * sx + sy * sy + sz * sz;
            if (sLenSq < 1.0e-10f) return;
        }
        float invS = halfWidth / (float) Math.sqrt(sLenSq);
        sx *= invS; sy *= invS; sz *= invS;

        float camLen = (float) Math.sqrt(toCamX * toCamX + toCamY * toCamY + toCamZ * toCamZ);
        float nx = camLen > 1.0e-5f ? toCamX / camLen : 0.0f;
        float ny = camLen > 1.0e-5f ? toCamY / camLen : 1.0f;
        float nz = camLen > 1.0e-5f ? toCamZ / camLen : 0.0f;

        sink.vertex(ax - sx, ay - sy, az - sz, argb, nx, ny, nz);
        sink.vertex(ax + sx, ay + sy, az + sz, argb, nx, ny, nz);
        sink.vertex(bx + sx, by + sy, bz + sz, argb, nx, ny, nz);
        sink.vertex(bx - sx, by - sy, bz - sz, argb, nx, ny, nz);
    }

    private static double shellScale(double dist, double dProj, double dMax) {
        return BeaconDepthProjection.shellScale(dist, dProj, dMax);
    }

    private static int lerpRgb(int rgbA, int rgbB, float t) {
        int rA = (rgbA >> 16) & 0xFF, gA = (rgbA >> 8) & 0xFF, bA = rgbA & 0xFF;
        int rB = (rgbB >> 16) & 0xFF, gB = (rgbB >> 8) & 0xFF, bB = rgbB & 0xFF;
        int r = Math.clamp(Math.round(rA + (rB - rA) * t), 0, 255);
        int g = Math.clamp(Math.round(gA + (gB - gA) * t), 0, 255);
        int b = Math.clamp(Math.round(bA + (bB - bA) * t), 0, 255);
        return (r << 16) | (g << 8) | b;
    }

    private static float hash01(int x) {
        int h = x * 0x27d4eb2d;
        h ^= h >>> 15;
        h *= 0x85ebca6b;
        h ^= h >>> 13;
        return (h & 0x00FFFFFF) / (float) 0x01000000;
    }

    private static double fract(double v) {
        return v - Math.floor(v);
    }

    private static double clamp01(double v) {
        return v <= 0.0 ? 0.0 : (v >= 1.0 ? 1.0 : v);
    }

    private static final class PreparedRift {
        float cx, cy, cz;
        float ux, uy, uz;
        float rx, ry, rz;
        float ox, oy, oz;
        float projRadius;
        float shellScale;
        float distScale;
        float collarLenProj;
        float alpha;
        int beamColor;
        int seed;
        double worldTimeSec;
        final float[] rimX = new float[RIM_SIDES + 1];
        final float[] rimY = new float[RIM_SIDES + 1];
        final float[] rimZ = new float[RIM_SIDES + 1];
    }
}
