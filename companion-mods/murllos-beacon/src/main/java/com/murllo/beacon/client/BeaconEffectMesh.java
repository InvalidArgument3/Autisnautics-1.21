package com.murllo.beacon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.FrustumIntersection;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

/**
 * Zero-allocation primitive geometry builder expressed in blocks relative to the beacon,
 * even on tilted Sable grids. Supports camera-relative frustum culling and fast direct
 * vertex emission without intermediate {@link Vec3} or {@code Vector3f} heap objects.
 */
final class BeaconEffectMesh {
    static final double TAU = Math.PI * 2.0;
    private static final int MAX_STRIP_SIDES = 128;
    private static final int MAX_STRIP_PTS = MAX_STRIP_SIDES + 1;

    private final double[] stripPx = new double[MAX_STRIP_PTS];
    private final double[] stripPy = new double[MAX_STRIP_PTS];
    private final double[] stripPz = new double[MAX_STRIP_PTS];
    private final double[] segUx = new double[MAX_STRIP_SIDES];
    private final double[] segUy = new double[MAX_STRIP_SIDES];
    private final double[] segUz = new double[MAX_STRIP_SIDES];
    private final double[] segNx = new double[MAX_STRIP_SIDES];
    private final double[] segNy = new double[MAX_STRIP_SIDES];
    private final double[] segNz = new double[MAX_STRIP_SIDES];
    private final double[] segW = new double[MAX_STRIP_SIDES];
    private final boolean[] segOk = new boolean[MAX_STRIP_SIDES];
    private final double[] vertEx = new double[MAX_STRIP_PTS];
    private final double[] vertEy = new double[MAX_STRIP_PTS];
    private final double[] vertEz = new double[MAX_STRIP_PTS];
    private final float[] vertNx = new float[MAX_STRIP_PTS];
    private final float[] vertNy = new float[MAX_STRIP_PTS];
    private final float[] vertNz = new float[MAX_STRIP_PTS];

    interface Sink {
        void vertex(double x, double y, double z, int argb, float nx, float ny, float nz);
    }

    /**
     * Reusable vertex sink that avoids per-vertex {@code Vector3f} allocations and
     * hits {@code BufferBuilder}'s direct-memory fastFormat path when {@code pose} is identity.
     */
    static final class BufferSink implements Sink {
        private VertexConsumer buffer;
        private boolean transformed;
        private float m00, m01, m02, m10, m11, m12, m20, m21, m22, m30, m31, m32;
        private float n00, n01, n02, n10, n11, n12, n20, n21, n22;

        void bindIdentity(VertexConsumer buffer) {
            this.buffer = buffer;
            this.transformed = false;
        }

        void bind(PoseStack.Pose pose, VertexConsumer buffer) {
            this.buffer = buffer;
            if (pose == null || isIdentity(pose.pose())) {
                this.transformed = false;
                return;
            }
            Matrix4f m = pose.pose();
            this.m00 = m.m00(); this.m01 = m.m01(); this.m02 = m.m02();
            this.m10 = m.m10(); this.m11 = m.m11(); this.m12 = m.m12();
            this.m20 = m.m20(); this.m21 = m.m21(); this.m22 = m.m22();
            this.m30 = m.m30(); this.m31 = m.m31(); this.m32 = m.m32();
            Matrix3f nm = pose.normal();
            this.n00 = nm.m00(); this.n01 = nm.m01(); this.n02 = nm.m02();
            this.n10 = nm.m10(); this.n11 = nm.m11(); this.n12 = nm.m12();
            this.n20 = nm.m20(); this.n21 = nm.m21(); this.n22 = nm.m22();
            this.transformed = true;
        }

        void unbind() {
            this.buffer = null;
        }

        @Override
        public void vertex(double x, double y, double z, int argb, float nx, float ny, float nz) {
            float fx = (float) x;
            float fy = (float) y;
            float fz = (float) z;
            if (!this.transformed) {
                this.buffer.addVertex(fx, fy, fz, argb, 0.5f, 0.5f, OverlayTexture.NO_OVERLAY, 0xF000F0, nx, ny, nz);
                return;
            }
            float tx = this.m00 * fx + this.m10 * fy + this.m20 * fz + this.m30;
            float ty = this.m01 * fx + this.m11 * fy + this.m21 * fz + this.m31;
            float tz = this.m02 * fx + this.m12 * fy + this.m22 * fz + this.m32;
            float tnx = this.n00 * nx + this.n10 * ny + this.n20 * nz;
            float tny = this.n01 * nx + this.n11 * ny + this.n21 * nz;
            float tnz = this.n02 * nx + this.n12 * ny + this.n22 * nz;
            this.buffer.addVertex(tx, ty, tz, argb, 0.5f, 0.5f, OverlayTexture.NO_OVERLAY, 0xF000F0, tnx, tny, tnz);
        }

        private static boolean isIdentity(Matrix4f m) {
            return (m.properties() & Matrix4fc.PROPERTY_IDENTITY) != 0;
        }
    }

    static Sink vertices(PoseStack.Pose pose, VertexConsumer buffer) {
        BufferSink sink = new BufferSink();
        sink.bind(pose, buffer);
        return sink;
    }

    double bx, by, bz;
    double rx, ry, rz;
    double fx, fy, fz;
    double ux, uy, uz;
    double distance;
    double scale;
    private double alpha;
    private Sink sink;
    BeaconFrustum frustum = BeaconFrustum.NONE;

    BeaconEffectMesh() {
    }

    BeaconEffectMesh(Sink sink, Vec3 base, Vec3 up, double scale, double alpha) {
        reset(sink, BeaconFrustum.NONE, base.x, base.y, base.z, up.x, up.y, up.z, scale, alpha);
    }

    void reset(Sink sink, BeaconFrustum frustum, double baseX, double baseY, double baseZ,
               double upX, double upY, double upZ, double scale, double alpha) {
        this.sink = sink;
        this.frustum = frustum != null ? frustum : BeaconFrustum.NONE;
        this.distance = Math.sqrt(baseX * baseX + baseY * baseY + baseZ * baseZ);
        this.scale = scale;
        this.alpha = alpha;
        this.bx = baseX * scale;
        this.by = baseY * scale;
        this.bz = baseZ * scale;
        if (upY > 0.999999 && Math.abs(upX) < 1.0e-6 && Math.abs(upZ) < 1.0e-6) {
            this.rx = scale; this.ry = 0.0; this.rz = 0.0;
            this.fx = 0.0; this.fy = 0.0; this.fz = scale;
            this.ux = 0.0; this.uy = scale; this.uz = 0.0;
            return;
        }
        double ax, ay, az;
        if (Math.abs(upZ) < 0.95) {
            // up x (0, 0, 1) = (upY, -upX, 0)
            ax = upY;
            ay = -upX;
            az = 0.0;
        } else {
            // up x (1, 0, 0) = (0, upZ, -upY)
            ax = 0.0;
            ay = upZ;
            az = -upY;
        }
        double invLen = scale / Math.sqrt(ax * ax + ay * ay + az * az);
        this.rx = ax * invLen;
        this.ry = ay * invLen;
        this.rz = az * invLen;
        // forward = (axis_unit x up) * scale = right x up
        this.fx = this.ry * upZ - this.rz * upY;
        this.fy = this.rz * upX - this.rx * upZ;
        this.fz = this.rx * upY - this.ry * upX;
        this.ux = upX * scale;
        this.uy = upY * scale;
        this.uz = upZ * scale;
    }

    static double clamp(double value) {
        return value <= 0.0 ? 0.0 : (value >= 1.0 ? 1.0 : value);
    }

    /**
     * Precision-safe LUT sine that wraps arbitrary {@code double} radians modulo {@code TAU}
     * before narrowing to {@code float}, preventing {@link Mth#sin(float)} integer-cast
     * saturation on long-running servers (world time &gt; ~205k rad).
     */
    static float sin(double radians) {
        double wrapped = radians % TAU;
        if (wrapped < 0.0) wrapped += TAU;
        return Mth.sin((float) wrapped);
    }

    /** Precision-safe LUT cosine wrapping arbitrary {@code double} radians modulo {@code TAU}. */
    static float cos(double radians) {
        double wrapped = radians % TAU;
        if (wrapped < 0.0) wrapped += TAU;
        return Mth.cos((float) wrapped);
    }

    int tint(int rgb, double opacity) {
        int a = (int) (255.0 * clamp(this.alpha * opacity) + 0.5);
        return (a << 24) | (rgb & 0xffffff);
    }

    boolean cylinderInFrustum(double minH, double maxH, double radiusBlocks) {
        double r = radiusBlocks * this.scale;
        double minX, minY, minZ, maxX, maxY, maxZ;
        if (this.ry == 0.0 && this.rz == 0.0 && this.fx == 0.0 && this.fy == 0.0 && this.ux == 0.0 && this.uz == 0.0) {
            // Exact AABB for vertical beacons (99.9% of cases): avoids huge sphere overshoot on flat disks/rings.
            minX = this.bx - r;
            maxX = this.bx + r;
            minY = this.by + this.uy * minH;
            maxY = this.by + this.uy * maxH;
            minZ = this.bz - r;
            maxZ = this.bz + r;
            return this.frustum.testAab(minX, minY, minZ, maxX, maxY, maxZ);
        }
        double midH = 0.5 * (minH + maxH);
        double halfH = 0.5 * (maxH - minH);
        return sphereInFrustum(midH, Math.hypot(radiusBlocks, halfH));
    }

    boolean sphereInFrustum(double h, double radiusBlocks) {
        return this.frustum.testSphere(
            this.bx + this.ux * h,
            this.by + this.uy * h,
            this.bz + this.uz * h,
            radiusBlocks * this.scale
        );
    }

    int intersectFrustum(double h, double radiusBlocks) {
        return this.frustum.intersectSphere(
            this.bx + this.ux * h,
            this.by + this.uy * h,
            this.bz + this.uz * h,
            radiusBlocks * this.scale
        );
    }

    void loop(double h, double r, int sides, double phase, int rgb, double opacity, double width) {
        arcInternal(h, 0.0, 0.0, r, sides, phase, TAU, true, rgb, opacity, width, true);
    }

    void loopStyled(double h, double r, int sides, double phase, int rgb, double opacity, double width, boolean withGlow) {
        arcInternal(h, 0.0, 0.0, r, sides, phase, TAU, true, rgb, opacity, width, withGlow);
    }

    void arc(double h, double r, int sides, double phase, double sweep, int rgb, double opacity, double width) {
        arcInternal(h, 0.0, 0.0, r, sides, phase, sweep, false, rgb, opacity, width, true);
    }

    void arcStyled(double h, double r, int sides, double phase, double sweep, int rgb, double opacity, double width, boolean withGlow) {
        arcInternal(h, 0.0, 0.0, r, sides, phase, sweep, false, rgb, opacity, width, withGlow);
    }

    void subLoop(double h, double ox, double oz, double r, int sides, double phase, int rgb, double opacity, double width, boolean withGlow) {
        arcInternal(h, ox, oz, r, sides, phase, TAU, true, rgb, opacity, width, withGlow);
    }

    void subArc(double h, double ox, double oz, double r, int sides, double phase, double sweep, int rgb, double opacity, double width, boolean withGlow) {
        arcInternal(h, ox, oz, r, sides, phase, sweep, false, rgb, opacity, width, withGlow);
    }

    /** Draws a single glowing camera-facing segment in the beacon's horizontal plane at height {@code h}. */
    void segment(double h, double x0, double z0, double x1, double z1, int rgb, double opacity, double width, boolean withGlow) {
        if (opacity < 0.005) return;
        int core = tint(rgb, opacity);
        if ((core >>> 24) == 0) return;
        int glow = withGlow ? tint(rgb, 0.18 * opacity) : 0;
        boolean drawGlow = withGlow && this.distance < 384.0 && (glow >>> 24) > 0;
        double minW = this.scale * width;

        double baseX = this.bx + this.ux * h;
        double baseY = this.by + this.uy * h;
        double baseZ = this.bz + this.uz * h;
        double ax = baseX + this.rx * x0 + this.fx * z0;
        double ay = baseY + this.ry * x0 + this.fy * z0;
        double az = baseZ + this.rz * x0 + this.fz * z0;
        double bx2 = baseX + this.rx * x1 + this.fx * z1;
        double by2 = baseY + this.ry * x1 + this.fy * z1;
        double bz2 = baseZ + this.rz * x1 + this.fz * z1;
        emitRibbonSegment(ax, ay, az, bx2, by2, bz2, core, glow, drawGlow, minW);
    }

    private void emitRibbonSegment(double ax, double ay, double az, double bx2, double by2, double bz2,
                                   int core, int glow, boolean drawGlow, double minW) {
        double mx = ax + bx2;
        double my = ay + by2;
        double mz = az + bz2;
        double mLenSq = mx * mx + my * my + mz * mz;
        if (mLenSq <= 1.0e-12) return;
        double mLen = Math.sqrt(mLenSq);
        double invM = -1.0 / mLen;
        double nx = mx * invM;
        double ny = my * invM;
        double nz = mz * invM;
        double dx = bx2 - ax;
        double dy = by2 - ay;
        double dz = bz2 - az;
        double ex = ny * dz - nz * dy;
        double ey = nz * dx - nx * dz;
        double ez = nx * dy - ny * dx;
        double eLenSq = ex * ex + ey * ey + ez * ez;
        if (eLenSq <= 1.0e-12) return;
        double w = Math.max(minW, mLen * 0.00042);
        double invE = w / Math.sqrt(eLenSq);
        ex *= invE;
        ey *= invE;
        ez *= invE;
        float fnx = (float) nx;
        float fny = (float) ny;
        float fnz = (float) nz;
        Sink s = this.sink;
        if (drawGlow) {
            double gx = ex * 3.25;
            double gy = ey * 3.25;
            double gz = ez * 3.25;
            s.vertex(ax - gx, ay - gy, az - gz, glow, fnx, fny, fnz);
            s.vertex(bx2 - gx, by2 - gy, bz2 - gz, glow, fnx, fny, fnz);
            s.vertex(bx2 + gx, by2 + gy, bz2 + gz, glow, fnx, fny, fnz);
            s.vertex(ax + gx, ay + gy, az + gz, glow, fnx, fny, fnz);
        }
        s.vertex(ax - ex, ay - ey, az - ez, core, fnx, fny, fnz);
        s.vertex(bx2 - ex, by2 - ey, bz2 - ez, core, fnx, fny, fnz);
        s.vertex(bx2 + ex, by2 + ey, bz2 + ez, core, fnx, fny, fnz);
        s.vertex(ax + ex, ay + ey, az + ez, core, fnx, fny, fnz);
    }

    /** Draws a miter-joined polyline in the beacon's horizontal plane at height {@code h} with zero gaps at corners. */
    void polyline(double h, double[] lx, double[] lz, int pointCount, boolean closed,
                  int rgb, double opacity, double width, boolean withGlow) {
        if (opacity < 0.005 || pointCount < 2) return;
        int sides = closed ? pointCount : (pointCount - 1);
        if (sides < 1 || sides > MAX_STRIP_SIDES) return;
        int core = tint(rgb, opacity);
        if ((core >>> 24) == 0) return;
        int glow = withGlow ? tint(rgb, 0.18 * opacity) : 0;
        boolean drawGlow = withGlow && this.distance < 384.0 && (glow >>> 24) > 0;
        double minW = this.scale * width;

        double baseX = this.bx + this.ux * h;
        double baseY = this.by + this.uy * h;
        double baseZ = this.bz + this.uz * h;
        for (int i = 0; i < pointCount; i++) {
            double x = lx[i];
            double z = lz[i];
            this.stripPx[i] = baseX + this.rx * x + this.fx * z;
            this.stripPy[i] = baseY + this.ry * x + this.fy * z;
            this.stripPz[i] = baseZ + this.rz * x + this.fz * z;
        }
        if (closed) {
            this.stripPx[sides] = this.stripPx[0];
            this.stripPy[sides] = this.stripPy[0];
            this.stripPz[sides] = this.stripPz[0];
        }
        emitMiteredStrip(sides, closed, core, glow, drawGlow, minW, false, 0.0);
    }

    private void emitMiteredStrip(int sides, boolean closed, int core, int glow, boolean drawGlow,
                                  double minW, boolean cullSegs, double segPad) {
        // 1. Compute per-segment camera-facing normal, perpendicular unit direction, and half-width.
        for (int i = 0; i < sides; i++) {
            double ax = this.stripPx[i], ay = this.stripPy[i], az = this.stripPz[i];
            double bx2 = this.stripPx[i + 1], by2 = this.stripPy[i + 1], bz2 = this.stripPz[i + 1];
            double mx = ax + bx2;
            double my = ay + by2;
            double mz = az + bz2;
            double mLenSq = mx * mx + my * my + mz * mz;
            if (mLenSq <= 1.0e-12) {
                this.segOk[i] = false;
                continue;
            }
            double mLen = Math.sqrt(mLenSq);
            double invM = -1.0 / mLen;
            double nx = mx * invM;
            double ny = my * invM;
            double nz = mz * invM;
            double dx = bx2 - ax;
            double dy = by2 - ay;
            double dz = bz2 - az;
            double ex = ny * dz - nz * dy;
            double ey = nz * dx - nx * dz;
            double ez = nx * dy - ny * dx;
            double eLenSq = ex * ex + ey * ey + ez * ez;
            if (eLenSq <= 1.0e-12) {
                this.segOk[i] = false;
                continue;
            }
            double invE = 1.0 / Math.sqrt(eLenSq);
            this.segUx[i] = ex * invE;
            this.segUy[i] = ey * invE;
            this.segUz[i] = ez * invE;
            this.segNx[i] = nx;
            this.segNy[i] = ny;
            this.segNz[i] = nz;
            this.segW[i] = Math.max(minW, mLen * 0.00042);
            this.segOk[i] = true;
        }

        // 2. Compute continuous mitered offsets at every vertex so adjacent segments join seamlessly with zero gaps.
        for (int v = 0; v <= sides; v++) {
            int prevIdx;
            int nextIdx;
            if (closed) {
                prevIdx = (v == 0 || v == sides) ? (sides - 1) : (v - 1);
                nextIdx = (v == sides) ? 0 : v;
            } else {
                prevIdx = v == 0 ? 0 : (v - 1);
                nextIdx = v == sides ? (sides - 1) : v;
            }
            boolean hasPrev = this.segOk[prevIdx];
            boolean hasNext = this.segOk[nextIdx];
            if (!hasPrev && !hasNext) {
                this.vertEx[v] = 0.0; this.vertEy[v] = 0.0; this.vertEz[v] = 0.0;
                this.vertNx[v] = 0.0f; this.vertNy[v] = 1.0f; this.vertNz[v] = 0.0f;
                continue;
            }
            if (!hasPrev || !hasNext || prevIdx == nextIdx) {
                int idx = hasNext ? nextIdx : prevIdx;
                double w = this.segW[idx];
                this.vertEx[v] = this.segUx[idx] * w;
                this.vertEy[v] = this.segUy[idx] * w;
                this.vertEz[v] = this.segUz[idx] * w;
                this.vertNx[v] = (float) this.segNx[idx];
                this.vertNy[v] = (float) this.segNy[idx];
                this.vertNz[v] = (float) this.segNz[idx];
                continue;
            }
            double bxv = this.segUx[prevIdx] + this.segUx[nextIdx];
            double byv = this.segUy[prevIdx] + this.segUy[nextIdx];
            double bzv = this.segUz[prevIdx] + this.segUz[nextIdx];
            double bLenSq = bxv * bxv + byv * byv + bzv * bzv;
            double halfW = 0.5 * (this.segW[prevIdx] + this.segW[nextIdx]);
            if (bLenSq <= 1.0e-10) {
                this.vertEx[v] = this.segUx[nextIdx] * halfW;
                this.vertEy[v] = this.segUy[nextIdx] * halfW;
                this.vertEz[v] = this.segUz[nextIdx] * halfW;
            } else {
                double invB = 1.0 / Math.sqrt(bLenSq);
                bxv *= invB;
                byv *= invB;
                bzv *= invB;
                double cosHalf = bxv * this.segUx[nextIdx] + byv * this.segUy[nextIdx] + bzv * this.segUz[nextIdx];
                // Clamp miter ratio to <= ~2.22 so sharp polygon vertices stay crisp without spiking.
                double miterW = halfW / Math.max(0.45, Math.abs(cosHalf));
                this.vertEx[v] = bxv * miterW;
                this.vertEy[v] = byv * miterW;
                this.vertEz[v] = bzv * miterW;
            }
            double nx = this.segNx[prevIdx] + this.segNx[nextIdx];
            double ny = this.segNy[prevIdx] + this.segNy[nextIdx];
            double nz = this.segNz[prevIdx] + this.segNz[nextIdx];
            double nLenSq = nx * nx + ny * ny + nz * nz;
            if (nLenSq > 1.0e-12) {
                double invN = 1.0 / Math.sqrt(nLenSq);
                this.vertNx[v] = (float) (nx * invN);
                this.vertNy[v] = (float) (ny * invN);
                this.vertNz[v] = (float) (nz * invN);
            } else {
                this.vertNx[v] = (float) this.segNx[nextIdx];
                this.vertNy[v] = (float) this.segNy[nextIdx];
                this.vertNz[v] = (float) this.segNz[nextIdx];
            }
        }

        // 3. Emit joined quads sharing exact mitered endpoints.
        Sink s = this.sink;
        for (int i = 0; i < sides; i++) {
            if (!this.segOk[i]) continue;
            double ax = this.stripPx[i], ay = this.stripPy[i], az = this.stripPz[i];
            double bx2 = this.stripPx[i + 1], by2 = this.stripPy[i + 1], bz2 = this.stripPz[i + 1];
            if (cullSegs && !this.frustum.testSphere(0.5 * (ax + bx2), 0.5 * (ay + by2), 0.5 * (az + bz2), segPad)) {
                continue;
            }
            double ex0 = this.vertEx[i], ey0 = this.vertEy[i], ez0 = this.vertEz[i];
            double ex1 = this.vertEx[i + 1], ey1 = this.vertEy[i + 1], ez1 = this.vertEz[i + 1];
            float nx0 = this.vertNx[i], ny0 = this.vertNy[i], nz0 = this.vertNz[i];
            float nx1 = this.vertNx[i + 1], ny1 = this.vertNy[i + 1], nz1 = this.vertNz[i + 1];
            if (drawGlow) {
                double gx0 = ex0 * 3.25, gy0 = ey0 * 3.25, gz0 = ez0 * 3.25;
                double gx1 = ex1 * 3.25, gy1 = ey1 * 3.25, gz1 = ez1 * 3.25;
                s.vertex(ax - gx0, ay - gy0, az - gz0, glow, nx0, ny0, nz0);
                s.vertex(bx2 - gx1, by2 - gy1, bz2 - gz1, glow, nx1, ny1, nz1);
                s.vertex(bx2 + gx1, by2 + gy1, bz2 + gz1, glow, nx1, ny1, nz1);
                s.vertex(ax + gx0, ay + gy0, az + gz0, glow, nx0, ny0, nz0);
            }
            s.vertex(ax - ex0, ay - ey0, az - ez0, core, nx0, ny0, nz0);
            s.vertex(bx2 - ex1, by2 - ey1, bz2 - ez1, core, nx1, ny1, nz1);
            s.vertex(bx2 + ex1, by2 + ey1, bz2 + ez1, core, nx1, ny1, nz1);
            s.vertex(ax + ex0, ay + ey0, az + ez0, core, nx0, ny0, nz0);
        }
    }

    private void arcInternal(double h, double ox, double oz, double r, int sides, double phase, double sweep, boolean closed,
                             int rgb, double opacity, double width, boolean withGlow) {
        if (opacity < 0.005 || r < 0.001 || sides < 1) return;
        int clampedSides = Math.min(sides, MAX_STRIP_SIDES);
        int core = tint(rgb, opacity);
        if ((core >>> 24) == 0) return;

        double minW = this.scale * width;
        double cx = this.bx + this.ux * h + this.rx * ox + this.fx * oz;
        double cy = this.by + this.uy * h + this.ry * ox + this.fy * oz;
        double cz = this.bz + this.uz * h + this.rz * ox + this.fz * oz;
        double pad = Math.max(minW * 3.5, 0.5);
        if (ox == 0.0 && oz == 0.0) {
            double padBlocks = pad / Math.max(1.0e-6, this.scale);
            if (!cylinderInFrustum(h - padBlocks, h + padBlocks, r + padBlocks)) {
                return;
            }
        }
        double boundR = r * this.scale + pad;
        int vis = this.frustum.intersectSphere(cx, cy, cz, boundR);
        if (vis == FrustumIntersection.OUTSIDE) return;

        int glow = withGlow ? tint(rgb, 0.18 * opacity) : 0;
        boolean drawGlow = withGlow && this.distance < 384.0 && (glow >>> 24) > 0;
        boolean cullSegs = vis == FrustumIntersection.INTERSECT && clampedSides >= 16;

        double rRx = this.rx * r, rRy = this.ry * r, rRz = this.rz * r;
        double rFx = this.fx * r, rFy = this.fy * r, rFz = this.fz * r;

        double step = sweep / clampedSides;
        double stepCos = Math.cos(step);
        double stepSin = Math.sin(step);
        double cos0 = Math.cos(phase);
        double sin0 = Math.sin(phase);
        double cos = cos0;
        double sin = sin0;

        this.stripPx[0] = cx + rRx * cos0 + rFx * sin0;
        this.stripPy[0] = cy + rRy * cos0 + rFy * sin0;
        this.stripPz[0] = cz + rRz * cos0 + rFz * sin0;
        for (int i = 1; i <= clampedSides; i++) {
            double nextCos, nextSin;
            if (closed && i == clampedSides) {
                nextCos = cos0;
                nextSin = sin0;
            } else {
                nextCos = cos * stepCos - sin * stepSin;
                nextSin = sin * stepCos + cos * stepSin;
            }
            this.stripPx[i] = cx + rRx * nextCos + rFx * nextSin;
            this.stripPy[i] = cy + rRy * nextCos + rFy * nextSin;
            this.stripPz[i] = cz + rRz * nextCos + rFz * nextSin;
            cos = nextCos;
            sin = nextSin;
        }
        double approxDist = Math.sqrt(cx * cx + cy * cy + cz * cz) + r * this.scale;
        double segPad = cullSegs ? (r * this.scale * Math.abs(step) * 0.65 + Math.max(minW, approxDist * 0.00084) * 3.5) : 0.0;
        emitMiteredStrip(clampedSides, closed, core, glow, drawGlow, minW, cullSegs, segPad);
    }

    void sparkAt(double h, double r, double cosA, double sinA, double size, int rgb, double opacity, boolean cullPoint) {
        if (opacity < 0.01) return;
        double lx = r * cosA;
        double lz = r * sinA;
        double px = this.bx + this.ux * h + this.rx * lx + this.fx * lz;
        double py = this.by + this.uy * h + this.ry * lx + this.fy * lz;
        double pz = this.bz + this.uz * h + this.rz * lx + this.fz * lz;
        if (cullPoint && !this.frustum.testSphere(px, py, pz, size * this.scale * 1.6)) return;
        spark(px, py, pz, size, rgb, opacity);
    }

    void sparkOffset(double h, double ox, double oz, double size, int rgb, double opacity, boolean cullPoint) {
        if (opacity < 0.01) return;
        double px = this.bx + this.ux * h + this.rx * ox + this.fx * oz;
        double py = this.by + this.uy * h + this.ry * ox + this.fy * oz;
        double pz = this.bz + this.uz * h + this.rz * ox + this.fz * oz;
        if (cullPoint && !this.frustum.testSphere(px, py, pz, size * this.scale * 1.6)) return;
        spark(px, py, pz, size, rgb, opacity);
    }

    void spark(double px, double py, double pz, double size, int rgb, double opacity) {
        if (opacity < 0.01) return;
        int color = tint(rgb, opacity);
        if ((color >>> 24) == 0) return;

        double sz = size * this.scale;
        Sink s = this.sink;
        BeaconFrustum fr = this.frustum;
        if (fr.hasCameraBasis) {
            double xx = fr.camRightX * sz;
            double xy = fr.camRightY * sz;
            double xz = fr.camRightZ * sz;
            double yx = fr.camUpX * sz;
            double yy = fr.camUpY * sz;
            double yz = fr.camUpZ * sz;
            float nx = fr.camBackX;
            float ny = fr.camBackY;
            float nz = fr.camBackZ;
            s.vertex(px + xx, py + xy, pz + xz, color, nx, ny, nz);
            s.vertex(px + yx, py + yy, pz + yz, color, nx, ny, nz);
            s.vertex(px - xx, py - xy, pz - xz, color, nx, ny, nz);
            s.vertex(px - yx, py - yy, pz - yz, color, nx, ny, nz);
            return;
        }

        double lenSq = px * px + py * py + pz * pz;
        if (lenSq < 1.0e-12) return;
        double inv = -1.0 / Math.sqrt(lenSq);
        double nx = px * inv;
        double ny = py * inv;
        double nz = pz * inv;
        double xx, xy, xz;
        if (Math.abs(nz) < 0.95) {
            double invX = sz / Math.sqrt(nx * nx + ny * ny);
            xx = ny * invX;
            xy = -nx * invX;
            xz = 0.0;
        } else {
            double invX = sz / Math.sqrt(nz * nz + ny * ny);
            xx = 0.0;
            xy = nz * invX;
            xz = -ny * invX;
        }
        double yx = ny * xz - nz * xy;
        double yy = nz * xx - nx * xz;
        double yz = nx * xy - ny * xx;
        float fnx = (float) nx;
        float fny = (float) ny;
        float fnz = (float) nz;
        s.vertex(px + xx, py + xy, pz + xz, color, fnx, fny, fnz);
        s.vertex(px + yx, py + yy, pz + yz, color, fnx, fny, fnz);
        s.vertex(px - xx, py - xy, pz - xz, color, fnx, fny, fnz);
        s.vertex(px - yx, py - yy, pz - yz, color, fnx, fny, fnz);
    }

    /** Emit just the three camera-facing faces of a tumbling cube with zero allocations and zero sqrts. */
    void cube(double px, double py, double pz, double size, double angle, int rgb, double opacity) {
        if (opacity < 0.005 || size <= 0.0) return;
        int c0 = tint(rgb, opacity);
        if ((c0 >>> 24) == 0) return;

        double half = size * 0.5;
        double c = cos(angle);
        double s = sin(angle);
        double hc = half * c;
        double hs = half * s;

        double xx = this.rx * hc + this.fx * hs;
        double xy = this.ry * hc + this.fy * hs;
        double xz = this.rz * hc + this.fz * hs;

        double zx = this.fx * hc - this.rx * hs;
        double zy = this.fy * hc - this.ry * hs;
        double zz = this.fz * hc - this.rz * hs;

        double yx = this.ux * half;
        double yy = this.uy * half;
        double yz = this.uz * half;

        double tyx = yx * c + zx * s;
        double tyy = yy * c + zy * s;
        double tyz = yz * c + zz * s;

        double tzx = zx * c - yx * s;
        double tzy = zy * c - yy * s;
        double tzz = zz * c - yz * s;

        // All three orthogonal half-axes share exact length half * scale.
        double invLen = 1.0 / (half * this.scale);
        cubeFace(px, py, pz, xx, xy, xz, tyx, tyy, tyz, tzx, tzy, tzz, invLen, c0);
        cubeFace(px, py, pz, tyx, tyy, tyz, tzx, tzy, tzz, xx, xy, xz, invLen, tint(rgb, opacity * 0.88));
        cubeFace(px, py, pz, tzx, tzy, tzz, xx, xy, xz, tyx, tyy, tyz, invLen, tint(rgb, opacity * 0.72));
    }

    private void cubeFace(double px, double py, double pz,
                          double xx, double xy, double xz,
                          double yx, double yy, double yz,
                          double zx, double zy, double zz,
                          double invLen, int color) {
        if (zx * px + zy * py + zz * pz > 0.0) {
            xx = -xx; xy = -xy; xz = -xz;
            zx = -zx; zy = -zy; zz = -zz;
        }
        double cx = px + zx;
        double cy = py + zy;
        double cz = pz + zz;
        float nx = (float) (zx * invLen);
        float ny = (float) (zy * invLen);
        float nz = (float) (zz * invLen);
        Sink s = this.sink;
        s.vertex(cx - xx - yx, cy - xy - yy, cz - xz - yz, color, nx, ny, nz);
        s.vertex(cx + xx - yx, cy + xy - yy, cz + xz - yz, color, nx, ny, nz);
        s.vertex(cx + xx + yx, cy + xy + yy, cz + xz + yz, color, nx, ny, nz);
        s.vertex(cx - xx + yx, cy - xy + yy, cz - xz + yz, color, nx, ny, nz);
    }

    void curtainQuad(double ax, double ay, double az, double bx, double by, double bz,
                     double cx, double cy, double cz, double dx, double dy, double dz,
                     int ca, int cb, int cc, int cd, float nx, float ny, float nz) {
        Sink s = this.sink;
        if (nx * ax + ny * ay + nz * az > 0.0) {
            float fnx = -nx, fny = -ny, fnz = -nz;
            s.vertex(bx, by, bz, cb, fnx, fny, fnz);
            s.vertex(ax, ay, az, ca, fnx, fny, fnz);
            s.vertex(dx, dy, dz, cd, fnx, fny, fnz);
            s.vertex(cx, cy, cz, cc, fnx, fny, fnz);
        } else {
            s.vertex(ax, ay, az, ca, nx, ny, nz);
            s.vertex(bx, by, bz, cb, nx, ny, nz);
            s.vertex(cx, cy, cz, cc, nx, ny, nz);
            s.vertex(dx, dy, dz, cd, nx, ny, nz);
        }
    }
}
