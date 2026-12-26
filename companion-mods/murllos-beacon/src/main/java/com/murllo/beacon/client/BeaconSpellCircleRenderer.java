package com.murllo.beacon.client;

import static com.murllo.beacon.client.BeaconEffectMesh.TAU;

/**
 * Zero-allocation procedural arcane spell-circle renderer for beacon funnels.
 *
 * <p>Each of the 10 beacon powers has its own distinct arcane motif (wings/chevrons for Jump,
 * crossed blades/spears for Strength, slipstream comets for Swiftness, clover leaves &amp;
 * 4-point sparkles for Luck, blooming Flower-of-Life lotus for Regeneration, interlocking
 * clockwork gears for Haste, fortified bastion shields for Resistance, All-Seeing Eye &amp;
 * lunar eclipse for Night Vision, radiant sunburst corona for Saturation, and telescoping
 * spatial reticle &amp; dimensional grasp apertures for Reach).
 *
 * <p>The player's chosen geometric {@link BeaconEffects.Shape} (Circle, Triangle, Square, Pentagon,
 * Hexagon, or Octagon) governs the outer seal frame, counter-rotated star frame, vertex satellite
 * nodes, and radial symmetry order. Even Level 1–2 rings form a complete, cohesive magic circle
 * (outer frame, binding circle, inner core, and primary effect sigil), then grow progressively
 * more intricate across Levels 1–10+ while degrading gracefully with camera distance LOD.
 */
final class BeaconSpellCircleRenderer {
    static final int EFFECT_JUMP = 0;
    static final int EFFECT_STRENGTH = 1;
    static final int EFFECT_SPEED = 2;
    static final int EFFECT_LUCK = 3;
    static final int EFFECT_REGENERATION = 4;
    static final int EFFECT_HASTE = 5;
    static final int EFFECT_RESISTANCE = 6;
    static final int EFFECT_NIGHT_VISION = 7;
    static final int EFFECT_SATURATION = 8;
    static final int EFFECT_REACH = 9;
    static final int EFFECT_COUNT = 10;

    private static final double[] POLY_X = new double[8];
    private static final double[] POLY_Z = new double[8];

    private BeaconSpellCircleRenderer() {
    }

    /** Computes screen-adaptive smooth curve subdivision so curved lines look seamless even zoomed in close. */
    private static int curveSegs(double arcRadius, double sweepRad, double dist, int minSegs, int maxSegs) {
        double effDist = Math.max(4.0, dist);
        double frac = Math.abs(sweepRad) / TAU;
        int fullCircle = (int) Math.ceil(28.0 + 72.0 * Math.sqrt(Math.max(0.05, arcRadius) / effDist));
        return Math.clamp((int) Math.ceil(fullCircle * frac), minSegs, maxSegs);
    }

    static int naturalSymmetry(int effectIndex) {
        return switch (effectIndex) {
            case EFFECT_JUMP -> 3;
            case EFFECT_STRENGTH -> 6;
            case EFFECT_SPEED -> 4;
            case EFFECT_LUCK -> 4;
            case EFFECT_REGENERATION -> 6;
            case EFFECT_HASTE -> 8;
            case EFFECT_RESISTANCE -> 6;
            case EFFECT_NIGHT_VISION -> 4;
            case EFFECT_SATURATION -> 8;
            case EFFECT_REACH -> 4;
            default -> 6;
        };
    }

    static void draw(BeaconEffectMesh g, double h, double r, int fixedSides, double phase,
                     int effectIndex, int levelIndex, int rgb, double opacity, double thickness,
                     double time, boolean rotate) {
        if (opacity < 0.005 || r < 0.05) return;
        if (!g.cylinderInFrustum(h - 1.0, h + 1.0, r * 1.18 + 1.0)) return;

        int level = Math.clamp(levelIndex, 0, 9);
        boolean isPolygon = fixedSides > 0;
        int sym = isPolygon ? fixedSides : naturalSymmetry(effectIndex);
        double dist = g.distance;
        int lod = dist < 96.0 ? 3 : dist < 210.0 ? 2 : dist < 400.0 ? 1 : 0;

        int outerSides = isPolygon ? fixedSides : BeaconPowerRenderer.circleSides(r, Math.max(dist, h * 0.5));
        int smoothSides = Math.clamp(BeaconPowerRenderer.circleSides(r * 0.85, Math.max(dist, h * 0.5)), 24, 96);
        int coreSmoothSides = Math.clamp(BeaconPowerRenderer.circleSides(r * 0.44, Math.max(dist, h * 0.5)), 20, 64);
        double counterSpin = rotate ? (time * -0.14) : 0.0;
        double fineW = thickness * 0.58;
        double medW = thickness * 0.76;

        // === LAYER 0 (Level 1+): Outer seal, companion rim, binding circle & inner core ===
        // Ensures even a Tier 1 beacon forms a complete, cohesive magic circle with no hollow void.
        g.loopStyled(h, r, outerSides, phase, rgb, opacity, thickness, true);
        double innerRimR = r * 0.89;
        g.loopStyled(h, innerRimR, outerSides, phase, rgb, opacity * 0.68, fineW, false);

        if (lod == 0) {
            if (isPolygon) {
                g.loopStyled(h, r * 0.92, fixedSides, phase + Math.PI / fixedSides, rgb, opacity * 0.52, fineW, false);
            } else {
                g.loopStyled(h, innerRimR, sym, phase + counterSpin, rgb, opacity * 0.52, fineW, false);
            }
            return;
        }

        // Binding circle (for polygons) or inscribed sacred polygon (for Circle) + inner containment circle from Level 1.
        if (isPolygon) {
            double tangentR = r * Math.max(0.56, Math.cos(Math.PI / fixedSides));
            g.loopStyled(h, tangentR, smoothSides, phase, rgb, opacity * 0.62, fineW, false);
        } else {
            g.loopStyled(h, innerRimR, sym, phase + counterSpin, rgb, opacity * 0.74, medW, lod >= 2);
        }
        double innerCoreR = r * 0.44;
        g.loopStyled(h, innerCoreR, coreSmoothSides, phase + counterSpin * 1.2, rgb, opacity * 0.66, fineW, false);

        // === LAYER 1 (Level 2+): Counter-rotated twin star frame + Arcane Rune Band ===
        if (level >= 1) {
            if (isPolygon) {
                // Counter-rotated twin polygon creates a 2*sym star seal (hexagram, octagram, decagram, dodecagram, 16-star).
                double twinPhase = phase + Math.PI / fixedSides + counterSpin * 0.45;
                g.loopStyled(h, r * 0.93, fixedSides, twinPhase, rgb, opacity * 0.78, medW, lod >= 2);
            } else {
                g.loopStyled(h, innerRimR, sym, phase + counterSpin + Math.PI / sym, rgb, opacity * 0.66, fineW, false);
            }
            if (lod >= 2) {
                drawRuneBand(g, h, r, innerRimR, sym, fixedSides, phase, level, rgb, opacity * 0.74, fineW * 0.85, effectIndex);
            }
        }

        // === LAYER 2 (Level 3+, LOD >= 2): Vertex satellite sigil nodes ===
        if (level >= 2 && lod >= 2) {
            drawVertexNodes(g, h, r, sym, isPolygon ? fixedSides : Math.min(sym, 6), phase,
                level, rgb, opacity * 0.82, fineW, time, rotate, lod);
        }

        // === LAYER 3 (Level 4+, LOD >= 2): Sacred-geometry star-chord lattice & mid ring ===
        if (level >= 3 && lod >= 2) {
            drawStarLattice(g, h, r, sym, phase + counterSpin * 0.6, smoothSides, rgb, opacity * 0.62, fineW);
        }

        // === LAYER 4 (Level 6+, LOD >= 2): Inner mandala inscribed polygon & ley-line spokes ===
        if (level >= 5 && lod >= 2) {
            double corePhase = phase + counterSpin * 1.5;
            g.loopStyled(h, innerCoreR * 0.84, sym, corePhase + Math.PI / sym, rgb, opacity * 0.72, fineW, false);
            double spokeOuter = r * 0.62;
            for (int k = 0; k < sym; k++) {
                double a = phase + k * (TAU / sym);
                double ca = Math.cos(a), sa = Math.sin(a);
                g.segment(h, ca * innerCoreR, sa * innerCoreR, ca * spokeOuter, sa * spokeOuter,
                    rgb, opacity * 0.58, fineW * 0.85, false);
            }
        }

        // === LAYER 5 (Level 7+, LOD >= 3): Broken outer celestial halo brackets ===
        if (level >= 6 && lod >= 3) {
            double haloR = r * 1.075;
            double arcSweep = (TAU / sym) * 0.52;
            int arcSegs = curveSegs(haloR, arcSweep, Math.max(dist, h * 0.5), 8, 24);
            for (int k = 0; k < sym; k++) {
                double a0 = phase + k * (TAU / sym) + (TAU / sym) * 0.24;
                g.arcStyled(h, haloR, arcSegs, a0, arcSweep, rgb, opacity * 0.68, fineW, false);
            }
        }

        // === LAYER 6 (Level 9+, LOD >= 3): Grand Archmage inner star seal & outer crest ticks ===
        if (level >= 8 && lod >= 3) {
            double archCoreR = r * 0.28;
            double archPhase = phase - counterSpin * 1.8;
            int archSides = curveSegs(archCoreR, TAU, Math.max(dist, h * 0.5), 20, 48);
            g.loopStyled(h, archCoreR, archSides, archPhase, rgb, opacity * 0.78, medW, false);
            g.loopStyled(h, archCoreR * 0.92, sym, archPhase, rgb, opacity * 0.68, fineW, false);
            if (level >= 9) {
                // Full Level-10 Archmage outer filigree ring & radial crown rays
                double crownR0 = r * 1.02;
                double crownR1 = r * 1.13;
                for (int k = 0; k < sym; k++) {
                    double a = phase + (k + 0.5) * (TAU / sym);
                    double ca = Math.cos(a), sa = Math.sin(a);
                    g.segment(h, ca * crownR0, sa * crownR0, ca * crownR1, sa * crownR1,
                        rgb, opacity * 0.74, fineW, false);
                }
            }
        }

        // === EFFECT-SPECIFIC ARCANE MOTIFS (Stage 0 @ L1, Stage 1 @ L2–4, Stage 2 @ L5+) ===
        int effectStage = level >= 4 ? 2 : level >= 1 ? 1 : 0;
        if (lod == 1 && effectStage > 1) effectStage = 1;
        switch (effectIndex) {
            case EFFECT_JUMP -> drawJumpMotif(g, h, r, sym, phase, effectStage, rgb, opacity, medW, fineW, lod);
            case EFFECT_STRENGTH -> drawStrengthMotif(g, h, r, sym, phase, effectStage, rgb, opacity, medW, fineW, lod);
            case EFFECT_SPEED -> drawSpeedMotif(g, h, r, sym, phase, effectStage, rgb, opacity, medW, fineW, time, rotate, lod);
            case EFFECT_LUCK -> drawLuckMotif(g, h, r, sym, phase, effectStage, rgb, opacity, medW, fineW, lod);
            case EFFECT_REGENERATION -> drawRegenMotif(g, h, r, sym, phase, effectStage, rgb, opacity, medW, fineW, lod);
            case EFFECT_HASTE -> drawHasteMotif(g, h, r, sym, phase, effectStage, rgb, opacity, medW, fineW, time, rotate, lod);
            case EFFECT_RESISTANCE -> drawResistanceMotif(g, h, r, sym, phase, effectStage, rgb, opacity, medW, fineW, lod);
            case EFFECT_NIGHT_VISION -> drawNightVisionMotif(g, h, r, sym, phase, effectStage, rgb, opacity, medW, fineW, lod);
            case EFFECT_SATURATION -> drawSaturationMotif(g, h, r, sym, phase, effectStage, rgb, opacity, medW, fineW, lod);
            case EFFECT_REACH -> drawReachMotif(g, h, r, sym, phase, effectStage, rgb, opacity, medW, fineW, time, rotate, lod);
            default -> drawGenericMotif(g, h, r, sym, phase, effectStage, rgb, opacity, medW, fineW);
        }
    }

    /** Draws crisp geometric rune glyphs along the annular band between inner and outer frames. */
    private static void drawRuneBand(BeaconEffectMesh g, double h, double outerR, double innerR,
                                     int sym, int fixedSides, double phase, int level,
                                     int rgb, double opacity, double w, int effectSeed) {
        int mult = level >= 7 ? 4 : level >= 4 ? 3 : 2;
        int ticks = Math.min(32, sym * mult);
        double step = TAU / ticks;
        double bandScale = fixedSides > 0 ? Math.max(0.70, Math.cos(Math.PI / fixedSides)) : 1.0;
        double r0 = innerR * bandScale * 0.99;
        double r1 = outerR * bandScale * 0.985;
        double rMid = 0.5 * (r0 + r1);
        double halfSpan = (r1 - r0) * 0.42;

        for (int i = 0; i < ticks; i++) {
            double a = phase + (i + 0.5) * step;
            double ca = Math.cos(a), sa = Math.sin(a);
            double tx = -sa, tz = ca;
            int glyph = Math.floorMod(i + effectSeed * 3, 4);
            g.segment(h, ca * r0, sa * r0, ca * r1, sa * r1, rgb, opacity, w, false);
            if (glyph == 0) {
                g.segment(h, ca * rMid - tx * halfSpan, sa * rMid - tz * halfSpan,
                    ca * rMid + tx * halfSpan, sa * rMid + tz * halfSpan, rgb, opacity * 0.85, w * 0.85, false);
            } else if (glyph == 1) {
                g.segment(h, ca * rMid, sa * rMid,
                    ca * r1 + tx * halfSpan, sa * r1 + tz * halfSpan, rgb, opacity * 0.85, w * 0.85, false);
            } else if (glyph == 2 && level >= 4) {
                g.segment(h, ca * r0 - tx * halfSpan * 0.8, sa * r0 - tz * halfSpan * 0.8,
                    ca * r1 + tx * halfSpan * 0.8, sa * r1 + tz * halfSpan * 0.8, rgb, opacity * 0.8, w * 0.8, false);
            }
        }
    }

    /** Draws mini satellite spell circles at every vertex, adding nested sub-polygons at Level 8+. */
    private static void drawVertexNodes(BeaconEffectMesh g, double h, double r, int sym, int innerPolySides,
                                        double phase, int level, int rgb, double opacity, double w,
                                        double time, boolean rotate, int lod) {
        double nodeR = Math.min(r * 0.095, (TAU / sym) * r * 0.18);
        int nodeSides = curveSegs(nodeR, TAU, Math.max(g.distance, h * 0.5), lod >= 3 ? 18 : 12, 32);
        double spin = rotate ? time * 0.42 : 0.0;
        for (int k = 0; k < sym; k++) {
            double a = phase + k * (TAU / sym);
            double ox = Math.cos(a) * r;
            double oz = Math.sin(a) * r;
            g.subLoop(h, ox, oz, nodeR, nodeSides, a, rgb, opacity, w, false);
            if (level >= 7 && lod >= 3) {
                g.subLoop(h, ox, oz, nodeR * 0.68, innerPolySides, a - spin, rgb, opacity * 0.82, w * 0.8, false);
            }
        }
    }

    /** Draws sacred-geometry polygram chords connecting vertices across the inner seal. */
    private static void drawStarLattice(BeaconEffectMesh g, double h, double r, int sym, double phase,
                                        int smoothSides, int rgb, double opacity, double w) {
        double innerR = r * 0.62;
        g.loopStyled(h, innerR, smoothSides, phase, rgb, opacity * 0.85, w, false);
        double chordR = r * 0.84;
        if (sym >= 5) {
            int skip = sym >= 7 ? 3 : 2;
            for (int k = 0; k < sym; k++) {
                double a0 = phase + k * (TAU / sym);
                double a1 = phase + ((k + skip) % sym) * (TAU / sym);
                g.segment(h, Math.cos(a0) * chordR, Math.sin(a0) * chordR,
                    Math.cos(a1) * chordR, Math.sin(a1) * chordR, rgb, opacity * 0.78, w, false);
            }
        } else {
            for (int k = 0; k < sym; k++) {
                double a0 = phase + k * (TAU / sym);
                double a1 = phase + (k + 0.5) * (TAU / sym);
                double a2 = phase + (k + 1.5) * (TAU / sym);
                g.segment(h, Math.cos(a0) * chordR, Math.sin(a0) * chordR,
                    Math.cos(a1) * innerR, Math.sin(a1) * innerR, rgb, opacity * 0.72, w, false);
                g.segment(h, Math.cos(a0) * chordR, Math.sin(a0) * chordR,
                    Math.cos(a2) * innerR, Math.sin(a2) * innerR, rgb, opacity * 0.72, w, false);
            }
        }
    }

    // -------------------------------------------------------------------------
    // 9 Distinct Effect Arcane Motifs (symmetry-scaled so Circle..Octagon stay crisp)
    // -------------------------------------------------------------------------

    /** 0: Jump Boost — Ascending winged chevrons & swept wind-crest arcs. */
    private static void drawJumpMotif(BeaconEffectMesh g, double h, double r, int sym, double phase,
                                      int stage, int rgb, double opacity, double medW, double fineW, int lod) {
        double spread = Math.min(0.32, (Math.PI / sym) * 0.62);
        double wingR = Math.min(r * 0.24, (TAU / sym) * r * 0.34);
        int wingSegs = curveSegs(wingR, 2.70, Math.max(g.distance, h * 0.5), 10, 24);
        for (int k = 0; k < sym; k++) {
            double a = phase + k * (TAU / sym);
            drawChevron(g, h, r * 0.64, r * 0.96, a, spread, rgb, opacity * 0.9, medW, lod >= 2);
            if (stage >= 1) {
                drawChevron(g, h, r * 0.46, r * 0.74, a, spread * 0.85, rgb, opacity * 0.78, fineW, false);
                double ox = Math.cos(a) * (r * 0.72);
                double oz = Math.sin(a) * (r * 0.72);
                g.subArc(h, ox, oz, wingR, wingSegs, a - 1.35, 2.70, rgb, opacity * 0.72, fineW, false);
            }
            if (stage >= 2) {
                drawChevron(g, h, r * 0.92, r * 1.14, a, spread * 0.7, rgb, opacity * 0.85, medW, false);
            }
        }
    }

    /** 1: Strength — Piercing martial spearheads, jagged star-teeth & crossed blade guards. */
    private static void drawStrengthMotif(BeaconEffectMesh g, double h, double r, int sym, double phase,
                                          int stage, int rgb, double opacity, double medW, double fineW, int lod) {
        double barbSpread = Math.min(0.24, (Math.PI / sym) * 0.40);
        double shoulderW = Math.min(r * 0.085, (TAU / sym) * r * 0.14);
        for (int k = 0; k < sym; k++) {
            double a = phase + k * (TAU / sym);
            double ca = Math.cos(a), sa = Math.sin(a);
            double tx = -sa, tz = ca;
            double tipR = stage >= 2 ? r * 1.15 : r * 1.06;
            double baseR = r * 0.46;
            double shoulderR = r * 0.80;
            g.segment(h, ca * baseR, sa * baseR, ca * tipR, sa * tipR, rgb, opacity * 0.92, medW, lod >= 2);
            double sxL = ca * shoulderR - tx * shoulderW, szL = sa * shoulderR - tz * shoulderW;
            double sxR = ca * shoulderR + tx * shoulderW, szR = sa * shoulderR + tz * shoulderW;
            g.segment(h, sxL, szL, ca * tipR, sa * tipR, rgb, opacity * 0.88, fineW, false);
            g.segment(h, sxR, szR, ca * tipR, sa * tipR, rgb, opacity * 0.88, fineW, false);

            if (stage >= 1) {
                double midA = a + Math.PI / sym;
                double mx = Math.cos(midA) * (r * 0.62), mz = Math.sin(midA) * (r * 0.62);
                g.segment(h, ca * (r * 0.90), sa * (r * 0.90), mx, mz, rgb, opacity * 0.72, fineW, false);
                double prevMidA = a - Math.PI / sym;
                double pmx = Math.cos(prevMidA) * (r * 0.62), pmz = Math.sin(prevMidA) * (r * 0.62);
                g.segment(h, ca * (r * 0.90), sa * (r * 0.90), pmx, pmz, rgb, opacity * 0.72, fineW, false);
            }
            if (stage >= 2) {
                double guardR = r * 0.68;
                double guardHalf = Math.min(r * 0.14, (TAU / sym) * r * 0.22);
                g.segment(h, ca * guardR - tx * guardHalf, sa * guardR - tz * guardHalf,
                    ca * guardR + tx * guardHalf, sa * guardR + tz * guardHalf, rgb, opacity * 0.84, medW, false);
                drawChevron(g, h, r * 0.94, r * 1.09, a + barbSpread, 0.08, rgb, opacity * 0.68, fineW, false);
                drawChevron(g, h, r * 0.94, r * 1.09, a - barbSpread, 0.08, rgb, opacity * 0.68, fineW, false);
            }
        }
    }

    /** 2: Swiftness — Kinetic slipstream arcs, racing arrowheads & spinning turbine vanes. */
    private static void drawSpeedMotif(BeaconEffectMesh g, double h, double r, int sym, double phase,
                                       int stage, int rgb, double opacity, double medW, double fineW,
                                       double time, boolean rotate, int lod) {
        double rushPhase = phase + (rotate ? time * 0.55 : 0.0);
        double trackR = r * 0.76;
        double sweep = (TAU / sym) * 0.62;
        int arcSegs = curveSegs(trackR, sweep, Math.max(g.distance, h * 0.5), 10, 28);
        double wingBack = Math.min(r * 0.12, (TAU / sym) * r * 0.18);
        double wingOut = Math.min(r * 0.075, wingBack * 0.65);

        for (int k = 0; k < sym; k++) {
            double a0 = rushPhase + k * (TAU / sym);
            double aHead = a0 + sweep;
            g.arcStyled(h, trackR, arcSegs, a0, sweep, rgb, opacity * 0.88, medW, lod >= 2);
            double hx = Math.cos(aHead) * trackR, hz = Math.sin(aHead) * trackR;
            double radX = Math.cos(aHead), radZ = Math.sin(aHead);
            double tanX = -radZ, tanZ = radX;
            g.segment(h, hx, hz, hx - tanX * wingBack + radX * wingOut, hz - tanZ * wingBack + radZ * wingOut,
                rgb, opacity * 0.92, medW, false);
            g.segment(h, hx, hz, hx - tanX * wingBack - radX * wingOut, hz - tanZ * wingBack - radZ * wingOut,
                rgb, opacity * 0.92, medW, false);

            if (stage >= 1) {
                g.arcStyled(h, r * 0.64, arcSegs, a0 + sweep * 0.18, sweep * 0.72, rgb, opacity * 0.70, fineW, false);
                double vEnd = a0 + Math.min(0.55, TAU / sym * 0.45);
                g.segment(h, Math.cos(a0) * (r * 0.44), Math.sin(a0) * (r * 0.44),
                    Math.cos(vEnd) * (r * 0.88), Math.sin(vEnd) * (r * 0.88), rgb, opacity * 0.68, fineW, false);
            }
            if (stage >= 2) {
                double wakeStart = phase - (rotate ? time * 0.35 : 0.0) + k * (TAU / sym);
                g.arcStyled(h, r * 1.04, arcSegs, wakeStart, sweep * 0.82, rgb, opacity * 0.78, fineW, false);
            }
        }
    }

    /**
     * 3: Luck — Closed quatrefoil/clover heart-petals anchored to the inner core ring
     * with crisp 4-point sparkle stars and fortune diamond lozenges (scales cleanly from 3..8 sides).
     */
    private static void drawLuckMotif(BeaconEffectMesh g, double h, double r, int sym, double phase,
                                      int stage, int rgb, double opacity, double medW, double fineW, int lod) {
        double sectorArc = (TAU / sym) * (r * 0.68);
        double lobeR = Math.min(r * 0.135, sectorArc * 0.25);
        int lobeSegs = curveSegs(lobeR, TAU, Math.max(g.distance, h * 0.5), lod >= 3 ? 18 : 12, 32);
        double lobeDist = r * 0.71;
        double lobeOff = lobeR * 0.78;
        double stemInner = r * 0.44;
        double stemBase = lobeDist - lobeR * 0.95;
        double starArm = Math.min(r * 0.115, sectorArc * 0.24);

        for (int k = 0; k < sym; k++) {
            double a = phase + k * (TAU / sym);
            double ca = Math.cos(a), sa = Math.sin(a);
            double tx = -sa, tz = ca;
            // Stem anchoring each clover leaf cleanly to the inner core ring
            g.segment(h, ca * stemInner, sa * stemInner, ca * stemBase, sa * stemBase, rgb, opacity * 0.78, fineW, false);
            // Closed heart-shaped twin clover lobes meeting cleanly at the stem junction
            double c1x = ca * lobeDist + tx * lobeOff, c1z = sa * lobeDist + tz * lobeOff;
            double c2x = ca * lobeDist - tx * lobeOff, c2z = sa * lobeDist - tz * lobeOff;
            g.subLoop(h, c1x, c1z, lobeR, lobeSegs, a, rgb, opacity * 0.86, medW, lod >= 2);
            g.subLoop(h, c2x, c2z, lobeR, lobeSegs, a, rgb, opacity * 0.86, medW, lod >= 2);

            // Crisp 4-point sparkle star nestled cleanly between every pair of clover leaves (even at Stage 0!)
            double midA = a + Math.PI / sym;
            double sx = Math.cos(midA) * (r * 0.68);
            double sz = Math.sin(midA) * (r * 0.68);
            drawSparkleStar(g, h, sx, sz, starArm, midA, rgb, opacity * 0.90, fineW);

            if (stage >= 1) {
                // Fortune diamond lozenge framing the inner mid-sector + radial lucky glint
                double dmX = Math.cos(midA) * (r * 0.50);
                double dmZ = Math.sin(midA) * (r * 0.50);
                g.subLoop(h, dmX, dmZ, starArm * 0.55, 4, midA, rgb, opacity * 0.76, fineW, false);
            }
            if (stage >= 2) {
                // Outer constellation diamonds + inner ring of secondary sparkle stars
                double ox = Math.cos(midA) * (r * 1.03);
                double oz = Math.sin(midA) * (r * 1.03);
                g.subLoop(h, ox, oz, Math.min(r * 0.085, sectorArc * 0.18), 4, midA, rgb, opacity * 0.84, fineW, false);
                drawSparkleStar(g, h, ca * (r * 0.34), sa * (r * 0.34), starArm * 0.72, a, rgb, opacity * 0.74, fineW);
            }
        }
    }

    /** 4: Regeneration — Blooming Flower-of-Life lotus petals & concentric vitality rosette. */
    private static void drawRegenMotif(BeaconEffectMesh g, double h, double r, int sym, double phase,
                                       int stage, int rgb, double opacity, double medW, double fineW, int lod) {
        double effDist = Math.max(g.distance, h * 0.5);
        double petalR = sym >= 8 ? r * 0.38 : r * 0.44;
        double petalCenterR = r * 0.44;
        int petalSegs = curveSegs(petalR, 2.70, effDist, lod >= 3 ? 16 : 12, 36);
        int midSegs = curveSegs(sym >= 8 ? r * 0.27 : r * 0.32, 2.50, effDist, 12, 28);
        double outerR = Math.min(r * 0.24, (TAU / sym) * r * 0.36);
        int outerSegs = curveSegs(outerR, 2.30, effDist, 10, 24);

        for (int k = 0; k < sym; k++) {
            double a = phase + k * (TAU / sym);
            double ox = Math.cos(a) * petalCenterR;
            double oz = Math.sin(a) * petalCenterR;
            g.subArc(h, ox, oz, petalR, petalSegs, a - 1.35, 2.70, rgb, opacity * 0.86, medW, lod >= 2);

            if (stage >= 1) {
                double a2 = a + Math.PI / sym;
                double ox2 = Math.cos(a2) * (r * 0.56);
                double oz2 = Math.sin(a2) * (r * 0.56);
                g.subArc(h, ox2, oz2, sym >= 8 ? r * 0.27 : r * 0.32, midSegs, a2 - 1.25, 2.50,
                    rgb, opacity * 0.72, fineW, false);
            }
            if (stage >= 2) {
                double ox3 = Math.cos(a) * (r * 0.86);
                double oz3 = Math.sin(a) * (r * 0.86);
                g.subArc(h, ox3, oz3, outerR, outerSegs, a - 1.15, 2.30, rgb, opacity * 0.80, fineW, false);
            }
        }
    }

    /** 5: Haste — Interlocking clockwork gear teeth, escapement spokes & planetary vertex cogs. */
    private static void drawHasteMotif(BeaconEffectMesh g, double h, double r, int sym, double phase,
                                       int stage, int rgb, double opacity, double medW, double fineW,
                                       double time, boolean rotate, int lod) {
        double gearPhase = phase + (rotate ? time * 0.32 : 0.0);
        int teeth = Math.max(8, Math.min(24, sym * (stage >= 1 ? 2 : 1)));
        double toothStep = TAU / teeth;
        double rootR = r * 0.77;
        double tipR = r * 0.86;

        for (int i = 0; i < teeth; i++) {
            double a0 = gearPhase + i * toothStep;
            double a1 = a0 + toothStep * 0.42;
            double a2 = a0 + toothStep * 0.58;
            double a3 = a0 + toothStep;
            double c0 = Math.cos(a0), s0 = Math.sin(a0);
            double c1 = Math.cos(a1), s1 = Math.sin(a1);
            double c2 = Math.cos(a2), s2 = Math.sin(a2);
            double c3 = Math.cos(a3), s3 = Math.sin(a3);
            g.segment(h, c0 * rootR, s0 * rootR, c0 * tipR, s0 * tipR, rgb, opacity * 0.85, fineW, false);
            g.segment(h, c0 * tipR, s0 * tipR, c1 * tipR, s1 * tipR, rgb, opacity * 0.90, medW, lod >= 2);
            g.segment(h, c1 * tipR, s1 * tipR, c2 * rootR, s2 * rootR, rgb, opacity * 0.85, fineW, false);
            g.segment(h, c2 * rootR, s2 * rootR, c3 * rootR, s3 * rootR, rgb, opacity * 0.72, fineW, false);
        }

        if (stage >= 1) {
            double innerSpin = phase - (rotate ? time * 0.48 : 0.0);
            double spokeInner = r * 0.44;
            for (int k = 0; k < sym; k++) {
                double a = innerSpin + k * (TAU / sym);
                double ca = Math.cos(a), sa = Math.sin(a);
                g.segment(h, ca * spokeInner, sa * spokeInner, ca * rootR, sa * rootR, rgb, opacity * 0.72, fineW, false);
            }
        }
        if (stage >= 2 && lod >= 2) {
            double cogSpin = rotate ? -time * 0.85 : 0.0;
            double cogR = Math.min(r * 0.10, (TAU / sym) * r * 0.18);
            for (int k = 0; k < sym; k++) {
                double a = phase + (k + 0.5) * (TAU / sym);
                double ox = Math.cos(a) * (r * 0.99);
                double oz = Math.sin(a) * (r * 0.99);
                g.subLoop(h, ox, oz, cogR, 6, cogSpin + a, rgb, opacity * 0.82, fineW, false);
                g.subLoop(h, ox, oz, cogR * 0.55, 6, cogSpin + a + Math.PI / 6.0, rgb, opacity * 0.72, fineW * 0.85, false);
            }
        }
    }

    /** 6: Resistance — Heavy aegis battlements, kite-shield buttresses & braced citadel truss. */
    private static void drawResistanceMotif(BeaconEffectMesh g, double h, double r, int sym, double phase,
                                            int stage, int rgb, double opacity, double medW, double fineW, int lod) {
        double wallInner = r * 0.75;
        double wallOuter = r * 0.95;
        double halfSector = Math.PI / sym;
        for (int k = 0; k < sym; k++) {
            double a = phase + k * (TAU / sym);
            double aL = a - halfSector * 0.36;
            double aR = a + halfSector * 0.36;
            double tipR = stage >= 2 ? r * 1.12 : r * 1.04;
            double ax = Math.cos(a) * tipR, az = Math.sin(a) * tipR;
            double lx = Math.cos(aL) * wallOuter, lz = Math.sin(aL) * wallOuter;
            double rx = Math.cos(aR) * wallOuter, rz = Math.sin(aR) * wallOuter;
            double blx = Math.cos(aL) * wallInner, blz = Math.sin(aL) * wallInner;
            double brx = Math.cos(aR) * wallInner, brz = Math.sin(aR) * wallInner;
            g.segment(h, blx, blz, lx, lz, rgb, opacity * 0.88, medW, false);
            g.segment(h, lx, lz, ax, az, rgb, opacity * 0.92, medW, lod >= 2);
            g.segment(h, ax, az, rx, rz, rgb, opacity * 0.92, medW, lod >= 2);
            g.segment(h, rx, rz, brx, brz, rgb, opacity * 0.88, medW, false);
            g.segment(h, blx, blz, brx, brz, rgb, opacity * 0.78, fineW, false);

            if (stage >= 1) {
                g.segment(h, blx, blz, rx, rz, rgb, opacity * 0.62, fineW, false);
                g.segment(h, brx, brz, lx, lz, rgb, opacity * 0.62, fineW, false);
            }
            if (stage >= 2) {
                double midA = a + halfSector;
                double mL = midA - halfSector * 0.25;
                double mR = midA + halfSector * 0.25;
                g.segment(h, Math.cos(mL) * (r * 0.58), Math.sin(mL) * (r * 0.58),
                    Math.cos(mR) * (r * 0.58), Math.sin(mR) * (r * 0.58), rgb, opacity * 0.80, medW, false);
                g.segment(h, Math.cos(mL) * (r * 0.58), Math.sin(mL) * (r * 0.58),
                    Math.cos(midA) * (r * 0.76), Math.sin(midA) * (r * 0.76), rgb, opacity * 0.76, fineW, false);
                g.segment(h, Math.cos(mR) * (r * 0.58), Math.sin(mR) * (r * 0.58),
                    Math.cos(midA) * (r * 0.76), Math.sin(midA) * (r * 0.76), rgb, opacity * 0.76, fineW, false);
            }
        }
    }

    /** 7: Night Vision — Almond All-Seeing Eye (vesica piscis), iris & flanking lunar crescents. */
    private static void drawNightVisionMotif(BeaconEffectMesh g, double h, double r, int sym, double phase,
                                             int stage, int rgb, double opacity, double medW, double fineW, int lod) {
        double effDist = Math.max(g.distance, h * 0.5);
        double eyeArcR = r * 0.78;
        double eyeOff = r * 0.45;
        int eyeSegs = curveSegs(eyeArcR, 1.62, effDist, lod >= 3 ? 18 : 12, 36);
        int irisSegs = curveSegs(r * 0.28, TAU, effDist, lod >= 3 ? 24 : 16, 48);
        double perpX = -Math.sin(phase), perpZ = Math.cos(phase);
        g.subArc(h, perpX * eyeOff, perpZ * eyeOff, eyeArcR, eyeSegs, phase - 2.38, 1.62, rgb, opacity * 0.92, medW, lod >= 2);
        g.subArc(h, -perpX * eyeOff, -perpZ * eyeOff, eyeArcR, eyeSegs, phase + 0.76, 1.62, rgb, opacity * 0.92, medW, lod >= 2);
        g.loopStyled(h, r * 0.28, irisSegs, phase, rgb, opacity * 0.88, medW, false);
        double pLong = r * 0.24, pWide = r * 0.085;
        double ca = Math.cos(phase), sa = Math.sin(phase);
        double lx = ca * pWide, lz = sa * pWide;
        double vx = perpX * pLong, vz = perpZ * pLong;
        POLY_X[0] = vx;  POLY_Z[0] = vz;
        POLY_X[1] = lx;  POLY_Z[1] = lz;
        POLY_X[2] = -vx; POLY_Z[2] = -vz;
        POLY_X[3] = -lx; POLY_Z[3] = -lz;
        g.polyline(h, POLY_X, POLY_Z, 4, true, rgb, opacity * 0.90, fineW, false);

        if (stage >= 1) {
            double moonR = Math.min(r * 0.14, (TAU / sym) * r * 0.22);
            int moonSegs = curveSegs(moonR, 3.10, effDist, lod >= 3 ? 14 : 10, 26);
            for (int k = 0; k < sym; k++) {
                double a = phase + k * (TAU / sym);
                double ox = Math.cos(a) * (r * 0.74);
                double oz = Math.sin(a) * (r * 0.74);
                g.subArc(h, ox, oz, moonR, moonSegs, a - 1.55, 3.10, rgb, opacity * 0.82, fineW, false);
                double inOx = ox + Math.cos(a) * (moonR * 0.38);
                double inOz = oz + Math.sin(a) * (moonR * 0.38);
                g.subArc(h, inOx, inOz, moonR * 0.92, moonSegs, a - 1.25, 2.50, rgb, opacity * 0.68, fineW * 0.85, false);
            }
        }
        if (stage >= 2) {
            int rays = Math.max(8, sym * 2);
            for (int i = 0; i < rays; i++) {
                double a = phase + i * (TAU / rays);
                double r0 = r * 0.90;
                double r1 = (i & 1) == 0 ? r * 1.13 : r * 1.04;
                g.segment(h, Math.cos(a) * r0, Math.sin(a) * r0,
                    Math.cos(a) * r1, Math.sin(a) * r1, rgb, opacity * 0.78, fineW, false);
            }
        }
    }

    /** 8: Saturation — Radiant solar crown with alternating long flare rays & sun-wreath corona. */
    private static void drawSaturationMotif(BeaconEffectMesh g, double h, double r, int sym, double phase,
                                            int stage, int rgb, double opacity, double medW, double fineW, int lod) {
        double flareSpread = Math.min(0.18, (Math.PI / sym) * 0.38);
        for (int k = 0; k < sym; k++) {
            double a = phase + k * (TAU / sym);
            double baseR = r * 0.72;
            double tipR = stage >= 2 ? r * 1.16 : r * 1.08;
            double tx = Math.cos(a) * tipR, tz = Math.sin(a) * tipR;
            double lx = Math.cos(a - flareSpread) * baseR, lz = Math.sin(a - flareSpread) * baseR;
            double rx = Math.cos(a + flareSpread) * baseR, rz = Math.sin(a + flareSpread) * baseR;
            g.segment(h, lx, lz, tx, tz, rgb, opacity * 0.90, medW, lod >= 2);
            g.segment(h, rx, rz, tx, tz, rgb, opacity * 0.90, medW, lod >= 2);

            if (stage >= 1) {
                double midA = a + Math.PI / sym;
                g.segment(h, Math.cos(midA) * (r * 0.64), Math.sin(midA) * (r * 0.64),
                    Math.cos(midA) * (r * 1.03), Math.sin(midA) * (r * 1.03), rgb, opacity * 0.80, fineW, false);
                double ox = Math.cos(midA) * (r * 0.76);
                double oz = Math.sin(midA) * (r * 0.76);
                double wreathR = Math.min(r * 0.16, (TAU / sym) * r * 0.24);
                int wreathSegs = curveSegs(wreathR, 2.4, Math.max(g.distance, h * 0.5), 10, 22);
                g.subArc(h, ox, oz, wreathR, wreathSegs, midA - 1.2, 2.4,
                    rgb, opacity * 0.70, fineW, false);
            }
            if (stage >= 2) {
                g.subLoop(h, Math.cos(a) * (r * 0.52), Math.sin(a) * (r * 0.52),
                    Math.min(r * 0.08, (TAU / sym) * r * 0.15), 4, a, rgb, opacity * 0.78, fineW, false);
            }
        }
        if (stage >= 1) {
            int sunSides = curveSegs(r * 0.58, TAU, Math.max(g.distance, h * 0.5), 24, 64);
            g.loopStyled(h, r * 0.58, sunSides, phase, rgb, opacity * 0.74, fineW, false);
        }
    }

    /**
     * 9: Reach — Telescoping spatial sightlines, outward grasping caliper claws,
     * telekinetic projection wave arcs, and orbital dimensional grasp apertures.
     */
    private static void drawReachMotif(BeaconEffectMesh g, double h, double r, int sym, double phase,
                                       int stage, int rgb, double opacity, double medW, double fineW,
                                       double time, boolean rotate, int lod) {
        double effDist = Math.max(g.distance, h * 0.5);
        double sectorAngle = TAU / sym;
        double clawSpread = Math.min(0.24, (Math.PI / sym) * 0.44);
        double crossArm = Math.min(r * 0.095, sectorAngle * r * 0.16);
        double waveR = Math.min(r * 0.20, sectorAngle * r * 0.30);
        int waveSegs = curveSegs(waveR, 2.0, effDist, lod >= 3 ? 14 : 10, 26);
        double apertureR = Math.min(r * 0.115, sectorAngle * r * 0.20);
        int apertureSegs = curveSegs(apertureR, TAU, effDist, lod >= 3 ? 18 : 12, 32);
        double apertureSpin = rotate ? time * 0.45 : 0.0;

        for (int k = 0; k < sym; k++) {
            double a = phase + k * sectorAngle;
            double ca = Math.cos(a), sa = Math.sin(a);
            double tx = -sa, tz = ca;

            // Extending sightline shaft stretching outward from the inner core past the seal rim
            double tipR = stage >= 2 ? r * 1.16 : r * 1.07;
            g.segment(h, ca * (r * 0.44), sa * (r * 0.44), ca * tipR, sa * tipR,
                rgb, opacity * 0.90, medW, lod >= 2);
            // Outward grasping caliper chevron framing each extending tip
            drawChevron(g, h, r * 0.84, tipR, a, clawSpread * 0.75, rgb, opacity * 0.88, medW, false);
            // Precision distance tick crossbar along the sightline
            double tickR = r * 0.64;
            double tickHalf = Math.min(r * 0.07, sectorAngle * r * 0.11);
            g.segment(h, ca * tickR - tx * tickHalf, sa * tickR - tz * tickHalf,
                ca * tickR + tx * tickHalf, sa * tickR + tz * tickHalf, rgb, opacity * 0.76, fineW, false);

            // Mid-sector spatial targeting crosshair pip (complete even at Level 1)
            double midA = a + Math.PI / sym;
            double mc = Math.cos(midA), ms = Math.sin(midA);
            double mtX = -ms, mtZ = mc;
            double cx = mc * (r * 0.68), cz = ms * (r * 0.68);
            g.segment(h, cx - mc * crossArm, cz - ms * crossArm, cx + mc * crossArm, cz + ms * crossArm,
                rgb, opacity * 0.80, fineW, false);
            g.segment(h, cx - mtX * crossArm, cz - mtZ * crossArm, cx + mtX * crossArm, cz + mtZ * crossArm,
                rgb, opacity * 0.80, fineW, false);

            if (stage >= 1) {
                // Rippling outward telekinetic wave arcs radiating from each sightline
                double ox = ca * (r * 0.78);
                double oz = sa * (r * 0.78);
                g.subArc(h, ox, oz, waveR, waveSegs, a - 1.0, 2.0, rgb, opacity * 0.80, fineW, false);
                g.subArc(h, ox, oz, waveR * 1.42, waveSegs, a - 0.82, 1.64, rgb, opacity * 0.66, fineW * 0.9, false);
                // Bridging tether lines linking adjacent caliper shoulders into a reach web
                double nextA = a + sectorAngle;
                g.segment(h, ca * (r * 0.80), sa * (r * 0.80),
                    Math.cos(nextA) * (r * 0.56), Math.sin(nextA) * (r * 0.56), rgb, opacity * 0.58, fineW, false);
            }

            if (stage >= 2 && lod >= 2) {
                // Orbital dimensional grasp aperture ring & inscribed diamond at every axis tip
                double apX = ca * (r * 1.02);
                double apZ = sa * (r * 1.02);
                g.subLoop(h, apX, apZ, apertureR, apertureSegs, a, rgb, opacity * 0.84, fineW, false);
                g.subLoop(h, apX, apZ, apertureR * 0.64, 4, a + apertureSpin, rgb, opacity * 0.78, fineW * 0.85, false);
                // Outer compass reticle ticks framing the mid-sector target
                g.subLoop(h, cx, cz, crossArm * 0.82, 4, midA - apertureSpin * 0.5, rgb, opacity * 0.72, fineW * 0.85, false);
            }
        }
    }

    /** Fallback generic arcane seal for unrecognized/custom effects. */
    private static void drawGenericMotif(BeaconEffectMesh g, double h, double r, int sym, double phase,
                                         int stage, int rgb, double opacity, double medW, double fineW) {
        double innerR = r * 0.72;
        g.loopStyled(h, innerR, sym, phase + Math.PI / sym, rgb, opacity * 0.76, medW, false);
        if (stage >= 1) {
            for (int k = 0; k < sym; k++) {
                double a = phase + k * (TAU / sym);
                g.segment(h, Math.cos(a) * innerR, Math.sin(a) * innerR,
                    Math.cos(a) * r, Math.sin(a) * r, rgb, opacity * 0.72, fineW, false);
            }
        }
        if (stage >= 2) {
            g.loopStyled(h, r * 0.50, sym, phase, rgb, opacity * 0.74, fineW, false);
        }
    }

    private static void drawChevron(BeaconEffectMesh g, double h, double baseR, double tipR,
                                    double angle, double halfSpread, int rgb, double opacity,
                                    double w, boolean withGlow) {
        POLY_X[0] = Math.cos(angle - halfSpread) * baseR;
        POLY_Z[0] = Math.sin(angle - halfSpread) * baseR;
        POLY_X[1] = Math.cos(angle) * tipR;
        POLY_Z[1] = Math.sin(angle) * tipR;
        POLY_X[2] = Math.cos(angle + halfSpread) * baseR;
        POLY_Z[2] = Math.sin(angle + halfSpread) * baseR;
        g.polyline(h, POLY_X, POLY_Z, 3, false, rgb, opacity, w, withGlow);
    }

    private static void drawSparkleStar(BeaconEffectMesh g, double h, double cx, double cz,
                                        double arm, double angle, int rgb, double opacity, double w) {
        double ca = Math.cos(angle), sa = Math.sin(angle);
        double px = -sa, pz = ca;
        double waist = arm * 0.28;
        POLY_X[0] = cx + ca * arm;            POLY_Z[0] = cz + sa * arm;
        POLY_X[1] = cx + (ca + px) * waist;   POLY_Z[1] = cz + (sa + pz) * waist;
        POLY_X[2] = cx + px * arm;            POLY_Z[2] = cz + pz * arm;
        POLY_X[3] = cx + (-ca + px) * waist;  POLY_Z[3] = cz + (-sa + pz) * waist;
        POLY_X[4] = cx - ca * arm;            POLY_Z[4] = cz - sa * arm;
        POLY_X[5] = cx + (-ca - px) * waist;  POLY_Z[5] = cz + (-sa - pz) * waist;
        POLY_X[6] = cx - px * arm;            POLY_Z[6] = cz - pz * arm;
        POLY_X[7] = cx + (ca - px) * waist;   POLY_Z[7] = cz + (sa - pz) * waist;
        g.polyline(h, POLY_X, POLY_Z, 8, true, rgb, opacity, w, false);
    }
}
