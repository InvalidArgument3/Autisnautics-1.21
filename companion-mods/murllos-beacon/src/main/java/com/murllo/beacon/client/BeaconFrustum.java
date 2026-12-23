package com.murllo.beacon.client;

import org.joml.FrustumIntersection;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

/**
 * Reusable camera-relative frustum and orthonormal screen-aligned billboard basis
 * extracted once per frame from the active view/projection matrices.
 */
public final class BeaconFrustum {
    public static final BeaconFrustum NONE = new BeaconFrustum();

    private final Matrix4f mvp = new Matrix4f();
    private final FrustumIntersection intersection = new FrustumIntersection();

    private boolean hasFrustum;
    boolean hasCameraBasis;
    float camRightX, camRightY, camRightZ;
    float camUpX, camUpY, camUpZ;
    float camBackX, camBackY, camBackZ;

    public BeaconFrustum() {
    }

    public void update(Matrix4fc frustumMatrix, Matrix4fc projectionMatrix) {
        projectionMatrix.mul(frustumMatrix, this.mvp);
        this.intersection.set(this.mvp);
        this.hasFrustum = true;

        // Extract view-space +X (right), +Y (up), +Z (towards camera) from the upper-left 3x3 rows.
        float rx = frustumMatrix.m00();
        float ry = frustumMatrix.m10();
        float rz = frustumMatrix.m20();
        float rLenSq = rx * rx + ry * ry + rz * rz;

        float ux = frustumMatrix.m01();
        float uy = frustumMatrix.m11();
        float uz = frustumMatrix.m21();
        float uLenSq = ux * ux + uy * uy + uz * uz;

        if (rLenSq > 1.0e-8f && uLenSq > 1.0e-8f) {
            float invR = (float) (1.0 / Math.sqrt(rLenSq));
            rx *= invR;
            ry *= invR;
            rz *= invR;

            float invU = (float) (1.0 / Math.sqrt(uLenSq));
            ux *= invU;
            uy *= invU;
            uz *= invU;

            float bx = ry * uz - rz * uy;
            float by = rz * ux - rx * uz;
            float bz = rx * uy - ry * ux;
            // Ensure camBack matches view-space +Z even under mirrored portal transforms.
            float dot = bx * frustumMatrix.m02() + by * frustumMatrix.m12() + bz * frustumMatrix.m22();
            if (dot < 0.0f) {
                rx = -rx;
                ry = -ry;
                rz = -rz;
                bx = -bx;
                by = -by;
                bz = -bz;
            }
            float bLenSq = bx * bx + by * by + bz * bz;
            if (bLenSq > 1.0e-8f) {
                float invB = (float) (1.0 / Math.sqrt(bLenSq));
                this.camRightX = rx;
                this.camRightY = ry;
                this.camRightZ = rz;
                this.camUpX = ux;
                this.camUpY = uy;
                this.camUpZ = uz;
                this.camBackX = bx * invB;
                this.camBackY = by * invB;
                this.camBackZ = bz * invB;
                this.hasCameraBasis = true;
                return;
            }
        }
        this.hasCameraBasis = false;
    }

    public int intersectSphere(double cx, double cy, double cz, double radius) {
        if (!this.hasFrustum) {
            return FrustumIntersection.INSIDE;
        }
        return this.intersection.intersectSphere((float) cx, (float) cy, (float) cz, (float) radius);
    }

    public boolean testSphere(double cx, double cy, double cz, double radius) {
        if (!this.hasFrustum) {
            return true;
        }
        return this.intersection.testSphere((float) cx, (float) cy, (float) cz, (float) radius);
    }

    public boolean testAab(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        if (!this.hasFrustum) {
            return true;
        }
        return this.intersection.testAab(
            (float) minX, (float) minY, (float) minZ,
            (float) maxX, (float) maxY, (float) maxZ
        );
    }

    public boolean testSegment(double x0, double y0, double z0, double x1, double y1, double z1, double pad) {
        if (!this.hasFrustum) {
            return true;
        }
        double minX = Math.min(x0, x1) - pad;
        double minY = Math.min(y0, y1) - pad;
        double minZ = Math.min(z0, z1) - pad;
        double maxX = Math.max(x0, x1) + pad;
        double maxY = Math.max(y0, y1) + pad;
        double maxZ = Math.max(z0, z1) + pad;
        return this.intersection.testAab(
            (float) minX, (float) minY, (float) minZ,
            (float) maxX, (float) maxY, (float) maxZ
        );
    }
}
