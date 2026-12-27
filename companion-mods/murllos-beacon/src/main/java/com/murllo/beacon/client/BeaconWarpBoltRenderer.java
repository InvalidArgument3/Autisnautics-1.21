package com.murllo.beacon.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.murllo.beacon.BeaconBridgeRules;
import com.murllo.beacon.api.BeaconHooks;
import com.murllo.beacon.network.BeaconWarpSurgePayload;
import com.murllo.beacon.network.SyncBeaconBeamsPayload;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Renders the crackling electric / lightning surge that rockets up the origin beacon shaft,
 * races across the cubic Bezier sky bridge with forked plasma arcs, and slams down the
 * destination shaft with a ground shockwave whenever a player warps between beacons.
 *
 * <p>Emits directly into {@link BeaconRenderTypes#TRANSLUCENT} during {@code LevelRendererMixin}'s
 * batched Pass 2 (0 extra draw calls, 0 steady-state heap allocations, full Iris/Complementary bloom
 * and moving Sable grid support).
 */
public final class BeaconWarpBoltRenderer {
    public static final double DURATION_SEC = 2.25;
    private static final int MAX_ACTIVE_SURGES = 16;
    private static final int MAX_BRIDGE_SEGS = 48;
    private static final int SHAFT_SEGS = 18;
    private static final double SHELL_K = 2400.0;

    private static final List<ActiveSurge> ACTIVE = new ArrayList<>();
    private static final BeaconEffectMesh.BufferSink BUFFER_SINK = new BeaconEffectMesh.BufferSink();

    // Reusable per-frame geometry scratch buffers (zero heap churn during rendering).
    private static final float[] SPINE_X = new float[MAX_BRIDGE_SEGS + 1];
    private static final float[] SPINE_Y = new float[MAX_BRIDGE_SEGS + 1];
    private static final float[] SPINE_Z = new float[MAX_BRIDGE_SEGS + 1];
    private static final float[] RIGHT_X = new float[MAX_BRIDGE_SEGS + 1];
    private static final float[] RIGHT_Y = new float[MAX_BRIDGE_SEGS + 1];
    private static final float[] RIGHT_Z = new float[MAX_BRIDGE_SEGS + 1];
    private static final float[] ORTHO_X = new float[MAX_BRIDGE_SEGS + 1];
    private static final float[] ORTHO_Y = new float[MAX_BRIDGE_SEGS + 1];
    private static final float[] ORTHO_Z = new float[MAX_BRIDGE_SEGS + 1];
    private static final float[] DIST_SCALE = new float[MAX_BRIDGE_SEGS + 1];

    private static final float[] BOLT_X = new float[MAX_BRIDGE_SEGS + 1];
    private static final float[] BOLT_Y = new float[MAX_BRIDGE_SEGS + 1];
    private static final float[] BOLT_Z = new float[MAX_BRIDGE_SEGS + 1];

    private static int nextSeed = 1;

    private BeaconWarpBoltRenderer() {
    }

    public static void spawn(BeaconWarpSurgePayload payload) {
        if (payload == null) return;
        if (ACTIVE.size() >= MAX_ACTIVE_SURGES) {
            ACTIVE.remove(0);
        }
        ACTIVE.add(new ActiveSurge(payload, nextSeed++));
    }

    public static void clear() {
        ACTIVE.clear();
    }

    public static boolean hasActiveFor(ClientLevel level) {
        if (ACTIVE.isEmpty() || level == null) return false;
        String dim = level.dimension().location().toString();
        for (int i = 0; i < ACTIVE.size(); i++) {
            if (dim.equals(ACTIVE.get(i).payload.dimensionId())) {
                return true;
            }
        }
        return false;
    }

    public static void renderBatched(
        VertexConsumer translucentBuf,
        BeaconFrustum frustum,
        ClientLevel level,
        double camX, double camY, double camZ,
        float effectiveFar,
        float partialTicks,
        double worldTimeSec
    ) {
        double dProj = BeaconDepthProjection.shellStart(effectiveFar, 0);
        double dMax = BeaconDepthProjection.shellMax(effectiveFar, dProj);
        renderBatched(translucentBuf, frustum, level, camX, camY, camZ, dProj, dMax, partialTicks, worldTimeSec);
    }

    public static void renderBatched(
        VertexConsumer translucentBuf,
        BeaconFrustum frustum,
        ClientLevel level,
        double camX, double camY, double camZ,
        double dProj, double dMax,
        float partialTicks,
        double worldTimeSec
    ) {
        if (ACTIVE.isEmpty() || level == null) return;
        String dim = level.dimension().location().toString();
        BUFFER_SINK.bindIdentity(translucentBuf);
        try {
            Iterator<ActiveSurge> it = ACTIVE.iterator();
            while (it.hasNext()) {
                ActiveSurge surge = it.next();
                if (!dim.equals(surge.payload.dimensionId())) continue;
                if (Double.isNaN(surge.startWorldTimeSec)) {
                    surge.startWorldTimeSec = worldTimeSec;
                }
                double elapsed = worldTimeSec - surge.startWorldTimeSec;
                if (elapsed < -0.5 || elapsed >= DURATION_SEC) {
                    it.remove();
                    continue;
                }
                if (elapsed < 0.0) elapsed = 0.0;

                BeaconWarpSurgePayload p = surge.payload;
                // Resolve live world transforms when tracked so bolts stay locked to moving Sable grids.
                Vec3 fromBase = new Vec3(p.fromX(), p.fromY(), p.fromZ());
                Vec3 fromUp = new Vec3(p.fromUpX(), p.fromUpY(), p.fromUpZ());
                SyncBeaconBeamsPayload.BeamEntry fromEntry = ClientBeaconBeams.getEntry(level, p.fromPos());
                if (fromEntry != null) {
                    BeaconHooks.ClientBeaconTransform tx = ClientBeaconBeams.resolveTransform(level, p.fromPos(), fromEntry, partialTicks);
                    fromBase = tx.worldBase();
                    fromUp = tx.upVector();
                }

                Vec3 toBase = new Vec3(p.toX(), p.toY(), p.toZ());
                Vec3 toUp = new Vec3(p.toUpX(), p.toUpY(), p.toUpZ());
                SyncBeaconBeamsPayload.BeamEntry toEntry = ClientBeaconBeams.getEntry(level, p.toPos());
                if (toEntry != null) {
                    BeaconHooks.ClientBeaconTransform tx = ClientBeaconBeams.resolveTransform(level, p.toPos(), toEntry, partialTicks);
                    toBase = tx.worldBase();
                    toUp = tx.upVector();
                }

                emitSurgeGeometry(
                    BUFFER_SINK, frustum, p.mode(),
                    fromBase.x - camX, fromBase.y - camY, fromBase.z - camZ,
                    fromUp.x, fromUp.y, fromUp.z, p.fromRiftHeight(),
                    toBase.x - camX, toBase.y - camY, toBase.z - camZ,
                    toUp.x, toUp.y, toUp.z, p.toRiftHeight(),
                    p.colorRgb(), dProj, dMax, elapsed, surge.seed
                );
            }
        } finally {
            BUFFER_SINK.unbind();
        }
    }

    /**
     * Pure camera-relative geometry generator for a sky-bridge warp lightning surge.
     * Package-private so unit tests can validate finite quads across all animation phases headlessly.
     */
    static void emitSurgeGeometry(
        BeaconEffectMesh.Sink sink,
        BeaconFrustum frustum,
        double fromX, double fromY, double fromZ,
        double rawFromUpX, double rawFromUpY, double rawFromUpZ,
        double toX, double toY, double toZ,
        double rawToUpX, double rawToUpY, double rawToUpZ,
        int baseRgb,
        float effectiveFar,
        double elapsedSec,
        int seed
    ) {
        emitSurgeGeometry(
            sink, frustum, BeaconWarpSurgePayload.MODE_BRIDGE,
            fromX, fromY, fromZ, rawFromUpX, rawFromUpY, rawFromUpZ, BeaconBridgeRules.ANCHOR_UP_OFFSET,
            toX, toY, toZ, rawToUpX, rawToUpY, rawToUpZ, BeaconBridgeRules.ANCHOR_UP_OFFSET,
            baseRgb, effectiveFar, elapsedSec, seed
        );
    }

    static void emitSurgeGeometry(
        BeaconEffectMesh.Sink sink,
        BeaconFrustum frustum,
        int mode,
        double fromX, double fromY, double fromZ,
        double rawFromUpX, double rawFromUpY, double rawFromUpZ,
        double fromRiftHeight,
        double toX, double toY, double toZ,
        double rawToUpX, double rawToUpY, double rawToUpZ,
        double toRiftHeight,
        int baseRgb,
        float effectiveFar,
        double elapsedSec,
        int seed
    ) {
        double dProj = BeaconDepthProjection.shellStart(effectiveFar, 0);
        double dMax = BeaconDepthProjection.shellMax(effectiveFar, dProj);
        emitSurgeGeometry(
            sink, frustum, mode,
            fromX, fromY, fromZ, rawFromUpX, rawFromUpY, rawFromUpZ, fromRiftHeight,
            toX, toY, toZ, rawToUpX, rawToUpY, rawToUpZ, toRiftHeight,
            baseRgb, dProj, dMax, elapsedSec, seed
        );
    }

    static void emitSurgeGeometry(
        BeaconEffectMesh.Sink sink,
        BeaconFrustum frustum,
        int mode,
        double fromX, double fromY, double fromZ,
        double rawFromUpX, double rawFromUpY, double rawFromUpZ,
        double fromRiftHeight,
        double toX, double toY, double toZ,
        double rawToUpX, double rawToUpY, double rawToUpZ,
        double toRiftHeight,
        int baseRgb,
        double dProj,
        double dMax,
        double elapsedSec,
        int seed
    ) {
        if (elapsedSec < 0.0 || elapsedSec >= DURATION_SEC) return;

        // Normalize up vectors safely.
        double fUpLen = Math.sqrt(rawFromUpX * rawFromUpX + rawFromUpY * rawFromUpY + rawFromUpZ * rawFromUpZ);
        double fUx = fUpLen > 1.0e-6 ? rawFromUpX / fUpLen : 0.0;
        double fUy = fUpLen > 1.0e-6 ? rawFromUpY / fUpLen : 1.0;
        double fUz = fUpLen > 1.0e-6 ? rawFromUpZ / fUpLen : 0.0;

        double tUpLen = Math.sqrt(rawToUpX * rawToUpX + rawToUpY * rawToUpY + rawToUpZ * rawToUpZ);
        double tUx = tUpLen > 1.0e-6 ? rawToUpX / tUpLen : 0.0;
        double tUy = tUpLen > 1.0e-6 ? rawToUpY / tUpLen : 1.0;
        double tUz = tUpLen > 1.0e-6 ? rawToUpZ / tUpLen : 0.0;

        // Crisp electric palette: white-hot core + tinted electric-cyan/violet plasma aura.
        int electricRgb = blendElectricTint(baseRgb);
        int coreRgb = mixTowardWhite(electricRgb, 0.78f);
        int frameStep = (int) Math.floor(elapsedSec * 20.0); // 20 Hz crisp lightning re-jaggedness

        if (mode != BeaconWarpSurgePayload.MODE_BRIDGE) {
            emitDimensionalRiftSurge(
                sink, frustum, mode,
                fromX, fromY, fromZ, fUx, fUy, fUz, Math.max(64.0, fromRiftHeight),
                toX, toY, toZ, tUx, tUy, tUz, Math.max(64.0, toRiftHeight),
                dProj, dMax, coreRgb, electricRgb, elapsedSec, frameStep, seed
            );
            return;
        }

        double spanX = toX - fromX;
        double spanY = toY - fromY;
        double spanZ = toZ - fromZ;
        double worldDist = Math.sqrt(spanX * spanX + spanY * spanY + spanZ * spanZ);
        if (worldDist < 1.0) return;

        // Compute sky-bridge Bezier control points matching BeaconLinkRenderer verbatim.
        double fromAnchor = fromRiftHeight > 16.0 ? Math.min(BeaconBridgeRules.ANCHOR_UP_OFFSET, fromRiftHeight) : BeaconBridgeRules.ANCHOR_UP_OFFSET;
        double toAnchor = toRiftHeight > 16.0 ? Math.min(BeaconBridgeRules.ANCHOR_UP_OFFSET, toRiftHeight) : BeaconBridgeRules.ANCHOR_UP_OFFSET;
        double p0x = fromX + fUx * fromAnchor;
        double p0y = fromY + fUy * fromAnchor;
        double p0z = fromZ + fUz * fromAnchor;

        double p3x = toX + tUx * toAnchor;
        double p3y = toY + tUy * toAnchor;
        double p3z = toZ + tUz * toAnchor;

        double archHeight = Math.min(220.0, Math.max(6.5, worldDist * 0.30));
        double dxSpan = p3x - p0x;
        double dySpan = p3y - p0y;
        double dzSpan = p3z - p0z;

        double p1x = p0x + fUx * (archHeight * 0.78) + dxSpan * 0.18;
        double p1y = p0y + fUy * (archHeight * 0.78) + dySpan * 0.18;
        double p1z = p0z + fUz * (archHeight * 0.78) + dzSpan * 0.18;

        double p2x = p3x + tUx * (archHeight * 0.78) - dxSpan * 0.18;
        double p2y = p3y + tUy * (archHeight * 0.78) - dySpan * 0.18;
        double p2z = p3z + tUz * (archHeight * 0.78) - dzSpan * 0.18;

        // ===== PHASE 1: DEPARTURE SHAFT ASCENT & GROUND CHARGE (0.00s .. 0.48s) =====
        if (elapsedSec < 0.48) {
            double climbU = clamp01(elapsedSec / 0.17);
            double fade = elapsedSec < 0.24 ? 1.0 : clamp01(1.0 - (elapsedSec - 0.24) / 0.24);
            float flicker = 0.72f + 0.28f * hash01(seed * 97 + frameStep * 13);
            float alpha = (float) (fade * flicker);

            if (alpha > 0.02f) {
                emitShaftLightning(
                    sink, frustum,
                    fromX, fromY + 0.5, fromZ, fUx, fUy, fUz,
                    0.0, fromAnchor * climbU,
                    dProj, dMax, coreRgb, electricRgb, alpha,
                    seed * 31 + frameStep, 2
                );
            }
            // Departure ground electric shockwave ring.
            if (elapsedSec < 0.36) {
                double rp = elapsedSec / 0.36;
                double ease = 1.0 - (1.0 - rp) * (1.0 - rp);
                double ringR = 0.65 + 5.2 * ease;
                float ringA = (float) Math.pow(1.0 - rp, 1.5);
                emitHorizontalRing(
                    sink, frustum,
                    fromX + fUx * 0.75, fromY + fUy * 0.75, fromZ + fUz * 0.75,
                    fUx, fUy, fUz, ringR, 0.24 + 0.28 * (1.0 - rp),
                    dProj, dMax, coreRgb, electricRgb, ringA
                );
            }
        }

        // ===== PHASE 2: SKY-BRIDGE LIGHTNING SURGE & FORKED ARCS (0.12s .. 1.98s) =====
        if (elapsedSec >= 0.12 && elapsedSec < 1.98) {
            emitBridgeSurge(
                sink, frustum,
                p0x, p0y, p0z, p1x, p1y, p1z, p2x, p2y, p2z, p3x, p3y, p3z,
                worldDist, dProj, dMax, coreRgb, electricRgb,
                elapsedSec, frameStep, seed
            );
        }

        // ===== PHASE 3: DESTINATION SHAFT STRIKE & IMPACT SHOCKWAVE (0.49s .. 2.25s) =====
        if (elapsedSec >= 0.49) {
            double localT = elapsedSec - 0.49;
            // Lightning bolt slams down from bridge anchor to beacon base in 0.09s (hits at ~0.58s, right on teleport!).
            if (localT < 0.92) {
                double dropU = clamp01(localT / 0.09);
                double fade = localT < 0.28 ? 1.0 : clamp01(1.0 - (localT - 0.28) / 0.64);
                float flicker = 0.68f + 0.32f * hash01(seed * 131 + frameStep * 17);
                float alpha = (float) (fade * flicker);
                if (alpha > 0.02f) {
                    double bottomH = toAnchor * (1.0 - dropU);
                    emitShaftLightning(
                        sink, frustum,
                        toX, toY + 0.4, toZ, tUx, tUy, tUz,
                        bottomH, toAnchor,
                        dProj, dMax, coreRgb, electricRgb, alpha,
                        seed * 53 + frameStep + 700, 3
                    );
                }
            }

            // Twin expanding electric impact rings + radial lightning sparks after arrival strike.
            double impactT = elapsedSec - 0.55;
            if (impactT >= 0.0 && impactT < 1.15) {
                double rp1 = clamp01(impactT / 0.72);
                if (rp1 < 1.0) {
                    double ease = 1.0 - (1.0 - rp1) * (1.0 - rp1) * (1.0 - rp1);
                    emitHorizontalRing(
                        sink, frustum,
                        toX + tUx * 0.65, toY + tUy * 0.65, toZ + tUz * 0.65,
                        tUx, tUy, tUz, 0.7 + 7.4 * ease, 0.32 + 0.40 * (1.0 - rp1),
                        dProj, dMax, coreRgb, electricRgb, (float) Math.pow(1.0 - rp1, 1.35)
                    );
                }
                double rp2 = clamp01((impactT - 0.07) / 0.58);
                if (impactT >= 0.07 && rp2 < 1.0) {
                    double ease = 1.0 - (1.0 - rp2) * (1.0 - rp2);
                    emitHorizontalRing(
                        sink, frustum,
                        toX + tUx * 1.4, toY + tUy * 1.4, toZ + tUz * 1.4,
                        tUx, tUy, tUz, 0.5 + 4.8 * ease, 0.20 + 0.26 * (1.0 - rp2),
                        dProj, dMax, coreRgb, electricRgb, (float) Math.pow(1.0 - rp2, 1.4) * 0.85f
                    );
                }
                if (impactT < 0.85) {
                    emitImpactSparks(
                        sink, frustum,
                        toX + tUx * 0.9, toY + tUy * 0.9, toZ + tUz * 0.9,
                        tUx, tUy, tUz, dProj, dMax,
                        coreRgb, electricRgb, impactT, seed
                    );
                }
            }
        }
    }

    private static void emitDimensionalRiftSurge(
        BeaconEffectMesh.Sink sink, BeaconFrustum frustum, int mode,
        double fromX, double fromY, double fromZ, double fUx, double fUy, double fUz, double fromRiftH,
        double toX, double toY, double toZ, double tUx, double tUy, double tUz, double toRiftH,
        double dProj, double dMax,
        int coreRgb, int electricRgb, double elapsedSec, int frameStep, int seed
    ) {
        // Departure surge: shoots straight up the origin shaft into the overhead End-Portal rift.
        if (mode == BeaconWarpSurgePayload.MODE_RIFT_DEPART || mode == BeaconWarpSurgePayload.MODE_RIFT_BOTH) {
            if (elapsedSec < 1.25) {
                double climbU = clamp01(elapsedSec / 0.24);
                double fade = elapsedSec < 0.45 ? 1.0 : clamp01(1.0 - (elapsedSec - 0.45) / 0.80);
                float flicker = 0.70f + 0.30f * hash01(seed * 97 + frameStep * 13);
                float alpha = (float) (fade * flicker);
                if (alpha > 0.02f) {
                    emitShaftLightning(
                        sink, frustum,
                        fromX, fromY + 0.5, fromZ, fUx, fUy, fUz,
                        0.0, fromRiftH * climbU,
                        dProj, dMax, coreRgb, electricRgb, alpha,
                        seed * 31 + frameStep, 3
                    );
                }
                if (elapsedSec < 0.42) {
                    double rp = elapsedSec / 0.42;
                    double ease = 1.0 - (1.0 - rp) * (1.0 - rp);
                    emitHorizontalRing(
                        sink, frustum,
                        fromX + fUx * 0.75, fromY + fUy * 0.75, fromZ + fUz * 0.75,
                        fUx, fUy, fUz, 0.65 + 6.2 * ease, 0.28 + 0.32 * (1.0 - rp),
                        dProj, dMax, coreRgb, electricRgb, (float) Math.pow(1.0 - rp, 1.45)
                    );
                }
                // Overhead Rift flash ring as the bolt plunges into the End-Portal void!
                if (elapsedSec >= 0.18 && elapsedSec < 1.10) {
                    double rp = clamp01((elapsedSec - 0.18) / 0.92);
                    double ease = 1.0 - (1.0 - rp) * (1.0 - rp);
                    emitHorizontalRing(
                        sink, frustum,
                        fromX + fUx * (fromRiftH - 0.3), fromY + fUy * (fromRiftH - 0.3), fromZ + fUz * (fromRiftH - 0.3),
                        fUx, fUy, fUz, 3.0 + 18.0 * ease, 0.55 + 0.65 * (1.0 - rp),
                        dProj, dMax, coreRgb, electricRgb, (float) Math.pow(1.0 - rp, 1.35)
                    );
                }
            }
        }

        // Arrival strike: slams down out of the destination End-Portal rift into the ground with shockwaves.
        if (mode == BeaconWarpSurgePayload.MODE_RIFT_ARRIVE || mode == BeaconWarpSurgePayload.MODE_RIFT_BOTH) {
            double startOffset = mode == BeaconWarpSurgePayload.MODE_RIFT_ARRIVE ? 0.0 : 0.49;
            double localT = elapsedSec - startOffset;
            if (localT >= 0.0) {
                if (localT < 1.15) {
                    double dropU = clamp01(localT / 0.10);
                    double fade = localT < 0.35 ? 1.0 : clamp01(1.0 - (localT - 0.35) / 0.80);
                    float flicker = 0.68f + 0.32f * hash01(seed * 131 + frameStep * 17);
                    float alpha = (float) (fade * flicker);
                    if (alpha > 0.02f) {
                        double bottomH = toRiftH * (1.0 - dropU);
                        emitShaftLightning(
                            sink, frustum,
                            toX, toY + 0.4, toZ, tUx, tUy, tUz,
                            bottomH, toRiftH,
                            dProj, dMax, coreRgb, electricRgb, alpha,
                            seed * 53 + frameStep + 700, 3
                        );
                    }
                    // Rift eruption ring at the destination portal mouth.
                    if (localT < 0.85) {
                        double rp = localT / 0.85;
                        double ease = 1.0 - (1.0 - rp) * (1.0 - rp);
                        emitHorizontalRing(
                            sink, frustum,
                            toX + tUx * (toRiftH - 0.3), toY + tUy * (toRiftH - 0.3), toZ + tUz * (toRiftH - 0.3),
                            tUx, tUy, tUz, 2.5 + 16.0 * ease, 0.45 + 0.55 * (1.0 - rp),
                            dProj, dMax, coreRgb, electricRgb, (float) Math.pow(1.0 - rp, 1.3)
                        );
                    }
                }
                double impactT = localT - 0.06;
                if (impactT >= 0.0 && impactT < 1.15) {
                    double rp1 = clamp01(impactT / 0.72);
                    if (rp1 < 1.0) {
                        double ease = 1.0 - (1.0 - rp1) * (1.0 - rp1) * (1.0 - rp1);
                        emitHorizontalRing(
                            sink, frustum,
                            toX + tUx * 0.65, toY + tUy * 0.65, toZ + tUz * 0.65,
                            tUx, tUy, tUz, 0.7 + 7.8 * ease, 0.34 + 0.42 * (1.0 - rp1),
                            dProj, dMax, coreRgb, electricRgb, (float) Math.pow(1.0 - rp1, 1.35)
                        );
                    }
                    double rp2 = clamp01((impactT - 0.07) / 0.58);
                    if (impactT >= 0.07 && rp2 < 1.0) {
                        double ease = 1.0 - (1.0 - rp2) * (1.0 - rp2);
                        emitHorizontalRing(
                            sink, frustum,
                            toX + tUx * 1.4, toY + tUy * 1.4, toZ + tUz * 1.4,
                            tUx, tUy, tUz, 0.5 + 5.2 * ease, 0.22 + 0.28 * (1.0 - rp2),
                            dProj, dMax, coreRgb, electricRgb, (float) Math.pow(1.0 - rp2, 1.4) * 0.88f
                        );
                    }
                    if (impactT < 0.85) {
                        emitImpactSparks(
                            sink, frustum,
                            toX + tUx * 0.9, toY + tUy * 0.9, toZ + tUz * 0.9,
                            tUx, tUy, tUz, dProj, dMax,
                            coreRgb, electricRgb, impactT, seed
                        );
                    }
                }
            }
        }
    }

    private static void emitBridgeSurge(
        BeaconEffectMesh.Sink sink, BeaconFrustum frustum,
        double p0x, double p0y, double p0z,
        double p1x, double p1y, double p1z,
        double p2x, double p2y, double p2z,
        double p3x, double p3y, double p3z,
        double worldDist, double dProj, double dMax,
        int coreRgb, int electricRgb,
        double elapsedSec, int frameStep, int seed
    ) {
        // Conservative projected control-hull AABB frustum check before evaluating segments.
        double pmx = 0.125 * p0x + 0.375 * p1x + 0.375 * p2x + 0.125 * p3x;
        double pmy = 0.125 * p0y + 0.375 * p1y + 0.375 * p2y + 0.125 * p3y;
        double pmz = 0.125 * p0z + 0.375 * p1z + 0.375 * p2z + 0.125 * p3z;

        double minX = Double.POSITIVE_INFINITY, minY = Double.POSITIVE_INFINITY, minZ = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY, maxY = Double.NEGATIVE_INFINITY, maxZ = Double.NEGATIVE_INFINITY;
        for (int c = 0; c < 5; c++) {
            double cx, cy, cz;
            switch (c) {
                case 0 -> { cx = p0x; cy = p0y; cz = p0z; }
                case 1 -> { cx = p1x; cy = p1y; cz = p1z; }
                case 2 -> { cx = p2x; cy = p2y; cz = p2z; }
                case 3 -> { cx = p3x; cy = p3y; cz = p3z; }
                default -> { cx = pmx; cy = pmy; cz = pmz; }
            }
            double sc = shellScale(Math.sqrt(cx * cx + cy * cy + cz * cz), dProj, dMax);
            double sx = cx * sc, sy = cy * sc, sz = cz * sc;
            if (sx < minX) minX = sx;
            if (sy < minY) minY = sy;
            if (sz < minZ) minZ = sz;
            if (sx > maxX) maxX = sx;
            if (sy > maxY) maxY = sy;
            if (sz > maxZ) maxZ = sz;
        }
        if (!frustum.testAab(minX - 18.0, minY - 18.0, minZ - 18.0, maxX + 18.0, maxY + 18.0, maxZ + 18.0)) {
            return;
        }

        // Bolt head rushes across the entire bridge from t = 0.12s to t = 0.54s (0.42s transit).
        double travelRaw = clamp01((elapsedSec - 0.12) / 0.42);
        // Quick explosive launch with smooth deceleration right into the destination anchor.
        double uHead = travelRaw < 1.0 ? 1.0 - Math.pow(1.0 - travelRaw, 1.35) : 1.0;

        double intensity;
        if (elapsedSec <= 0.58) {
            intensity = 1.0;
        } else {
            double decay = clamp01((elapsedSec - 0.58) / 1.40);
            float crackle = 0.55f + 0.45f * hash01(seed * 193 + frameStep * 29);
            intensity = Math.pow(1.0 - decay, 1.65) * crackle;
        }
        if (intensity <= 0.02) return;

        int segs = Mth.clamp((int) Math.ceil(worldDist / 2.5), 18, MAX_BRIDGE_SEGS);
        float invSegs = 1.0f / segs;

        // Sample Bezier spine & project onto sky shell.
        for (int s = 0; s <= segs; s++) {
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
            SPINE_X[s] = (float) (rx * sc);
            SPINE_Y[s] = (float) (ry * sc);
            SPINE_Z[s] = (float) (rz * sc);
            DIST_SCALE[s] = (float) (Math.max(1.0, dist / 140.0) * sc);
        }

        // Parallel-transport orthonormal frames along the spine.
        float prevRx = 0.0f, prevRy = 0.0f, prevRz = 0.0f;
        boolean hasPrev = false;
        for (int s = 0; s < segs; s++) {
            float ddx = SPINE_X[s + 1] - SPINE_X[s];
            float ddy = SPINE_Y[s + 1] - SPINE_Y[s];
            float ddz = SPINE_Z[s + 1] - SPINE_Z[s];
            float lenSq = ddx * ddx + ddy * ddy + ddz * ddz;
            float dirX, dirY, dirZ;
            if (lenSq > 1.0e-10f) {
                float inv = (float) (1.0 / Math.sqrt(lenSq));
                dirX = ddx * inv; dirY = ddy * inv; dirZ = ddz * inv;
            } else {
                dirX = 0.0f; dirY = 1.0f; dirZ = 0.0f;
            }
            float rgtX, rgtY, rgtZ;
            if (!hasPrev) {
                if (Math.abs(dirY) < 0.92f) {
                    float inv = (float) (1.0 / Math.sqrt(dirX * dirX + dirZ * dirZ));
                    rgtX = -dirZ * inv; rgtY = 0.0f; rgtZ = dirX * inv;
                } else {
                    float inv = (float) (1.0 / Math.sqrt(dirZ * dirZ + dirY * dirY));
                    rgtX = 0.0f; rgtY = dirZ * inv; rgtZ = -dirY * inv;
                }
            } else {
                float dot = prevRx * dirX + prevRy * dirY + prevRz * dirZ;
                float prx = prevRx - dirX * dot;
                float pry = prevRy - dirY * dot;
                float prz = prevRz - dirZ * dot;
                float pLenSq = prx * prx + pry * pry + prz * prz;
                if (pLenSq < 1.0e-6f) {
                    float inv = (float) (1.0 / Math.sqrt(dirX * dirX + dirZ * dirZ + 1.0e-6f));
                    rgtX = -dirZ * inv; rgtY = 0.0f; rgtZ = dirX * inv;
                } else {
                    float inv = (float) (1.0 / Math.sqrt(pLenSq));
                    rgtX = prx * inv; rgtY = pry * inv; rgtZ = prz * inv;
                }
            }
            float ortX = dirY * rgtZ - dirZ * rgtY;
            float ortY = dirZ * rgtX - dirX * rgtZ;
            float ortZ = dirX * rgtY - dirY * rgtX;
            if (s == 0) {
                RIGHT_X[0] = rgtX; RIGHT_Y[0] = rgtY; RIGHT_Z[0] = rgtZ;
                ORTHO_X[0] = ortX; ORTHO_Y[0] = ortY; ORTHO_Z[0] = ortZ;
            }
            RIGHT_X[s + 1] = rgtX; RIGHT_Y[s + 1] = rgtY; RIGHT_Z[s + 1] = rgtZ;
            ORTHO_X[s + 1] = ortX; ORTHO_Y[s + 1] = ortY; ORTHO_Z[s + 1] = ortZ;
            prevRx = rgtX; prevRy = rgtY; prevRz = rgtZ;
            hasPrev = true;
        }

        // Active range of segments along the bridge.
        int maxIdx = Math.min(segs, Math.max(1, (int) Math.ceil(uHead * segs)));
        float baseJitter = (float) Math.min(4.8, Math.max(0.55, worldDist * 0.022));

        // 1) Primary thick jagged bolt + 2) Two whipping secondary plasma arcs.
        int strandCount = elapsedSec < 1.35 ? 3 : 2;
        for (int strand = 0; strand < strandCount; strand++) {
            boolean primary = strand == 0;
            float jitterScale = primary ? baseJitter : baseJitter * (1.65f + 0.35f * strand);
            int strandSeed = seed * 409 + frameStep * (primary ? 37 : 53 + strand * 19) + strand * 1013;

            for (int s = 0; s <= maxIdx; s++) {
                float u = s * invSegs;
                // Anchor pins cleanly at u=0 and u=1 (and smoothly narrows right at the rushing head).
                float endPin = Math.min(1.0f, Math.min(u * 8.0f, (1.0f - u) * 8.0f));
                if (uHead < 0.999 && s == maxIdx) {
                    endPin *= 0.25f;
                }
                float j1 = (hash01(strandSeed + s * 23) * 2.0f - 1.0f) * jitterScale * endPin * DIST_SCALE[s];
                float j2 = (hash01(strandSeed + s * 41 + 997) * 2.0f - 1.0f) * jitterScale * endPin * DIST_SCALE[s];
                // Subtle spiral twist on secondary arcs for dynamic electric energy.
                if (!primary) {
                    double ang = u * Math.PI * (5.0 + strand * 2.0) - elapsedSec * 14.0 + strand * 2.1;
                    float spiral = (0.45f + 0.55f * endPin) * jitterScale * 0.45f * DIST_SCALE[s];
                    j1 += (float) Math.cos(ang) * spiral;
                    j2 += (float) Math.sin(ang) * spiral;
                }
                BOLT_X[s] = SPINE_X[s] + RIGHT_X[s] * j1 + ORTHO_X[s] * j2;
                BOLT_Y[s] = SPINE_Y[s] + RIGHT_Y[s] * j1 + ORTHO_Y[s] * j2;
                BOLT_Z[s] = SPINE_Z[s] + RIGHT_Z[s] * j1 + ORTHO_Z[s] * j2;
            }

            // Clamp final vertex smoothly to the exact interpolated uHead point while traveling.
            if (uHead < 0.999 && maxIdx > 0) {
                float segF = (float) (uHead * segs);
                int prev = Math.min(segs - 1, (int) Math.floor(segF));
                float frac = Mth.clamp(segF - prev, 0.0f, 1.0f);
                BOLT_X[maxIdx] = Mth.lerp(frac, SPINE_X[prev], SPINE_X[prev + 1]);
                BOLT_Y[maxIdx] = Mth.lerp(frac, SPINE_Y[prev], SPINE_Y[prev + 1]);
                BOLT_Z[maxIdx] = Mth.lerp(frac, SPINE_Z[prev], SPINE_Z[prev + 1]);
            }

            float coreWidthBase = primary ? 0.22f : 0.105f;
            float glowWidthBase = primary ? 0.68f : 0.34f;

            for (int s = 0; s < maxIdx; s++) {
                float uMid = (s + 0.5f) * invSegs;
                // Surge head boost: brightest near the advancing front, trailing glow behind.
                float distBehindHead = (float) Math.max(0.0, uHead - uMid);
                float headBoost = travelRaw < 1.0
                    ? (float) Math.exp(-distBehindHead * 4.5) * 0.65f + 0.55f
                    : 1.0f;
                float segIntensity = (float) (intensity * headBoost * (primary ? 1.0 : 0.72));
                if (segIntensity <= 0.02f) continue;

                float ds = 0.5f * (DIST_SCALE[s] + DIST_SCALE[s + 1]);
                float glowW = glowWidthBase * ds * (0.85f + 0.45f * Math.min(1.0f, headBoost));
                float coreW = coreWidthBase * ds * (0.85f + 0.35f * Math.min(1.0f, headBoost));

                int glowAlpha = Math.clamp(Math.round(135.0f * segIntensity), 8, 220);
                int coreAlpha = Math.clamp(Math.round(255.0f * Math.min(1.0f, segIntensity * 1.15f)), 24, 255);
                int glowArgb = (glowAlpha << 24) | electricRgb;
                int coreArgb = (coreAlpha << 24) | coreRgb;

                emitCameraRibbon(sink, BOLT_X[s], BOLT_Y[s], BOLT_Z[s], BOLT_X[s + 1], BOLT_Y[s + 1], BOLT_Z[s + 1], glowW, glowArgb);
                emitCameraRibbon(sink, BOLT_X[s], BOLT_Y[s], BOLT_Z[s], BOLT_X[s + 1], BOLT_Y[s + 1], BOLT_Z[s + 1], coreW, coreArgb);
            }

            // 3) Branching offshoot lightning forks snapping off the primary bolt.
            if (primary && intensity > 0.18) {
                int forkCount = Math.min(6, Math.max(2, maxIdx / 4));
                for (int f = 0; f < forkCount; f++) {
                    int fSeed = seed * 733 + frameStep * 61 + f * 149;
                    float pick = hash01(fSeed);
                    // Bias forks toward the leading half of the surging bolt.
                    int anchorIdx = Math.max(1, Math.min(maxIdx - 1, (int) (maxIdx * (0.25f + 0.72f * pick))));
                    float fx0 = BOLT_X[anchorIdx];
                    float fy0 = BOLT_Y[anchorIdx];
                    float fz0 = BOLT_Z[anchorIdx];
                    float fScale = DIST_SCALE[anchorIdx];
                    float dirAng = hash01(fSeed + 7) * (float) (Math.PI * 2.0);
                    float outR = (float) Math.cos(dirAng);
                    float outO = (float) Math.sin(dirAng);
                    float forkLen = (1.6f + 2.8f * hash01(fSeed + 19)) * Math.min(2.6f, Math.max(0.75f, baseJitter * 0.55f)) * fScale;

                    float px = fx0, py = fy0, pz = fz0;
                    for (int k = 1; k <= 3; k++) {
                        float stepFrac = k / 3.0f;
                        float jx = (hash01(fSeed + k * 31) * 2.0f - 1.0f) * forkLen * 0.28f;
                        float jy = (hash01(fSeed + k * 47) * 2.0f - 1.0f) * forkLen * 0.28f;
                        float stepDist = forkLen * 0.36f;
                        float nx = px + (RIGHT_X[anchorIdx] * outR + ORTHO_X[anchorIdx] * outO) * stepDist
                            + RIGHT_X[anchorIdx] * jx + ORTHO_X[anchorIdx] * jy;
                        float ny = py + (RIGHT_Y[anchorIdx] * outR + ORTHO_Y[anchorIdx] * outO) * stepDist
                            + RIGHT_Y[anchorIdx] * jx + ORTHO_Y[anchorIdx] * jy;
                        float nz = pz + (RIGHT_Z[anchorIdx] * outR + ORTHO_Z[anchorIdx] * outO) * stepDist
                            + RIGHT_Z[anchorIdx] * jx + ORTHO_Z[anchorIdx] * jy;

                        float taper = 1.0f - (k - 1) * 0.28f;
                        int faGlow = Math.clamp(Math.round(125.0f * (float) intensity * taper), 8, 195);
                        int faCore = Math.clamp(Math.round(235.0f * (float) intensity * taper), 16, 255);
                        emitCameraRibbon(sink, px, py, pz, nx, ny, nz, 0.22f * taper * fScale, (faGlow << 24) | electricRgb);
                        emitCameraRibbon(sink, px, py, pz, nx, ny, nz, 0.08f * taper * fScale, (faCore << 24) | coreRgb);
                        px = nx; py = ny; pz = nz;
                    }
                }
            }
        }

        // 4) Blazing plasma spark head racing along the bridge while in transit!
        if (travelRaw < 1.0) {
            float hx = BOLT_X[maxIdx];
            float hy = BOLT_Y[maxIdx];
            float hz = BOLT_Z[maxIdx];
            float hScale = DIST_SCALE[maxIdx];
            emitPlasmaCorona(sink, hx, hy, hz, hScale, coreRgb, electricRgb, 1.0f, seed * 89 + frameStep);
        }
    }

    private static void emitShaftLightning(
        BeaconEffectMesh.Sink sink, BeaconFrustum frustum,
        double baseX, double baseY, double baseZ,
        double ux, double uy, double uz,
        double startH, double endH,
        double dProj, double dMax,
        int coreRgb, int electricRgb, float alpha,
        int seed, int strands
    ) {
        if (endH - startH < 0.5) return;

        // Orthonormal basis perpendicular to beacon shaft up axis.
        double rx, ry, rz;
        if (Math.abs(uz) < 0.95) {
            double inv = 1.0 / Math.sqrt(ux * ux + uy * uy);
            rx = uy * inv; ry = -ux * inv; rz = 0.0;
        } else {
            double inv = 1.0 / Math.sqrt(uy * uy + uz * uz);
            rx = 0.0; ry = uz * inv; rz = -uy * inv;
        }
        double ox = uy * rz - uz * ry;
        double oy = uz * rx - ux * rz;
        double oz = ux * ry - uy * rx;

        // Quick frustum cull on projected shaft segment.
        double sx0 = baseX + ux * startH, sy0 = baseY + uy * startH, sz0 = baseZ + uz * startH;
        double sx1 = baseX + ux * endH, sy1 = baseY + uy * endH, sz1 = baseZ + uz * endH;
        double sc0 = shellScale(Math.sqrt(sx0 * sx0 + sy0 * sy0 + sz0 * sz0), dProj, dMax);
        double sc1 = shellScale(Math.sqrt(sx1 * sx1 + sy1 * sy1 + sz1 * sz1), dProj, dMax);
        if (!frustum.testSegment(sx0 * sc0, sy0 * sc0, sz0 * sc0, sx1 * sc1, sy1 * sc1, sz1 * sc1, 8.0)) {
            return;
        }

        int glowAlpha = Math.clamp(Math.round(145.0f * alpha), 10, 225);
        int coreAlpha = Math.clamp(Math.round(255.0f * alpha), 20, 255);
        int glowArgb = (glowAlpha << 24) | electricRgb;
        int coreArgb = (coreAlpha << 24) | coreRgb;

        for (int st = 0; st < strands; st++) {
            boolean primary = st == 0;
            int sSeed = seed + st * 521;
            float spread = primary ? 1.15f : 2.35f;
            float prevX = 0, prevY = 0, prevZ = 0, prevDs = 1.0f;

            for (int i = 0; i <= SHAFT_SEGS; i++) {
                double f = (double) i / SHAFT_SEGS;
                double h = startH + (endH - startH) * f;
                double pin = Math.min(1.0, Math.min(f * 6.0, (1.0 - f) * 6.0));
                double j1 = (hash01(sSeed + i * 19) * 2.0 - 1.0) * spread * pin;
                double j2 = (hash01(sSeed + i * 37 + 419) * 2.0 - 1.0) * spread * pin;
                double wx = baseX + ux * h + rx * j1 + ox * j2;
                double wy = baseY + uy * h + ry * j1 + oy * j2;
                double wz = baseZ + uz * h + rz * j1 + oz * j2;
                double dist = Math.sqrt(wx * wx + wy * wy + wz * wz);
                double sc = shellScale(dist, dProj, dMax);
                float px = (float) (wx * sc);
                float py = (float) (wy * sc);
                float pz = (float) (wz * sc);
                float ds = (float) (Math.max(1.0, dist / 140.0) * sc);

                if (i > 0) {
                    float avgDs = 0.5f * (prevDs + ds);
                    float gW = (primary ? 0.55f : 0.28f) * avgDs;
                    float cW = (primary ? 0.18f : 0.09f) * avgDs;
                    emitCameraRibbon(sink, prevX, prevY, prevZ, px, py, pz, gW, glowArgb);
                    emitCameraRibbon(sink, prevX, prevY, prevZ, px, py, pz, cW, coreArgb);
                }
                prevX = px; prevY = py; prevZ = pz; prevDs = ds;
            }
        }
    }

    private static void emitPlasmaCorona(
        BeaconEffectMesh.Sink sink,
        float hx, float hy, float hz, float scale,
        int coreRgb, int electricRgb, float alpha, int seed
    ) {
        int coreArgb = (Math.clamp(Math.round(255.0f * alpha), 20, 255) << 24) | coreRgb;
        int glowArgb = (Math.clamp(Math.round(170.0f * alpha), 15, 235) << 24) | electricRgb;

        // 8 crackling spark rays radiating from the moving bolt head.
        for (int i = 0; i < 8; i++) {
            float dx = hash01(seed + i * 29) * 2.0f - 1.0f;
            float dy = hash01(seed + i * 43 + 17) * 2.0f - 1.0f;
            float dz = hash01(seed + i * 67 + 53) * 2.0f - 1.0f;
            float lenSq = dx * dx + dy * dy + dz * dz;
            if (lenSq < 1.0e-5f) continue;
            float inv = (float) (1.0 / Math.sqrt(lenSq));
            float rayLen = (2.2f + 3.2f * hash01(seed + i * 83)) * scale;
            float ex = hx + dx * inv * rayLen;
            float ey = hy + dy * inv * rayLen;
            float ez = hz + dz * inv * rayLen;
            emitCameraRibbon(sink, hx, hy, hz, ex, ey, ez, 0.34f * scale, glowArgb);
            emitCameraRibbon(sink, hx, hy, hz, ex, ey, ez, 0.14f * scale, coreArgb);
        }
    }

    private static void emitImpactSparks(
        BeaconEffectMesh.Sink sink, BeaconFrustum frustum,
        double cx, double cy, double cz,
        double ux, double uy, double uz,
        double dProj, double dMax,
        int coreRgb, int electricRgb,
        double impactT, int seed
    ) {
        double dist = Math.sqrt(cx * cx + cy * cy + cz * cz);
        double sc = shellScale(dist, dProj, dMax);
        if (!frustum.testSphere(cx * sc, cy * sc, cz * sc, 12.0 * sc)) return;

        double rx, ry, rz;
        if (Math.abs(uz) < 0.95) {
            double inv = 1.0 / Math.sqrt(ux * ux + uy * uy);
            rx = uy * inv; ry = -ux * inv; rz = 0.0;
        } else {
            double inv = 1.0 / Math.sqrt(uy * uy + uz * uz);
            rx = 0.0; ry = uz * inv; rz = -uy * inv;
        }
        double ox = uy * rz - uz * ry;
        double oy = uz * rx - ux * rz;
        double oz = ux * ry - uy * rx;

        double p = clamp01(impactT / 0.85);
        float alpha = (float) Math.pow(1.0 - p, 1.4);
        int glowArgb = (Math.clamp(Math.round(160.0f * alpha), 8, 220) << 24) | electricRgb;
        int coreArgb = (Math.clamp(Math.round(255.0f * alpha), 16, 255) << 24) | coreRgb;
        float ds = (float) (Math.max(1.0, dist / 140.0) * sc);

        for (int i = 0; i < 12; i++) {
            double ang = (Math.PI * 2.0 * i) / 12.0 + hash01(seed + i * 31) * 0.45;
            double speed = 5.5 + 5.0 * hash01(seed + i * 59);
            double upVel = 3.0 + 4.5 * hash01(seed + i * 89);
            double r0 = speed * impactT * 0.72;
            double r1 = r0 + (1.1 + 1.4 * (1.0 - p));
            double h0 = Math.max(0.0, upVel * impactT - 3.2 * impactT * impactT);
            double h1 = Math.max(0.0, upVel * (impactT + 0.07) - 3.2 * (impactT + 0.07) * (impactT + 0.07));
            double ca = Math.cos(ang), sa = Math.sin(ang);

            float ax = (float) ((cx + (rx * ca + ox * sa) * r0 + ux * h0) * sc);
            float ay = (float) ((cy + (ry * ca + oy * sa) * r0 + uy * h0) * sc);
            float az = (float) ((cz + (rz * ca + oz * sa) * r0 + uz * h0) * sc);

            float bx = (float) ((cx + (rx * ca + ox * sa) * r1 + ux * h1) * sc);
            float by = (float) ((cy + (ry * ca + oy * sa) * r1 + uy * h1) * sc);
            float bz = (float) ((cz + (rz * ca + oz * sa) * r1 + uz * h1) * sc);

            emitCameraRibbon(sink, ax, ay, az, bx, by, bz, 0.22f * ds, glowArgb);
            emitCameraRibbon(sink, ax, ay, az, bx, by, bz, 0.08f * ds, coreArgb);
        }
    }

    private static void emitHorizontalRing(
        BeaconEffectMesh.Sink sink, BeaconFrustum frustum,
        double cx, double cy, double cz,
        double ux, double uy, double uz,
        double radius, double halfThickness,
        double dProj, double dMax,
        int coreRgb, int electricRgb, float alpha
    ) {
        if (alpha <= 0.02f) return;
        double dist = Math.sqrt(cx * cx + cy * cy + cz * cz);
        double sc = shellScale(dist, dProj, dMax);
        if (!frustum.testSphere(cx * sc, cy * sc, cz * sc, (radius + 2.0) * sc)) return;

        double rx, ry, rz;
        if (Math.abs(uz) < 0.95) {
            double inv = 1.0 / Math.sqrt(ux * ux + uy * uy);
            rx = uy * inv; ry = -ux * inv; rz = 0.0;
        } else {
            double inv = 1.0 / Math.sqrt(uy * uy + uz * uz);
            rx = 0.0; ry = uz * inv; rz = -uy * inv;
        }
        double ox = uy * rz - uz * ry;
        double oy = uz * rx - ux * rz;
        double oz = ux * ry - uy * rx;

        int segs = 24;
        int glowArgb = (Math.clamp(Math.round(145.0f * alpha), 8, 220) << 24) | electricRgb;
        int coreArgb = (Math.clamp(Math.round(240.0f * alpha), 16, 255) << 24) | coreRgb;
        float glowW = (float) (halfThickness * 1.45 * sc);
        float coreW = (float) (halfThickness * 0.48 * sc);

        float prevX = 0, prevY = 0, prevZ = 0;
        for (int i = 0; i <= segs; i++) {
            double a = (Math.PI * 2.0 * i) / segs;
            double ca = Math.cos(a) * radius;
            double sa = Math.sin(a) * radius;
            float px = (float) ((cx + rx * ca + ox * sa) * sc);
            float py = (float) ((cy + ry * ca + oy * sa) * sc);
            float pz = (float) ((cz + rz * ca + oz * sa) * sc);
            if (i > 0) {
                emitCameraRibbon(sink, prevX, prevY, prevZ, px, py, pz, glowW, glowArgb);
                emitCameraRibbon(sink, prevX, prevY, prevZ, px, py, pz, coreW, coreArgb);
            }
            prevX = px; prevY = py; prevZ = pz;
        }
    }

    /**
     * Emits a single camera-facing CCW quad along segment A -> B (camera is at origin).
     * Always faces the viewer from every angle while emitting only 4 vertices per segment.
     */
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

        // side = dir x toCam -> CCW quad (A-side, A+side, B+side, B-side) faces +toCam.
        float sx = dy * toCamZ - dz * toCamY;
        float sy = dz * toCamX - dx * toCamZ;
        float sz = dx * toCamY - dy * toCamX;
        float sLenSq = sx * sx + sy * sy + sz * sz;
        if (sLenSq < 1.0e-10f) {
            // Degenerate view looking directly down the segment: pick any perpendicular axis.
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

    private static int blendElectricTint(int rgb) {
        // Blend beacon color with electric cyan (#4CE8FF) so even dark dyes crackle brightly.
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        int er = Math.clamp(Math.round(r * 0.62f + 0x4C * 0.38f), 0, 255);
        int eg = Math.clamp(Math.round(g * 0.62f + 0xE8 * 0.38f), 0, 255);
        int eb = Math.clamp(Math.round(b * 0.62f + 0xFF * 0.38f), 0, 255);
        return (er << 16) | (eg << 8) | eb;
    }

    private static int mixTowardWhite(int rgb, float t) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        int nr = Math.clamp(Math.round(r + (255 - r) * t), 0, 255);
        int ng = Math.clamp(Math.round(g + (255 - g) * t), 0, 255);
        int nb = Math.clamp(Math.round(b + (255 - b) * t), 0, 255);
        return (nr << 16) | (ng << 8) | nb;
    }

    private static float hash01(int x) {
        int h = x * 0x27d4eb2d;
        h ^= h >>> 15;
        h *= 0x85ebca6b;
        h ^= h >>> 13;
        return (h & 0x00FFFFFF) / (float) 0x01000000;
    }

    private static double clamp01(double v) {
        return v <= 0.0 ? 0.0 : (v >= 1.0 ? 1.0 : v);
    }

    private static final class ActiveSurge {
        final BeaconWarpSurgePayload payload;
        final int seed;
        double startWorldTimeSec = Double.NaN;

        ActiveSurge(BeaconWarpSurgePayload payload, int seed) {
            this.payload = payload;
            this.seed = seed;
        }
    }
}
