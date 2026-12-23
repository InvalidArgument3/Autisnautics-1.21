package com.murllo.beacon.client;

import com.google.gson.Gson;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.murllo.beacon.BeaconBridgeRules;
import com.murllo.beacon.BeaconOptics;
import com.murllo.beacon.BeaconVisualStyle;
import com.murllo.beacon.BeaconWarpRules;
import com.murllo.beacon.api.BeaconHooks;
import com.murllo.beacon.network.BeaconWarpSurgePayload;
import com.murllo.beacon.network.BeaconWarpTargetsPayload;
import com.murllo.beacon.network.OpenBeaconStylePayload;
import com.murllo.beacon.network.RenameBeaconPayload;
import com.murllo.beacon.network.SyncBeaconBeamsPayload;
import com.murllo.beacon.network.SyncBeaconBeamsPayload.BeamEntry;
import com.murllo.beacon.network.SyncBeaconBeamsPayload.ColorBand;
import com.murllo.beacon.network.UnlockDimensionalRiftPayload;
import com.murllo.beacon.network.UpdateBeaconVisualStylePayload;
import com.murllo.beacon.network.WarpToBeaconPayload;
import com.sun.management.ThreadMXBean;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.connection.ConnectionType;
import org.joml.Matrix4f;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

final class BeaconEffectsTest {
    static final Vec3 UP = new Vec3(0, 1, 0);
    static final Vec3 BASE = new Vec3(1, -2, 19);
    static final double IDLE = Double.POSITIVE_INFINITY;
    static final int RED = 0xff2424, BLUE = 0x10ccff;

    static BeamEntry beam(int tiers, BeaconOptics optics, int color, boolean paused) {
        return new BeamEntry(new BlockPos(-7, 65, 30), color, List.of(new ColorBand(0, RED), new ColorBand(15, color)), optics,
            7, tiers, 85, paused, "grid", -6.5, 65, 30.5, 0, 1, 0);
    }

    private static BeaconEffects none() {
        BeaconEffects f = new BeaconEffects();
        f.aurora = f.halo = f.skyWave = f.ignition = f.sparks = f.funnel = f.nozzle = f.pressureRings =
            f.plates = f.containment = f.pyramidGlint = f.vortex = f.debris = false;
        return f;
    }

    private static class Mesh implements BeaconEffectMesh.Sink {
        int count;
        double lowest = IDLE, highest = -IDLE;
        Set<Integer> colors = new HashSet<>();
        @Override public void vertex(double x, double y, double z, int rgba, float nx, float ny, float nz) {
            if (!Double.isFinite(x * x + y * y + z * z + nx * nx + ny * ny + nz * nz)) fail("Nonfinite mesh");
            lowest = Math.min(lowest, y - BASE.y);
            highest = Math.max(highest, y - BASE.y);
            colors.add(rgba & 0xffffff);
            count++;
        }
    }

    private static Mesh draw(BeaconEffects fx, BeamEntry b, double age, double night) {
        Mesh m = new Mesh();
        BeaconPowerRenderer.draw(m, fx, b, BASE, UP, age, 17, 1024, 1, night);
        assertEquals(0, m.count % 4);
        return m;
    }

    @Test void geometryIsFiniteAcrossTiersShapesAndTransforms() {
        BeaconEffects fx = new BeaconEffects();
        for (int n = 1; n <= 10; n++) {
            BeamEntry b = beam(n, BeaconOptics.OPEN, BLUE, false);
            for (var shape : BeaconEffects.Shape.values()) {
                fx.shape = shape;
                for (Vec3 axis : List.of(UP, new Vec3(1,2,3).normalize(), new Vec3(0,0,1))) {
                    for (double age : new double[] {2, 26, 72, IDLE}) {
                        Mesh m = new Mesh();
                        BeaconPowerRenderer.draw(m, fx, b, BASE, axis, age, 7, 70, 1, 1);
                        assertTrue(m.count > 0 && m.count % 4 == 0);
                    }
                }
            }
        }
    }

    @Test void wavesSeparateInTimeAndSpaceWithoutReplaying() {
        BeamEntry b = beam(4, BeaconOptics.OPEN, BLUE, false);
        BeaconEffects fx = none();
        fx.ignition = fx.skyWave = true;
        Mesh initial = draw(fx, b, 5, 0);
        assertTrue(initial.count > 0 && initial.highest < 1.0 && initial.lowest > 0);
        Mesh above = draw(fx, b, 50, 0);
        assertTrue(above.count > 0 && above.lowest > 90);
        assertEquals(0, draw(fx, b, 113, 0).count);
        assertEquals(0, draw(fx, b, IDLE, 0).count);
    }

    @Test void funnelOpensSequentiallyAndSamplesHeight() {
        BeaconEffects fx = none();
        fx.shape = BeaconEffects.Shape.SQUARE;
        fx.funnel = true;
        BeamEntry b = beam(10, BeaconOptics.OPEN, BLUE, false);
        assertEquals(0, draw(fx, b, 20, 1).count);
        Mesh first = draw(fx, b, 26, 1);
        assertEquals(32, first.count);
        assertEquals(Set.of(RED), first.colors);
        Mesh all = draw(fx, b, IDLE, 0);
        assertEquals(Set.of(RED, BLUE), all.colors);
        assertEquals(10 * first.count, all.count);
        fx.funnelColor = BeaconEffects.Tint.WHITE;
        assertEquals(Set.of(0xffffff), draw(fx, b, IDLE, 0).colors);
        fx.shape = BeaconEffects.Shape.HEXAGON;
        assertEquals(480, draw(fx, b, IDLE, 0).count);
    }

    @Test void auroraDoesNotNeedLinksAndRespectsTimeColorAndAlpha() {
        BeaconEffects fx = none();
        fx.aurora = true;
        BeamEntry b = beam(8, BeaconOptics.OPEN, BLUE, false);
        assertEquals(0, draw(fx, b, IDLE, BeaconSkyEffects.night(6000)).count);
        assertTrue(draw(fx, b, IDLE, BeaconSkyEffects.night(18000)).colors.size() >= 4);
        fx.auroraColor = BeaconEffects.AuroraColor.BEAM;
        fx.nightOnly = false;
        assertEquals(Set.of(BLUE), draw(fx, b, IDLE, 0).colors);
        fx.transparency = 1;
        assertEquals(0, draw(fx, b, IDLE, 1).count);
    }

    @Test void glassClipsEffectsAndTintedGlassAlsoClipsTheShaft() {
        BeaconOptics glass = new BeaconOptics(14, 0, RED), tinted = new BeaconOptics(7, 7, BLUE);
        assertEquals(IDLE, glass.clipBeam(IDLE));
        assertEquals(7, tinted.clipBeam(IDLE));
        assertEquals(4, tinted.clipBeam(4));
        BeaconEffects fx = none();
        fx.funnel = fx.aurora = fx.halo = true;
        assertEquals(Set.of(RED), draw(fx, beam(10, glass, BLUE, false), IDLE, 1).colors);
        assertEquals(0, draw(fx, beam(10, tinted, BLUE, false), IDLE, 1).count);
    }

    @Test void independentBeaconsCanShareOnePyramid() {
        BlockPos origin = new BlockPos(123, 90, -200);
        for (int x : new int[]{-4, 4}) for (int z : new int[]{-4, 4}) {
            BlockPos corner = origin.offset(x, 0, z);
            assertTrue(BeaconOptics.sharesBase(origin, 10, "a", corner, 6, "a"));
            assertFalse(BeaconOptics.sharesBase(origin, 10, "a", corner, 6, "b"));
            assertFalse(BeaconOptics.sharesBase(origin, 10, "a", corner.above(), 6, "a"));
            assertFalse(BeaconOptics.sharesBase(origin, 10, "a", corner, 1, "a"));
        }
    }

    @Test void linksFollowColorRangeAndCaps() {
        BeaconEffects fx = new BeaconEffects();
        BeamEntry a = beam(4, BeaconOptics.OPEN, BLUE, false), b = beam(4, BeaconOptics.OPEN, RED, false);
        assertEquals(15000, BeaconLinkRenderer.range(fx, a, b));
        fx.matchingLinks = true;
        assertEquals(0, BeaconLinkRenderer.range(fx, a, b));
        fx.useCombinedReach = true;
        assertEquals(170, BeaconLinkRenderer.range(fx, a, a));
        assertEquals(0, BeaconLinkRenderer.range(fx, a, beam(4, new BeaconOptics(30, 0, RED), BLUE, false)));
        assertEquals(0, BeaconLinkRenderer.range(fx, a, beam(4, BeaconOptics.OPEN, BLUE, true)));
    }

    @Test void earlyOutsSuppressAllQuads() {
        BeaconEffects fx = new BeaconEffects();
        BeamEntry b = beam(4, BeaconOptics.OPEN, BLUE, false);
        assertEquals(0, draw(fx, beam(4, BeaconOptics.OPEN, BLUE, true), 15, 1).count);
        assertEquals(0, draw(fx, b, 0, 1).count);
        assertEquals(0, draw(none(), b, 15, 1).count);
        Mesh m = new Mesh();
        BeaconPowerRenderer.draw(m, fx, b, BASE, UP, IDLE, 5, 80, 0, 1);
        BeaconPowerRenderer.draw(m, fx, b, BASE.scale(300), UP, IDLE, 5, 80, 1, 1);
        assertEquals(0, m.count);
    }

    @Test void settingsRoundTripAndValidate() {
        Gson gson = new Gson();
        BeaconEffects fx = gson.fromJson("{\"cubes\":8000,\"shape\":\"future\",\"transparency\":-1}", BeaconEffects.class);
        fx.validate();
        assertEquals(200, fx.cubes);
        assertEquals(0, fx.transparency);
        assertEquals(BeaconEffects.Shape.CIRCLE, fx.shape);
        fx.shape = BeaconEffects.Shape.OCTAGON;
        fx.matchingLinks = true;
        BeaconEffects copy = gson.fromJson(gson.toJson(fx), BeaconEffects.class);
        assertEquals(fx.shape, copy.shape);
        assertTrue(copy.matchingLinks);
    }

    @Test void wireRoundTripPreservesCapsBandsAndGrid() {
        var payload = new SyncBeaconBeamsPayload("minecraft:overworld", List.of(
            beam(10, new BeaconOptics(8, 15, 0xffcc00), BLUE, false), beam(1, BeaconOptics.OPEN, RED, true)));
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY, ConnectionType.NEOFORGE);
        try {
            SyncBeaconBeamsPayload.STREAM_CODEC.encode(buffer, payload);
            assertEquals(payload, SyncBeaconBeamsPayload.STREAM_CODEC.decode(buffer));
            assertEquals(0, buffer.readableBytes());
        } finally {
            buffer.release();
        }
    }

    @Test void frustumCullingSkipsOffscreenGeometryAndKeepsVisibleGeometry() {
        BeaconEffects fx = new BeaconEffects();
        fx.nightOnly = false;
        BeamEntry b = beam(10, BeaconOptics.OPEN, BLUE, false);
        Matrix4f proj = new Matrix4f().perspective((float) Math.toRadians(70.0), 16.0f / 9.0f, 0.05f, 2048.0f);

        // Beacon at (0, -5, -40) directly in front of camera looking along -Z.
        Matrix4f lookForward = new Matrix4f().lookAt(0, 0, 0, 0, 0, -1, 0, 1, 0);
        BeaconFrustum forwardFrustum = new BeaconFrustum();
        forwardFrustum.update(lookForward, proj);

        // Camera rotated 180 degrees looking along +Z (beacon is directly behind).
        Matrix4f lookAway = new Matrix4f().lookAt(0, 0, 0, 0, 0, 1, 0, 1, 0);
        BeaconFrustum awayFrustum = new BeaconFrustum();
        awayFrustum.update(lookAway, proj);

        // Camera looking straight down (sky aurora at +184 and halo at +325 are behind top plane).
        Matrix4f lookDown = new Matrix4f().lookAt(0, 0, 0, 0, -1, -0.01f, 0, 0, -1);
        BeaconFrustum downFrustum = new BeaconFrustum();
        downFrustum.update(lookDown, proj);

        Vec3 ahead = new Vec3(0, -5, -40);
        Mesh unculled = new Mesh();
        BeaconPowerRenderer.draw(unculled, BeaconFrustum.NONE, fx, b, ahead, UP, IDLE, 17, 1024, 1, 1);

        Mesh visible = new Mesh();
        BeaconPowerRenderer.draw(visible, forwardFrustum, fx, b, ahead, UP, IDLE, 17, 1024, 1, 1);
        assertTrue(visible.count > 0 && visible.count % 4 == 0);
        assertTrue(visible.count < unculled.count, "Forward view should cull overhead/behind rings & curtains");

        Mesh behind = new Mesh();
        BeaconPowerRenderer.draw(behind, awayFrustum, fx, b, new Vec3(0, -5, -240), UP, IDLE, 17, 1024, 1, 1);
        assertEquals(0, behind.count, "Beacon completely behind camera should emit zero vertices");

        BeaconEffects skyOnly = none();
        skyOnly.aurora = skyOnly.halo = true;
        skyOnly.nightOnly = false;
        Mesh skyDown = new Mesh();
        BeaconPowerRenderer.draw(skyDown, downFrustum, skyOnly, b, ahead, UP, IDLE, 17, 1024, 1, 1);
        assertEquals(0, skyDown.count, "Looking straight down should cull sky aurora and halo");
    }

    @Test void auroraBackToFrontVisitsEverySegmentExactlyOnce() {
        BeaconEffects fx = none();
        fx.aurora = true;
        fx.nightOnly = false;
        BeamEntry b = beam(10, BeaconOptics.OPEN, BLUE, false);

        // Inside inner aurora ring (horizDist = 19 < 118): 2 layers * 64 segs * 5 rows * 4 verts = 2560 verts.
        Mesh inside = new Mesh();
        BeaconPowerRenderer.draw(inside, BeaconFrustum.NONE, fx, b, BASE, UP, IDLE, 17, 1024, 1, 1);
        assertEquals(2 * 64 * 5 * 4, inside.count);

        // Outside outer aurora ring (horizDist = 200 > 160, distance < 256): same exact quad count.
        Mesh outside = new Mesh();
        BeaconPowerRenderer.draw(outside, BeaconFrustum.NONE, fx, b, new Vec3(200, -5, 0), UP, IDLE, 17, 1024, 1, 1);
        assertEquals(2 * 64 * 5 * 4, outside.count);
    }

    @Test void skyBridgeFrustumCullingAndOutwardWinding() {
        BeaconEffects fx = new BeaconEffects();
        BeamEntry a = new BeamEntry(new BlockPos(0, 64, -60), BLUE, List.of(), BeaconOptics.OPEN,
            1000, 10, 500, false, "", 0.5, 64, -59.5, 0, 1, 0);
        BeamEntry b = new BeamEntry(new BlockPos(50, 64, -60), RED, List.of(), BeaconOptics.OPEN,
            1000, 10, 500, false, "", 50.5, 64, -59.5, 0, 1, 0);
        List<BeamEntry> list = List.of(a, b);
        double[] dx = {0.5, 50.5}, dy = {0.0, 0.0}, dz = {-59.5, -59.5};
        double[] ux = {0.0, 0.0}, uy = {1.0, 1.0}, uz = {0.0, 0.0};
        double[] hDist = {60.0, 78.0}, elapsed = {IDLE, IDLE};
        float[] alpha = {1.0f, 1.0f};

        Matrix4f proj = new Matrix4f().perspective((float) Math.toRadians(70.0), 16.0f / 9.0f, 0.05f, 2048.0f);
        BeaconFrustum lookAtBridge = new BeaconFrustum();
        lookAtBridge.update(new Matrix4f().lookAt(0, 0, 0, 25, 110, -60, 0, 1, 0), proj);
        BeaconFrustum lookAway = new BeaconFrustum();
        lookAway.update(new Matrix4f().lookAt(0, 0, 0, 0, 0, 1, 0, 1, 0), proj);

        BeaconEffects[] perBeam = {fx, fx};
        assertEquals(0, BeaconLinkRenderer.prepareLinks(lookAway, perBeam, list, dx, dy, dz, ux, uy, uz, hDist, alpha, elapsed, 512.0f, 12.0));
        assertEquals(1, BeaconLinkRenderer.prepareLinks(lookAtBridge, perBeam, list, dx, dy, dz, ux, uy, uz, hDist, alpha, elapsed, 512.0f, 12.0));

        CountingVertexConsumer opaque = new CountingVertexConsumer();
        CountingVertexConsumer translucent = new CountingVertexConsumer();
        BeaconLinkRenderer.renderPreparedOpaque(opaque);
        BeaconLinkRenderer.renderPreparedTranslucent(translucent);
        assertTrue(opaque.vertices > 0 && opaque.vertices % 4 == 0);
        assertTrue(translucent.vertices > 0 && translucent.vertices % 4 == 0);
        assertEquals(opaque.vertices, translucent.vertices);
    }

    @Test void powerRendererSteadyStateZeroHeapAllocations() {
        BeaconEffects fx = new BeaconEffects();
        fx.nightOnly = false;
        BeamEntry b = beam(10, BeaconOptics.OPEN, BLUE, false);
        long[] acc = new long[1];
        BeaconEffectMesh.Sink sink = (x, y, z, argb, nx, ny, nz) -> acc[0] += argb;
        Matrix4f proj = new Matrix4f().perspective((float) Math.toRadians(70.0), 16.0f / 9.0f, 0.05f, 2048.0f);
        BeaconFrustum frustum = new BeaconFrustum();
        frustum.update(new Matrix4f().lookAt(0, 0, 0, 0, 0.2f, -1, 0, 1, 0), proj);
        Vec3 pos = new Vec3(0, -5, -35);

        // Warmup JIT and curve LUT.
        for (int i = 0; i < 50; i++) {
            BeaconPowerRenderer.draw(sink, frustum, fx, b, pos, UP, IDLE, 10.0 + i * 0.05, 512, 1.0, 1.0);
        }
        ThreadMXBean mx = (ThreadMXBean) ManagementFactory.getThreadMXBean();
        long tid = Thread.currentThread().getId();
        long before = mx.getThreadAllocatedBytes(tid);
        for (int i = 0; i < 50; i++) {
            BeaconPowerRenderer.draw(sink, frustum, fx, b, pos, UP, IDLE, 20.0 + i * 0.05, 512, 1.0, 1.0);
        }
        long allocated = mx.getThreadAllocatedBytes(tid) - before;
        assertEquals(0L, allocated, "Steady-state BeaconPowerRenderer.draw must allocate zero bytes on the heap");
    }

    @Test void perBeaconVisualStyleRoundTripValidationAndCustomColors() {
        BeaconEffects fx = new BeaconEffects();
        fx.shape = BeaconEffects.Shape.HEXAGON;
        fx.funnelColor = BeaconEffects.Tint.CUSTOM;
        fx.funnelRgb = 0xE855F5;
        fx.vortexColor = BeaconEffects.Tint.CUSTOM;
        fx.vortexRgb = 0x48FF91;
        fx.particles = 180;
        fx.cubes = 90;
        fx.auroraColor = BeaconEffects.AuroraColor.CUSTOM;
        fx.auroraRgb = 0xFF7B29;
        fx.nightOnly = false;
        fx.clouds = false;
        fx.bridges = false;

        BeaconVisualStyle style = fx.toStyle(true);
        CompoundTag tag = style.toTag();
        assertEquals(style, BeaconVisualStyle.fromTag(tag));
        assertEquals(BeaconVisualStyle.DEFAULT, BeaconVisualStyle.fromTag(new CompoundTag()));

        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY, ConnectionType.NEOFORGE);
        try {
            // Default style writes compact 1-byte marker.
            BeaconVisualStyle.encode(buf, BeaconVisualStyle.DEFAULT);
            assertEquals(1, buf.readableBytes());
            assertEquals(BeaconVisualStyle.DEFAULT, BeaconVisualStyle.decode(buf));

            // Full custom style + payloads round-trip cleanly.
            var open = new OpenBeaconStylePayload(new BlockPos(12, 70, -8), style);
            OpenBeaconStylePayload.STREAM_CODEC.encode(buf, open);
            assertEquals(open, OpenBeaconStylePayload.STREAM_CODEC.decode(buf));

            var update = new UpdateBeaconVisualStylePayload(style, true);
            UpdateBeaconVisualStylePayload.STREAM_CODEC.encode(buf, update);
            assertEquals(update, UpdateBeaconVisualStylePayload.STREAM_CODEC.decode(buf));

            var sync = new SyncBeaconBeamsPayload("minecraft:overworld", List.of(
                new BeamEntry(new BlockPos(1, 64, 2), BLUE, List.of(), BeaconOptics.OPEN,
                    50, 10, 120, false, "", 1.5, 64, 2.5, 0, 1, 0, style)
            ));
            SyncBeaconBeamsPayload.STREAM_CODEC.encode(buf, sync);
            assertEquals(sync, SyncBeaconBeamsPayload.STREAM_CODEC.decode(buf));
            assertEquals(0, buf.readableBytes());
        } finally {
            buf.release();
        }

        // Custom RGB tint renders the exact chosen RGB color on funnel rings.
        BeaconEffects funnelOnly = none();
        funnelOnly.funnel = true;
        funnelOnly.shape = BeaconEffects.Shape.SQUARE;
        funnelOnly.funnelColor = BeaconEffects.Tint.CUSTOM;
        funnelOnly.funnelRgb = 0xE855F5;
        Mesh funnelMesh = draw(funnelOnly, beam(4, BeaconOptics.OPEN, BLUE, false), IDLE, 0);
        assertEquals(Set.of(0xE855F5), funnelMesh.colors);

        // Custom aurora generates a multi-band harmonic gradient.
        BeaconEffects auroraOnly = none();
        auroraOnly.aurora = true;
        auroraOnly.nightOnly = false;
        auroraOnly.auroraColor = BeaconEffects.AuroraColor.CUSTOM;
        auroraOnly.auroraRgb = 0xFF7B29;
        Mesh auroraMesh = draw(auroraOnly, beam(8, BeaconOptics.OPEN, BLUE, false), IDLE, 0);
        assertTrue(auroraMesh.colors.size() >= 3);

        // Per-beacon bridges=false suppresses sky bridges for that beacon only.
        BeaconEffects allowed = new BeaconEffects();
        BeaconEffects blocked = BeaconEffects.fromStyle(style);
        BeamEntry a = beam(4, BeaconOptics.OPEN, BLUE, false);
        BeamEntry b = beam(4, BeaconOptics.OPEN, BLUE, false);
        assertEquals(15000.0, BeaconLinkRenderer.range(allowed, allowed, a, b));
        assertEquals(0.0, BeaconLinkRenderer.range(allowed, blocked, a, b));
    }

    @Test void warpRulesCostCurveXpLevelsAndNameSanitization() {
        // Exact vanilla Minecraft XP level thresholds.
        assertEquals(0, BeaconWarpRules.xpForLevel(0));
        assertEquals(7, BeaconWarpRules.xpForLevel(1));
        assertEquals(352, BeaconWarpRules.xpForLevel(16));
        assertEquals(394, BeaconWarpRules.xpForLevel(17));
        assertEquals(1395, BeaconWarpRules.xpForLevel(30));
        assertEquals(1507, BeaconWarpRules.xpForLevel(31));

        // Sub-linear strictly non-decreasing distance XP cost curve.
        int c0 = BeaconWarpRules.xpCostForDistance(0.0);
        int c50 = BeaconWarpRules.xpCostForDistance(50.0);
        int c200 = BeaconWarpRules.xpCostForDistance(200.0);
        int c1000 = BeaconWarpRules.xpCostForDistance(1000.0);
        int c5000 = BeaconWarpRules.xpCostForDistance(5000.0);
        int c15000 = BeaconWarpRules.xpCostForDistance(15000.0);
        assertEquals(5, c0);
        assertTrue(c0 < c50 && c50 < c200 && c200 < c1000 && c1000 < c5000 && c5000 < c15000);
        assertTrue(c1000 < 200 && c15000 < 1000);

        // Name sanitization & fallback display names.
        assertEquals("Sky Citadel", BeaconWarpRules.sanitizeName("  Sky Citadel\r\n"));
        assertEquals(BeaconWarpRules.MAX_NAME_LENGTH, BeaconWarpRules.sanitizeName("A".repeat(60)).length());
        assertEquals("Beacon (10, 64, -20)", BeaconWarpRules.displayName("   ", new BlockPos(10, 64, -20)));
        assertEquals("Home", BeaconWarpRules.displayName("Home", new BlockPos(10, 64, -20)));
    }

    @Test void bridgeRulesAndWarpPayloadsRoundTrip() {
        assertTrue(BeaconBridgeRules.isConnected(
            250.0,
            true, false, false, false, BeaconOptics.OPEN, RED, 100,
            true, false, false, false, BeaconOptics.OPEN, BLUE, 100
        ));
        assertFalse(BeaconBridgeRules.isConnected(
            250.0,
            true, true, false, false, BeaconOptics.OPEN, RED, 100,
            true, false, false, false, BeaconOptics.OPEN, BLUE, 100
        ));
        assertFalse(BeaconBridgeRules.isConnected(
            250.0,
            true, false, true, false, BeaconOptics.OPEN, BLUE, 100,
            true, false, true, false, BeaconOptics.OPEN, BLUE, 100
        ));
        assertFalse(BeaconBridgeRules.isConnected(
            1.5,
            true, false, false, false, BeaconOptics.OPEN, BLUE, 100,
            true, false, false, false, BeaconOptics.OPEN, BLUE, 100
        ));

        var targetsPayload = new BeaconWarpTargetsPayload(
            new BlockPos(0, 64, 0),
            "Main Hub",
            true,
            356,
            true,
            "",
            List.of(
                new BeaconWarpTargetsPayload.WarpTarget("minecraft:overworld", new BlockPos(120, 70, -40), "North Outpost", BLUE, 126, 25, true, false),
                new BeaconWarpTargetsPayload.WarpTarget("minecraft:the_nether", new BlockPos(-40, 48, 30), "Nether Cavern", RED, 0, 250, true, true)
            )
        );
        var renamePayload = new RenameBeaconPayload("Main Hub");
        var warpPayload = new WarpToBeaconPayload("minecraft:the_nether", new BlockPos(-40, 48, 30));
        var unlockPayload = new UnlockDimensionalRiftPayload();
        var surgePayload = new BeaconWarpSurgePayload(
            "minecraft:overworld",
            BeaconWarpSurgePayload.MODE_RIFT_DEPART,
            new BlockPos(0, 64, 0), new BlockPos(-40, 48, 30), 0xB35CFF,
            0.5, 64.0, 0.5, 0.0, 1.0, 0.0, 356.0,
            -39.5, 48.0, 30.5, 0.0, 1.0, 0.0, 72.0
        );

        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY, ConnectionType.NEOFORGE);
        try {
            BeaconWarpTargetsPayload.STREAM_CODEC.encode(buf, targetsPayload);
            assertEquals(targetsPayload, BeaconWarpTargetsPayload.STREAM_CODEC.decode(buf));

            RenameBeaconPayload.STREAM_CODEC.encode(buf, renamePayload);
            assertEquals(renamePayload, RenameBeaconPayload.STREAM_CODEC.decode(buf));

            WarpToBeaconPayload.STREAM_CODEC.encode(buf, warpPayload);
            assertEquals(warpPayload, WarpToBeaconPayload.STREAM_CODEC.decode(buf));

            UnlockDimensionalRiftPayload.STREAM_CODEC.encode(buf, unlockPayload);
            assertEquals(unlockPayload, UnlockDimensionalRiftPayload.STREAM_CODEC.decode(buf));

            BeaconWarpSurgePayload.STREAM_CODEC.encode(buf, surgePayload);
            assertEquals(surgePayload, BeaconWarpSurgePayload.STREAM_CODEC.decode(buf));
            assertEquals(0, buf.readableBytes());
        } finally {
            buf.release();
        }
    }

    @Test void perLevelFunnelColorsRoundTripAndRenderDistinctRings() {
        BeaconEffects fx = none();
        fx.funnel = true;
        fx.shape = BeaconEffects.Shape.SQUARE;
        fx.funnelPerLevelColors = true;
        int[] palette = {
            0xFF1111, 0xFF7711, 0xFFEE11, 0x55FF11, 0x11FF99,
            0x11EEFF, 0x2277FF, 0x7733FF, 0xDD33FF, 0xFF44AA
        };
        System.arraycopy(palette, 0, fx.funnelLevelRgb, 0, palette.length);

        BeaconVisualStyle style = fx.toStyle(true);
        assertTrue(style.funnelPerLevelColors());
        assertEquals(style, BeaconVisualStyle.fromTag(style.toTag()));

        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY, ConnectionType.NEOFORGE);
        try {
            BeaconVisualStyle.encode(buf, style);
            assertEquals(style, BeaconVisualStyle.decode(buf));
            assertEquals(0, buf.readableBytes());
        } finally {
            buf.release();
        }

        // Render a tier-10 funnel and verify every single level ring uses its own distinct color.
        Mesh mesh = draw(BeaconEffects.fromStyle(style), beam(10, BeaconOptics.OPEN, BLUE, false), IDLE, 0);
        assertEquals(10, mesh.colors.size());
        for (int rgb : palette) {
            assertTrue(mesh.colors.contains(rgb), "Missing funnel level color #" + Integer.toHexString(rgb));
        }
    }

    @Test void dimensionalRiftOpticsEndPortalAndRiftSurgesAreFiniteAndZeroAllocation() {
        // Cavern rift at 72 blocks: clips beam at 72, keeps all 10 funnel rings (<64) visible, hides sky effects (>72).
        BeaconOptics cavern = new BeaconOptics(0, 0, 0xffffff, 72);
        assertTrue(cavern.hasDimensionalRift() && cavern.riftReachable());
        assertEquals(72.0, cavern.clipBeam(IDLE));
        assertTrue(cavern.visibleAt(61.4));
        assertFalse(cavern.visibleAt(72.0));
        assertFalse(cavern.visibleAt(184.0));

        // Tinted glass below rift stops beam before it reaches the rift.
        BeaconOptics blockedByTint = new BeaconOptics(10, 10, 0xffffff, 72);
        assertFalse(blockedByTint.riftReachable());
        assertEquals(10.0, blockedByTint.clipBeam(IDLE));

        // Open-sky rift at buildLimit + 100 (= 356 above y=64): allows sky bridges, aurora, halo, and clips beam at 356.
        BeaconOptics skyRift = new BeaconOptics(0, 0, 0xffffff, 356);
        assertTrue(skyRift.riftReachable());
        assertTrue(skyRift.visibleAt(104.0) && skyRift.visibleAt(184.0) && skyRift.visibleAt(325.0));
        assertEquals(356.0, skyRift.clipBeam(IDLE));

        // Interdimensional XP cost and dimension display formatting.
        assertEquals(BeaconWarpRules.INTERDIMENSIONAL_XP_COST, BeaconWarpRules.xpCostForRiftWarp(true, 0.0));
        assertTrue(BeaconWarpRules.xpCostForRiftWarp(false, 200.0) > BeaconWarpRules.xpCostForDistance(200.0));
        assertEquals("Overworld", BeaconWarpRules.formatDimensionName("minecraft:overworld"));
        assertEquals("The Nether", BeaconWarpRules.formatDimensionName("minecraft:the_nether"));
        assertEquals("The End", BeaconWarpRules.formatDimensionName("minecraft:the_end"));
        assertEquals("Deep Sea", BeaconWarpRules.formatDimensionName("oceanworld:deep_sea"));

        // Verify End-Portal disc + translucent rift glow geometry for both cavern and open-sky rifts.
        for (int riftH : new int[] {72, 356}) {
            int[] portalVerts = new int[1];
            BeaconRiftRenderer.PortalSink pSink = (x, y, z) -> {
                if (!Float.isFinite(x + y + z)) fail("Nonfinite end-portal vertex");
                portalVerts[0]++;
            };
            Mesh glow = new Mesh();
            BeaconRiftRenderer.emitRiftGeometry(
                pSink, glow, BeaconFrustum.NONE,
                0.0, -4.0, -40.0, 0.0, 1.0, 0.0,
                riftH, 10, BLUE, 512.0f, 12.5, 42
            );
            assertEquals(64, portalVerts[0], "Expected 16 quads (8 down + 8 up) for End-Portal disc");
            assertTrue(glow.count > 0 && glow.count % 4 == 0, "Expected finite glow quads for rift");
        }

        // Frustum looking away culls rift geometry cleanly.
        Matrix4f proj = new Matrix4f().perspective((float) Math.toRadians(70.0), 16.0f / 9.0f, 0.05f, 2048.0f);
        BeaconFrustum lookAway = new BeaconFrustum();
        lookAway.update(new Matrix4f().lookAt(0, 0, 0, 0, 0, 1, 0, 1, 0), proj);
        int[] culledPortal = new int[1];
        Mesh culledGlow = new Mesh();
        BeaconRiftRenderer.emitRiftGeometry(
            (x, y, z) -> culledPortal[0]++, culledGlow, lookAway,
            0.0, -4.0, -120.0, 0.0, 1.0, 0.0,
            72, 10, BLUE, 512.0f, 12.5, 42
        );
        assertEquals(0, culledPortal[0]);
        assertEquals(0, culledGlow.count);

        // Dimensional Rift lightning modes (depart, arrive, both) produce finite quads.
        for (int mode : new int[] {
            BeaconWarpSurgePayload.MODE_RIFT_DEPART,
            BeaconWarpSurgePayload.MODE_RIFT_ARRIVE,
            BeaconWarpSurgePayload.MODE_RIFT_BOTH
        }) {
            Mesh surge = new Mesh();
            BeaconWarpBoltRenderer.emitSurgeGeometry(
                surge, BeaconFrustum.NONE, mode,
                -15.0, -4.0, -40.0, 0.0, 1.0, 0.0, 72.0,
                25.0, -4.0, -40.0, 0.0, 1.0, 0.0, 356.0,
                0xB35CFF, 512.0f, 0.25, 11
            );
            assertTrue(surge.count > 0 && surge.count % 4 == 0, "Expected finite quads for rift surge mode " + mode);
        }

        // Steady-state zero-allocation check for BeaconRiftRenderer.
        long[] acc = new long[1];
        BeaconRiftRenderer.PortalSink pNoop = (x, y, z) -> acc[0] += Float.floatToRawIntBits(x);
        BeaconEffectMesh.Sink gNoop = (x, y, z, argb, nx, ny, nz) -> acc[0] += argb;
        for (int i = 0; i < 40; i++) {
            BeaconRiftRenderer.emitRiftGeometry(pNoop, gNoop, BeaconFrustum.NONE, 0, -4, -40, 0, 1, 0, 72, 10, BLUE, 512.0f, 10.0 + i * 0.05, 42);
        }
        ThreadMXBean mx = (ThreadMXBean) ManagementFactory.getThreadMXBean();
        long tid = Thread.currentThread().getId();
        long allocBefore = mx.getThreadAllocatedBytes(tid);
        for (int i = 0; i < 40; i++) {
            BeaconRiftRenderer.emitRiftGeometry(pNoop, gNoop, BeaconFrustum.NONE, 0, -4, -40, 0, 1, 0, 72, 10, BLUE, 512.0f, 20.0 + i * 0.05, 42);
        }
        assertEquals(0L, mx.getThreadAllocatedBytes(tid) - allocBefore,
            "Steady-state BeaconRiftRenderer.emitRiftGeometry must allocate zero heap bytes");
    }

    @Test void unloadedGridHooksReturnNullInsteadOfPlotCoordinates() {
        BlockPos plotPos = new BlockPos(16777216, 64, 16777216);
        // Normal ground beacon (empty gridId) resolves directly to block center / unit +Y.
        assertEquals(new Vec3(16777216.5, 64.0, 16777216.5), BeaconHooks.resolveLiveBeaconWorldBase(null, plotPos, ""));
        assertEquals(new Vec3(0.0, 1.0, 0.0), BeaconHooks.resolveLiveBeaconUpVector(null, plotPos, ""));

        // Unloaded Sable grid (non-empty gridId with no live adapter hit) MUST return null
        // so BeaconRegionData preserves its persisted lastWorldX/Y/Z & lastUpX/Y/Z resting coordinates!
        assertNull(BeaconHooks.resolveLiveBeaconWorldBase(null, plotPos, "550e8400-e29b-41d4-a716-446655440000"));
        assertNull(BeaconHooks.resolveLiveBeaconUpVector(null, plotPos, "550e8400-e29b-41d4-a716-446655440000"));
    }

    @Test void warpLightningSurgeGeometryIsFiniteAcrossPhasesAndZeroAllocation() {
        double[] phases = {0.08, 0.30, 0.58, 1.25};
        for (double t : phases) {
            Mesh m = new Mesh();
            BeaconWarpBoltRenderer.emitSurgeGeometry(
                m, BeaconFrustum.NONE,
                -20.0, -4.0, -40.0, 0.0, 1.0, 0.0,
                40.0, 2.0, -40.0, 0.1, 0.99, 0.0,
                BLUE, 512.0f, t, 7
            );
            assertTrue(m.count > 0 && m.count % 4 == 0, "Expected finite quads at phase t=" + t);
        }

        // Out-of-window times emit zero geometry.
        Mesh before = new Mesh();
        BeaconWarpBoltRenderer.emitSurgeGeometry(
            before, BeaconFrustum.NONE, -20, -4, -40, 0, 1, 0, 40, 2, -40, 0, 1, 0, BLUE, 512.0f, -0.1, 7);
        assertEquals(0, before.count);
        Mesh after = new Mesh();
        BeaconWarpBoltRenderer.emitSurgeGeometry(
            after, BeaconFrustum.NONE, -20, -4, -40, 0, 1, 0, 40, 2, -40, 0, 1, 0, BLUE, 512.0f, 3.0, 7);
        assertEquals(0, after.count);

        // Frustum looking away culls the surge.
        Matrix4f proj = new Matrix4f().perspective((float) Math.toRadians(70.0), 16.0f / 9.0f, 0.05f, 2048.0f);
        BeaconFrustum lookAway = new BeaconFrustum();
        lookAway.update(new Matrix4f().lookAt(0, 0, 0, 0, 0, 1, 0, 1, 0), proj);
        Mesh culled = new Mesh();
        BeaconWarpBoltRenderer.emitSurgeGeometry(
            culled, lookAway, -20, -4, -120, 0, 1, 0, 40, 2, -120, 0, 1, 0, BLUE, 512.0f, 0.35, 7);
        assertEquals(0, culled.count, "Behind-camera warp lightning should be frustum-culled");

        // Zero steady-state heap allocations during lightning rendering.
        long[] acc = new long[1];
        BeaconEffectMesh.Sink sink = (x, y, z, argb, nx, ny, nz) -> acc[0] += argb;
        for (int i = 0; i < 40; i++) {
            BeaconWarpBoltRenderer.emitSurgeGeometry(
                sink, BeaconFrustum.NONE, -20, -4, -40, 0, 1, 0, 40, 2, -40, 0, 1, 0, BLUE, 512.0f, 0.1 + (i % 10) * 0.15, 7);
        }
        ThreadMXBean mx = (ThreadMXBean) ManagementFactory.getThreadMXBean();
        long tid = Thread.currentThread().getId();
        long allocBefore = mx.getThreadAllocatedBytes(tid);
        for (int i = 0; i < 40; i++) {
            BeaconWarpBoltRenderer.emitSurgeGeometry(
                sink, BeaconFrustum.NONE, -20, -4, -40, 0, 1, 0, 40, 2, -40, 0, 1, 0, BLUE, 512.0f, 0.1 + (i % 10) * 0.15, 7);
        }
        assertEquals(0L, mx.getThreadAllocatedBytes(tid) - allocBefore,
            "Steady-state BeaconWarpBoltRenderer.emitSurgeGeometry must allocate zero heap bytes");
    }

    private static final class CountingVertexConsumer implements VertexConsumer {
        int vertices;
        @Override public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float nx, float ny, float nz) {
            if (!Float.isFinite(x + y + z + nx + ny + nz)) fail("Nonfinite bridge vertex");
            vertices++;
        }
        @Override public VertexConsumer addVertex(float x, float y, float z) { vertices++; return this; }
        @Override public VertexConsumer setColor(int r, int g, int b, int a) { return this; }
        @Override public VertexConsumer setUv(float u, float v) { return this; }
        @Override public VertexConsumer setUv1(int u, int v) { return this; }
        @Override public VertexConsumer setUv2(int u, int v) { return this; }
        @Override public VertexConsumer setNormal(float nx, float ny, float nz) { return this; }
    }
}
