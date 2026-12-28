package com.murllo.beacon.client;

import com.murllo.beacon.BeaconVisualStyle;

/** Saved under "effects" in the existing client config, and instantiated per customized beacon. */
public final class BeaconEffects {
    public enum Shape {
        CIRCLE(0), TRIANGLE(3), SQUARE(4), PENTAGON(5), HEXAGON(6), OCTAGON(8);
        public final int sides;
        Shape(int sides) { this.sides = sides; }
    }

    public enum Tint { BEAM, WHITE, BLOCK, SPECTRUM, CUSTOM }
    public enum AuroraColor { DEFAULT, WHITE, BEAM, CUSTOM }

    public boolean nozzle = true, pressureRings = true, pyramidGlint = true;
    public boolean plates = true, containment = true, ignition = true, sparks = true;
    public Shape ignitionShape = Shape.SQUARE;
    public Tint ignitionColor = Tint.BEAM;
    public int ignitionRgb = BeaconVisualStyle.DEFAULT_IGNITION_RGB;

    public boolean funnel = true, rotate = true, resonance = true, contractions = true, funnelLongRange = true;
    public Shape shape = Shape.CIRCLE;
    public Tint funnelColor = Tint.BEAM;
    public int funnelRgb = BeaconVisualStyle.DEFAULT_FUNNEL_RGB;
    public boolean funnelPerLevelColors = false;
    public int[] funnelLevelRgb = defaultFunnelLevelRgb();

    public boolean vortex = true, spiral = true, vortexByLevel = true;
    public Tint vortexColor = Tint.BLOCK;
    public int vortexRgb = BeaconVisualStyle.DEFAULT_VORTEX_RGB;
    public int particles = 600;
    public double vortexSpeed = 1, particleSize = 1, curve = 0.4;

    public boolean debris = true, capture = true, tilt = true, debrisLongRange = true;
    public boolean countByLevel = true, radiusByLevel = true;
    public Tint debrisColor = Tint.BEAM;
    public int debrisRgb = BeaconVisualStyle.DEFAULT_DEBRIS_RGB;
    public int cubes = 200;
    public double radius = 22, cubeSize = 0.3, orbitSpeed = 0.55;

    public boolean skyWave = true, halo = true, aurora = true, nightOnly = true, scaleByLevel = true;
    public AuroraColor auroraColor = AuroraColor.DEFAULT;
    public int auroraRgb = BeaconVisualStyle.DEFAULT_AURORA_RGB;
    public double transparency = 0.5;
    public boolean clouds = true, bridges = true;
    public boolean throughBlocks = true;
    public boolean matchingLinks = false, useCombinedReach = false;

    public static BeaconEffects fromStyle(BeaconVisualStyle s) {
        BeaconEffects fx = new BeaconEffects();
        if (s == null || !s.customized()) {
            return fx;
        }
        BeaconVisualStyle v = s.validated();
        fx.nozzle = v.nozzle();
        fx.pressureRings = v.pressureRings();
        fx.pyramidGlint = v.pyramidGlint();
        fx.plates = v.plates();
        fx.containment = v.containment();
        fx.ignition = v.ignition();
        fx.sparks = v.sparks();
        fx.ignitionShape = Shape.values()[v.ignitionShape()];
        fx.ignitionColor = Tint.values()[v.ignitionColor()];
        fx.ignitionRgb = v.ignitionRgb();
        fx.funnel = v.funnel();
        fx.rotate = v.rotate();
        fx.resonance = v.resonance();
        fx.contractions = v.contractions();
        fx.funnelLongRange = v.funnelLongRange();
        fx.shape = Shape.values()[v.shape()];
        fx.funnelColor = Tint.values()[v.funnelColor()];
        fx.funnelRgb = v.funnelRgb();
        fx.funnelPerLevelColors = v.funnelPerLevelColors();
        fx.funnelLevelRgb = defaultFunnelLevelRgb();
        for (int i = 0; i < BeaconVisualStyle.FUNNEL_LEVEL_COUNT; i++) {
            fx.funnelLevelRgb[i] = v.funnelLevelRgb().get(i) & 0xFFFFFF;
        }
        fx.vortex = v.vortex();
        fx.spiral = v.spiral();
        fx.vortexByLevel = v.vortexByLevel();
        fx.vortexColor = Tint.values()[v.vortexColor()];
        fx.vortexRgb = v.vortexRgb();
        fx.particles = v.particles();
        fx.vortexSpeed = v.vortexSpeed();
        fx.particleSize = v.particleSize();
        fx.curve = v.curve();
        fx.debris = v.debris();
        fx.capture = v.capture();
        fx.tilt = v.tilt();
        fx.debrisLongRange = v.debrisLongRange();
        fx.countByLevel = v.countByLevel();
        fx.radiusByLevel = v.radiusByLevel();
        fx.debrisColor = Tint.values()[v.debrisColor()];
        fx.debrisRgb = v.debrisRgb();
        fx.cubes = v.cubes();
        fx.radius = v.radius();
        fx.cubeSize = v.cubeSize();
        fx.orbitSpeed = v.orbitSpeed();
        fx.skyWave = v.skyWave();
        fx.halo = v.halo();
        fx.aurora = v.aurora();
        fx.nightOnly = v.nightOnly();
        fx.scaleByLevel = v.scaleByLevel();
        fx.auroraColor = AuroraColor.values()[v.auroraColor()];
        fx.auroraRgb = v.auroraRgb();
        fx.transparency = v.transparency();
        fx.clouds = v.clouds();
        fx.bridges = v.bridges();
        fx.matchingLinks = v.matchingLinks();
        fx.useCombinedReach = v.useCombinedReach();
        fx.throughBlocks = v.throughBlocks();
        fx.validate();
        return fx;
    }

    public BeaconVisualStyle toStyle(boolean customized) {
        validate();
        if (!customized) {
            return BeaconVisualStyle.DEFAULT;
        }
        return new BeaconVisualStyle(
            true,
            this.nozzle, this.pressureRings, this.pyramidGlint, this.plates, this.containment,
            this.ignition, this.sparks, this.ignitionShape.ordinal(), this.ignitionColor.ordinal(), this.ignitionRgb,
            this.funnel, this.rotate, this.resonance, this.contractions, this.funnelLongRange,
            this.shape.ordinal(), this.funnelColor.ordinal(), this.funnelRgb,
            this.funnelPerLevelColors, BeaconVisualStyle.listFromArray(this.funnelLevelRgb),
            this.vortex, this.spiral, this.vortexByLevel, this.vortexColor.ordinal(), this.vortexRgb,
            this.particles, this.vortexSpeed, this.particleSize, this.curve,
            this.debris, this.capture, this.tilt, this.debrisLongRange, this.countByLevel, this.radiusByLevel,
            this.debrisColor.ordinal(), this.debrisRgb, this.cubes, this.radius, this.cubeSize, this.orbitSpeed,
            this.skyWave, this.halo, this.aurora, this.nightOnly, this.scaleByLevel,
            this.auroraColor.ordinal(), this.auroraRgb, this.transparency,
            this.clouds, this.bridges, this.matchingLinks, this.useCombinedReach, this.throughBlocks
        ).validated();
    }

    public BeaconEffects copy() {
        return fromStyle(toStyle(true));
    }

    void validate() {
        if (shape == null) shape = Shape.CIRCLE;
        if (ignitionShape == null) ignitionShape = Shape.SQUARE;
        if (funnelColor == null) funnelColor = Tint.BEAM;
        if (ignitionColor == null) ignitionColor = Tint.BEAM;
        if (debrisColor == null) debrisColor = Tint.BEAM;
        if (vortexColor == null) vortexColor = Tint.BLOCK;
        if (auroraColor == null) auroraColor = AuroraColor.DEFAULT;
        ignitionRgb &= 0xffffff;
        funnelRgb &= 0xffffff;
        if (funnelLevelRgb == null || funnelLevelRgb.length != BeaconVisualStyle.FUNNEL_LEVEL_COUNT) {
            int[] normalized = defaultFunnelLevelRgb();
            if (funnelLevelRgb != null) {
                System.arraycopy(funnelLevelRgb, 0, normalized, 0, Math.min(funnelLevelRgb.length, normalized.length));
            }
            funnelLevelRgb = normalized;
        }
        for (int i = 0; i < funnelLevelRgb.length; i++) {
            funnelLevelRgb[i] &= 0xffffff;
        }
        vortexRgb &= 0xffffff;
        debrisRgb &= 0xffffff;
        auroraRgb &= 0xffffff;
        particles = Math.clamp(particles, 10, 600);
        cubes = Math.clamp(cubes, 10, 200);
        vortexSpeed = limit(vortexSpeed, 0.2, 3, 1);
        particleSize = limit(particleSize, 0.25, 2, 1);
        curve = limit(curve, 0, 2, 0.4);
        radius = limit(radius, 2, 32, 22);
        cubeSize = limit(cubeSize, 0.05, 0.65, 0.3);
        orbitSpeed = limit(orbitSpeed, 0, 2, 0.55);
        transparency = limit(transparency, 0, 1, 0.5);
    }

    public static int[] defaultFunnelLevelRgb() {
        int[] arr = new int[BeaconVisualStyle.FUNNEL_LEVEL_COUNT];
        for (int i = 0; i < arr.length; i++) {
            arr[i] = BeaconVisualStyle.DEFAULT_FUNNEL_LEVEL_RGB.get(i) & 0xFFFFFF;
        }
        return arr;
    }

    private static double limit(double v, double lo, double hi, double fallback) {
        return Double.isFinite(v) ? Math.clamp(v, lo, hi) : fallback;
    }
}
