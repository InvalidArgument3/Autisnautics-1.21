package com.murllo.beacon.client;

import static com.murllo.beacon.client.BeaconEffectMesh.TAU;

/**
 * Zero-allocation procedural arcane spell-circle renderer for beacon funnels.
 *
 * <p>Each of the 9 beacon powers has its own distinct arcane motif (wings/chevrons for Jump,
 * crossed blades/spears for Strength, slipstream comets for Swiftness, four-leaf clover &amp;
 * sparkles for Luck, blooming Flower-of-Life lotus for Regeneration, interlocking clockwork gears
 * for Haste, fortified bastion shields for Resistance, All-Seeing Eye &amp; lunar eclipse for Night
 * Vision, and radiant sunburst corona for Saturation).
 *
 * <p>The player's chosen geometric {@link BeaconEffects.Shape} (Circle, Triangle, Square, Pentagon,
 * Hexagon, or Octagon) directly governs the outer seal frame, counter-rotated star frame, vertex
 * satellite nodes, and radial symmetry order. Complexity scales smoothly across funnel levels
 * {@code 0..9+} and degrades gracefully with camera distance LOD.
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

    private BeaconSpellCircleRenderer() {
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
        int smoothSides = Math.clamp(BeaconPowerRenderer.circleSides(r * 0.85, Math.max(dist, h * 0.5)), 16, 44);
        double counterSpin = rotate ? (time * -0.14) : 0.0;
        double fineW = thickness * 0.58;
        double medW = thickness * 0.76;

        // === LAYER 0 (Level 1+): Primary outer seal + companion inner border ===
        g.loopStyled(h, r, outerSides, phase, rgb, opacity, thickness, true);
        double innerRimR = r * 0.89;
        g.loopStyled(h, innerRimR, outerSides, phase, rgb, opacity * 0.68, fineW, false);

        if (lod == 0) {
            // Very far LOD: crisp double frame + faint inscribed star for silhouette readability.
            if (level >= 1) {
                if (isPolygon) {
                    g.loopStyled(h, r * 0.92, fixedSides, phase + Math.PI / fixedSides, rgb, opacity * 0.50, fineW, false);
                } else {
                    g.loopStyled(h, innerRimR, sym, phase + counterSpin, rgb, opacity * 0.50, fineW, false);
                }
            }
            return;
        }

        // === LAYER 1 (Level 2+): Counter-rotated twin polygon / inscribed sacred polygon ===
        if (level >= 1) {
            if (isPolygon) {
                // Counter-rotated twin polygon creates a 2*sym star seal (hexagram, octagram, decagram, etc.).
                double twinPhase = phase + Math.PI / fixedSides + counterSpin * 0.45;
                g.loopStyled(h, r * 0.93, fixedSides, twinPhase, rgb, opacity * 0.76, medW, lod >= 2);
                // Smooth circle tangent to the polygon sides binds the seal together.
                if (level >= 3) {
                    double tangentR = r * Math.max(0.56, Math.cos(Math.PI / fixedSides));
                    g.loopStyled(h, tangentR, smoothSides, phase, rgb, opacity * 0.58, fineW, false);
                }
            } else {
                g.loopStyled(h, innerRimR, sym, phase + counterSpin, rgb, opacity * 0.76, medW, lod >= 2);
                if (level >= 3) {
                    g.loopStyled(h, innerRimR, sym, phase + counterSpin + Math.PI / sym, rgb, opacity * 0.60, fineW, false);
                }
            }
        }

        // === LAYER 2 (Level 4+, LOD >= 2): Arcane rune script band between outer and inner rings ===
        if (level >= 3 && lod >= 2) {
            drawRuneBand(g, h, r, innerRimR, sym, fixedSides, phase, level, rgb, opacity * 0.74, fineW * 0.85, effectIndex);
        }

        // === LAYER 3 (Level 5+, LOD >= 2): Vertex satellite sigil nodes ===
        if (level >= 4 && lod >= 2) {
            drawVertexNodes(g, h, r, sym, isPolygon ? fixedSides : Math.min(sym, 6), phase,
                level, rgb, opacity * 0.82, fineW, time, rotate, lod);
        }

        // === LAYER 4 (Level 6+, LOD >= 2): Sacred-geometry star-chord lattice & inner ring ===
        if (level >= 5 && lod >= 2) {
            drawStarLattice(g, h, r, sym, phase + counterSpin * 0.6, smoothSides, rgb, opacity * 0.62, fineW);
        }

        // === LAYER 5 (Level 8+, LOD >= 3): Broken outer celestial halo brackets ===
        if (level >= 7 && lod >= 3) {
            double haloR = r * 1.075;
            double arcSweep = (TAU / sym) * 0.52;
            int arcSegs = Math.max(3, 18 / sym);
            for (int k = 0; k < sym; k++) {
                double a0 = phase + k * (TAU / sym) + (TAU / sym) * 0.24;
                g.arcStyled(h, haloR, arcSegs, a0, arcSweep, rgb, opacity * 0.66, fineW, false);
            }
        }

        // === LAYER 6 (Level 10+, LOD >= 3): Grand Archmage inner mandala core & ley-line spokes ===
        if (level >= 9 && lod >= 3) {
            double coreR = r * 0.36;
            int coreSides = Math.max(12, smoothSides / 2);
            double corePhase = phase + counterSpin * 1.5;
            g.loopStyled(h, coreR, coreSides, corePhase, rgb, opacity * 0.78, medW, false);
            g.loopStyled(h, coreR * 0.82, sym, corePhase + Math.PI / sym, rgb, opacity * 0.68, fineW, false);
            double spokeOuter = r * 0.60;
            for (int k = 0; k < sym; k++) {
                double a = phase + k * (TAU / sym);
                double ca = Math.cos(a), sa = Math.sin(a);
                g.segment(h, ca * coreR, sa * coreR, ca * spokeOuter, sa * spokeOuter,
                    rgb, opacity * 0.55, fineW * 0.85, false);
            }
        }

        // === EFFECT-SPECIFIC ARCANE MOTIFS (Stage 0 @ L1+, Stage 1 @ L3+, Stage 2 @ L7+) ===
        int effectStage = level >= 6 ? 2 : level >= 2 ? 1 : 0;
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
            default -> drawGenericMotif(g, h, r, sym, phase, effectStage, rgb, opacity, medW, fineW);
        }
    }

    /** Draws crisp geometric rune glyphs along the annular band between inner and outer frames. */
    private static void drawRuneBand(BeaconEffectMesh g, double h, double outerR, double innerR,
                                     int sym, int fixedSides, double phase, int level,
                                     int rgb, double opacity, double w, int effectSeed) {
        int mult = level >= 7 ? 4 : level >= 5 ? 3 : 2;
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
            double tx = -sa, tz = ca; // tangential unit vector
            int glyph = Math.floorMod(i + effectSeed * 3, 4);
            // Primary radial rune stem
            g.segment(h, ca * r0, sa * r0, ca * r1, sa * r1, rgb, opacity, w, false);
            // Alternate miniature arcane cross-strokes so the band reads as rune lettering
            if (glyph == 0) {
                g.segment(h, ca * rMid - tx * halfSpan, sa * rMid - tz * halfSpan,
                    ca * rMid + tx * halfSpan, sa * rMid + tz * halfSpan, rgb, opacity * 0.85, w * 0.85, false);
            } else if (glyph == 1) {
                g.segment(h, ca * rMid, sa * rMid,
                    ca * r1 + tx * halfSpan, sa * r1 + tz * halfSpan, rgb, opacity * 0.85, w * 0.85, false);
            } else if (glyph == 2 && level >= 5) {
                g.segment(h, ca * r0 - tx * halfSpan * 0.8, sa * r0 - tz * halfSpan * 0.8,
                    ca * r1 + tx * halfSpan * 0.8, sa * r1 + tz * halfSpan * 0.8, rgb, opacity * 0.8, w * 0.8, false);
            }
        }
    }

    /** Draws mini satellite spell circles at every vertex, adding nested sub-polygons at Level 9+. */
    private static void drawVertexNodes(BeaconEffectMesh g, double h, double r, int sym, int innerPolySides,
                                        double phase, int level, int rgb, double opacity, double w,
                                        double time, boolean rotate, int lod) {
        double nodeR = r * 0.095;
        int nodeSides = lod >= 3 ? 12 : 8;
        double spin = rotate ? time * 0.42 : 0.0;
        for (int k = 0; k < sym; k++) {
            double a = phase + k * (TAU / sym);
            double ox = Math.cos(a) * r;
            double oz = Math.sin(a) * r;
            g.subLoop(h, ox, oz, nodeR, nodeSides, a, rgb, opacity, w, false);
            if (level >= 8 && lod >= 3) {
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
            // For Triangle (3) and Square (4): connect each vertex to opposite mid-inner chord points.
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
    // 9 Distinct Effect Arcane Motifs
    // -------------------------------------------------------------------------

    /** 0: Jump Boost — Ascending winged chevrons & swept wind-crest arcs. */
    private static void drawJumpMotif(BeaconEffectMesh g, double h, double r, int sym, double phase,
                                      int stage, int rgb, double opacity, double medW, double fineW, int lod) {
        double spread = Math.min(0.32, (Math.PI / sym) * 0.65);
        for (int k = 0; k < sym; k++) {
            double a = phase + k * (TAU / sym);
            // Primary outward leaping chevron
            drawChevron(g, h, r * 0.66, r * 0.98, a, spread, rgb, opacity * 0.9, medW, lod >= 2);
            if (stage >= 1) {
                // Inner nested double-chevron
                drawChevron(g, h, r * 0.48, r * 0.76, a, spread * 0.85, rgb, opacity * 0.76, fineW, false);
                // Swept wind-wing arc curving off each side
                double ox = Math.cos(a) * (r * 0.74);
                double oz = Math.sin(a) * (r * 0.74);
                g.subArc(h, ox, oz, r * 0.24, 6, a - 1.35, 2.70, rgb, opacity * 0.72, fineW, false);
            }
            if (stage >= 2) {
                // Grand outer soaring crest chevron beyond the rim
                drawChevron(g, h, r * 0.92, r * 1.14, a, spread * 0.7, rgb, opacity * 0.85, medW, false);
            }
        }
    }

    /** 1: Strength — Piercing martial spearheads, jagged star-teeth & crossed blade guards. */
    private static void drawStrengthMotif(BeaconEffectMesh g, double h, double r, int sym, double phase,
                                          int stage, int rgb, double opacity, double medW, double fineW, int lod) {
        double barbSpread = Math.min(0.24, (Math.PI / sym) * 0.42);
        for (int k = 0; k < sym; k++) {
            double a = phase + k * (TAU / sym);
            double ca = Math.cos(a), sa = Math.sin(a);
            double tx = -sa, tz = ca;
            // Central spear shaft + piercing diamond blade tip
            double tipR = stage >= 2 ? r * 1.15 : r * 1.06;
            double baseR = r * 0.56;
            double shoulderR = r * 0.82;
            double shoulderW = r * 0.085;
            g.segment(h, ca * baseR, sa * baseR, ca * tipR, sa * tipR, rgb, opacity * 0.92, medW, lod >= 2);
            double sxL = ca * shoulderR - tx * shoulderW, szL = sa * shoulderR - tz * shoulderW;
            double sxR = ca * shoulderR + tx * shoulderW, szR = sa * shoulderR + tz * shoulderW;
            g.segment(h, sxL, szL, ca * tipR, sa * tipR, rgb, opacity * 0.88, fineW, false);
            g.segment(h, sxR, szR, ca * tipR, sa * tipR, rgb, opacity * 0.88, fineW, false);

            if (stage >= 1) {
                // Sharp jagged battle-star zigzag connecting mid-sector to shoulders
                double midA = a + Math.PI / sym;
                double mx = Math.cos(midA) * (r * 0.62), mz = Math.sin(midA) * (r * 0.62);
                g.segment(h, ca * (r * 0.90), sa * (r * 0.90), mx, mz, rgb, opacity * 0.72, fineW, false);
                double prevMidA = a - Math.PI / sym;
                double pmx = Math.cos(prevMidA) * (r * 0.62), pmz = Math.sin(prevMidA) * (r * 0.62);
                g.segment(h, ca * (r * 0.90), sa * (r * 0.90), pmx, pmz, rgb, opacity * 0.72, fineW, false);
            }
            if (stage >= 2) {
                // Crossed halberd guard bar + twin outer battle barbs
                double guardR = r * 0.70;
                double guardHalf = r * 0.14;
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
        double trackR = r * 0.77;
        double sweep = (TAU / sym) * 0.62;
        int arcSegs = Math.max(4, 24 / sym);

        for (int k = 0; k < sym; k++) {
            double a0 = rushPhase + k * (TAU / sym);
            double aHead = a0 + sweep;
            // Leading slipstream arc
            g.arcStyled(h, trackR, arcSegs, a0, sweep, rgb, opacity * 0.88, medW, lod >= 2);
            // Tangential forward-pointing arrowhead at arc tip
            double hx = Math.cos(aHead) * trackR, hz = Math.sin(aHead) * trackR;
            double radX = Math.cos(aHead), radZ = Math.sin(aHead);
            double tanX = -radZ, tanZ = radX;
            double wingBack = r * 0.12;
            double wingOut = r * 0.075;
            g.segment(h, hx, hz, hx - tanX * wingBack + radX * wingOut, hz - tanZ * wingBack + radZ * wingOut,
                rgb, opacity * 0.92, medW, false);
            g.segment(h, hx, hz, hx - tanX * wingBack - radX * wingOut, hz - tanZ * wingBack - radZ * wingOut,
                rgb, opacity * 0.92, medW, false);

            if (stage >= 1) {
                // Parallel inner speed trail
                g.arcStyled(h, r * 0.67, arcSegs, a0 + sweep * 0.18, sweep * 0.72, rgb, opacity * 0.70, fineW, false);
                // Swept turbine vane connecting inner core to outer rim
                double vEnd = a0 + 0.55;
                g.segment(h, Math.cos(a0) * (r * 0.42), Math.sin(a0) * (r * 0.42),
                    Math.cos(vEnd) * (r * 0.88), Math.sin(vEnd) * (r * 0.88), rgb, opacity * 0.68, fineW, false);
            }
            if (stage >= 2) {
                // Counter-spinning outer velocity wake arcs
                double wakeStart = phase - (rotate ? time * 0.35 : 0.0) + k * (TAU / sym);
                g.arcStyled(h, r * 1.04, arcSegs, wakeStart, sweep * 0.82, rgb, opacity * 0.78, fineW, false);
            }
        }
    }

    /** 3: Luck — Astral four-leaf clover petals, diamond lozenges & 4-point sparkle stars. */
    private static void drawLuckMotif(BeaconEffectMesh g, double h, double r, int sym, double phase,
                                      int stage, int rgb, double opacity, double medW, double fineW, int lod) {
        int lobeSegs = lod >= 3 ? 8 : 6;
        double lobeR = r * 0.17;
        double lobeDist = r * 0.70;
        double lobeOff = r * 0.075;

        for (int k = 0; k < sym; k++) {
            double a = phase + k * (TAU / sym);
            double ca = Math.cos(a), sa = Math.sin(a);
            double tx = -sa, tz = ca;
            // Heart-shaped paired clover leaf arcs at every symmetry axis
            double c1x = ca * lobeDist + tx * lobeOff, c1z = sa * lobeDist + tz * lobeOff;
            double c2x = ca * lobeDist - tx * lobeOff, c2z = sa * lobeDist - tz * lobeOff;
            g.subArc(h, c1x, c1z, lobeR, lobeSegs, a - 0.95, 2.75, rgb, opacity * 0.86, medW, lod >= 2);
            g.subArc(h, c2x, c2z, lobeR, lobeSegs, a - 1.80, 2.75, rgb, opacity * 0.86, medW, lod >= 2);

            if (stage >= 1) {
                // Crisp 4-point sparkle star nestled between clover leaves
                double midA = a + Math.PI / sym;
                double sx = Math.cos(midA) * (r * 0.72);
                double sz = Math.sin(midA) * (r * 0.72);
                drawSparkleStar(g, h, sx, sz, r * 0.12, midA, rgb, opacity * 0.88, fineW);
            }
            if (stage >= 2) {
                // Outer constellation diamond lozenges + smaller outer sparkle stars
                double midA = a + Math.PI / sym;
                double ox = Math.cos(midA) * (r * 1.03);
                double oz = Math.sin(midA) * (r * 1.03);
                g.subLoop(h, ox, oz, r * 0.09, 4, midA, rgb, opacity * 0.82, fineW, false);
                drawSparkleStar(g, h, ca * (r * 0.45), sa * (r * 0.45), r * 0.09, a, rgb, opacity * 0.72, fineW);
            }
        }
    }

    /** 4: Regeneration — Blooming Flower-of-Life lotus petals & concentric vitality rosette. */
    private static void drawRegenMotif(BeaconEffectMesh g, double h, double r, int sym, double phase,
                                       int stage, int rgb, double opacity, double medW, double fineW, int lod) {
        int petalSegs = lod >= 3 ? 10 : 7;
        double petalR = r * 0.44;
        double petalCenterR = r * 0.44;

        for (int k = 0; k < sym; k++) {
            double a = phase + k * (TAU / sym);
            double ox = Math.cos(a) * petalCenterR;
            double oz = Math.sin(a) * petalCenterR;
            // Overlapping Flower-of-Life circular arcs form crisp sacred lotus petals
            g.subArc(h, ox, oz, petalR, petalSegs, a - 1.35, 2.70, rgb, opacity * 0.86, medW, lod >= 2);

            if (stage >= 1) {
                // Interleaved second ring of lotus petals offset by half a sector
                double a2 = a + Math.PI / sym;
                double ox2 = Math.cos(a2) * (r * 0.56);
                double oz2 = Math.sin(a2) * (r * 0.56);
                g.subArc(h, ox2, oz2, r * 0.32, petalSegs - 2, a2 - 1.25, 2.50, rgb, opacity * 0.72, fineW, false);
            }
            if (stage >= 2) {
                // Outer blooming crown petals framing the rim
                double ox3 = Math.cos(a) * (r * 0.86);
                double oz3 = Math.sin(a) * (r * 0.86);
                g.subArc(h, ox3, oz3, r * 0.24, Math.max(5, petalSegs - 3), a - 1.15, 2.30,
                    rgb, opacity * 0.80, fineW, false);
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
        double rootR = r * 0.78;
        double tipR = r * 0.87;

        for (int i = 0; i < teeth; i++) {
            double a0 = gearPhase + i * toothStep;
            double a1 = a0 + toothStep * 0.42;
            double a2 = a0 + toothStep * 0.58;
            double a3 = a0 + toothStep;
            double c0 = Math.cos(a0), s0 = Math.sin(a0);
            double c1 = Math.cos(a1), s1 = Math.sin(a1);
            double c2 = Math.cos(a2), s2 = Math.sin(a2);
            double c3 = Math.cos(a3), s3 = Math.sin(a3);
            // Crisp square gear tooth profile: root -> riser -> crest -> drop
            g.segment(h, c0 * rootR, s0 * rootR, c0 * tipR, s0 * tipR, rgb, opacity * 0.85, fineW, false);
            g.segment(h, c0 * tipR, s0 * tipR, c1 * tipR, s1 * tipR, rgb, opacity * 0.90, medW, lod >= 2);
            g.segment(h, c1 * tipR, s1 * tipR, c2 * rootR, s2 * rootR, rgb, opacity * 0.85, fineW, false);
            g.segment(h, c2 * rootR, s2 * rootR, c3 * rootR, s3 * rootR, rgb, opacity * 0.72, fineW, false);
        }

        if (stage >= 1) {
            // Radial clockwork spokes + counter-spinning inner escapement gear
            double innerSpin = phase - (rotate ? time * 0.48 : 0.0);
            double spokeInner = r * 0.46;
            g.loopStyled(h, spokeInner, Math.max(12, sym * 2), innerSpin, rgb, opacity * 0.74, fineW, false);
            for (int k = 0; k < sym; k++) {
                double a = innerSpin + k * (TAU / sym);
                double ca = Math.cos(a), sa = Math.sin(a);
                g.segment(h, ca * spokeInner, sa * spokeInner, ca * rootR, sa * rootR, rgb, opacity * 0.70, fineW, false);
            }
        }
        if (stage >= 2 && lod >= 2) {
            // Interlocking planetary mini-cogs orbiting at the mid-sector outer edge
            double cogSpin = rotate ? -time * 0.85 : 0.0;
            for (int k = 0; k < sym; k++) {
                double a = phase + (k + 0.5) * (TAU / sym);
                double ox = Math.cos(a) * (r * 0.99);
                double oz = Math.sin(a) * (r * 0.99);
                g.subLoop(h, ox, oz, r * 0.10, 6, cogSpin + a, rgb, opacity * 0.82, fineW, false);
                g.subLoop(h, ox, oz, r * 0.055, 6, cogSpin + a + Math.PI / 6.0, rgb, opacity * 0.72, fineW * 0.85, false);
            }
        }
    }

    /** 6: Resistance — Heavy aegis battlements, kite-shield buttresses & braced citadel truss. */
    private static void drawResistanceMotif(BeaconEffectMesh g, double h, double r, int sym, double phase,
                                            int stage, int rgb, double opacity, double medW, double fineW, int lod) {
        double wallInner = r * 0.76;
        double wallOuter = r * 0.96;
        double halfSector = Math.PI / sym;
        for (int k = 0; k < sym; k++) {
            double a = phase + k * (TAU / sym);
            double aL = a - halfSector * 0.36;
            double aR = a + halfSector * 0.36;
            // Angular kite-shield crest anchored on each symmetry axis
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
                // Cross-braced truss inside the shield wall
                g.segment(h, blx, blz, rx, rz, rgb, opacity * 0.62, fineW, false);
                g.segment(h, brx, brz, lx, lz, rgb, opacity * 0.62, fineW, false);
            }
            if (stage >= 2) {
                // Fortified inner citadel bastion plate
                double midA = a + halfSector;
                double mL = midA - halfSector * 0.25;
                double mR = midA + halfSector * 0.25;
                g.segment(h, Math.cos(mL) * (r * 0.60), Math.sin(mL) * (r * 0.60),
                    Math.cos(mR) * (r * 0.60), Math.sin(mR) * (r * 0.60), rgb, opacity * 0.80, medW, false);
                g.segment(h, Math.cos(mL) * (r * 0.60), Math.sin(mL) * (r * 0.60),
                    Math.cos(midA) * (r * 0.78), Math.sin(midA) * (r * 0.78), rgb, opacity * 0.76, fineW, false);
                g.segment(h, Math.cos(mR) * (r * 0.60), Math.sin(mR) * (r * 0.60),
                    Math.cos(midA) * (r * 0.78), Math.sin(midA) * (r * 0.78), rgb, opacity * 0.76, fineW, false);
            }
        }
    }

    /** 7: Night Vision — Almond All-Seeing Eye (vesica piscis), iris & flanking lunar crescents. */
    private static void drawNightVisionMotif(BeaconEffectMesh g, double h, double r, int sym, double phase,
                                             int stage, int rgb, double opacity, double medW, double fineW, int lod) {
        int eyeSegs = lod >= 3 ? 12 : 8;
        // Central almond eye formed by two intersecting wide arcs offset along the perpendicular axis
        double eyeArcR = r * 0.78;
        double eyeOff = r * 0.45;
        double perpX = -Math.sin(phase), perpZ = Math.cos(phase);
        g.subArc(h, perpX * eyeOff, perpZ * eyeOff, eyeArcR, eyeSegs, phase - 2.38, 1.62, rgb, opacity * 0.92, medW, lod >= 2);
        g.subArc(h, -perpX * eyeOff, -perpZ * eyeOff, eyeArcR, eyeSegs, phase + 0.76, 1.62, rgb, opacity * 0.92, medW, lod >= 2);
        // Central iris ring + sharp vertical pupil diamond
        g.loopStyled(h, r * 0.28, lod >= 3 ? 16 : 12, phase, rgb, opacity * 0.88, medW, false);
        double pLong = r * 0.24, pWide = r * 0.085;
        double ca = Math.cos(phase), sa = Math.sin(phase);
        double lx = ca * pWide, lz = sa * pWide;
        double vx = perpX * pLong, vz = perpZ * pLong;
        g.segment(h, vx, vz, lx, lz, rgb, opacity * 0.90, fineW, false);
        g.segment(h, lx, lz, -vx, -vz, rgb, opacity * 0.90, fineW, false);
        g.segment(h, -vx, -vz, -lx, -lz, rgb, opacity * 0.90, fineW, false);
        g.segment(h, -lx, -lz, vx, vz, rgb, opacity * 0.90, fineW, false);

        if (stage >= 1) {
            // Crescent moons perched at every symmetry vertex
            int moonSegs = lod >= 3 ? 8 : 6;
            double moonR = r * 0.14;
            for (int k = 0; k < sym; k++) {
                double a = phase + k * (TAU / sym);
                double ox = Math.cos(a) * (r * 0.76);
                double oz = Math.sin(a) * (r * 0.76);
                g.subArc(h, ox, oz, moonR, moonSegs, a - 1.55, 3.10, rgb, opacity * 0.82, fineW, false);
                double inOx = ox + Math.cos(a) * (moonR * 0.38);
                double inOz = oz + Math.sin(a) * (moonR * 0.38);
                g.subArc(h, inOx, inOz, moonR * 0.92, moonSegs, a - 1.25, 2.50, rgb, opacity * 0.68, fineW * 0.85, false);
            }
        }
        if (stage >= 2) {
            // Starlight rays fanning outward from the eye perimeter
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
            // Major triangular solar flare ray
            double baseR = r * 0.72;
            double tipR = stage >= 2 ? r * 1.16 : r * 1.08;
            double tx = Math.cos(a) * tipR, tz = Math.sin(a) * tipR;
            double lx = Math.cos(a - flareSpread) * baseR, lz = Math.sin(a - flareSpread) * baseR;
            double rx = Math.cos(a + flareSpread) * baseR, rz = Math.sin(a + flareSpread) * baseR;
            g.segment(h, lx, lz, tx, tz, rgb, opacity * 0.90, medW, lod >= 2);
            g.segment(h, rx, rz, tx, tz, rgb, opacity * 0.90, medW, lod >= 2);

            if (stage >= 1) {
                // Alternating slender mid-sector needle sunbeam + scalloped sun-wreath arc
                double midA = a + Math.PI / sym;
                g.segment(h, Math.cos(midA) * (r * 0.66), Math.sin(midA) * (r * 0.66),
                    Math.cos(midA) * (r * 1.03), Math.sin(midA) * (r * 1.03), rgb, opacity * 0.80, fineW, false);
                double ox = Math.cos(midA) * (r * 0.76);
                double oz = Math.sin(midA) * (r * 0.76);
                g.subArc(h, ox, oz, r * 0.16, 6, midA - 1.2, 2.4, rgb, opacity * 0.70, fineW, false);
            }
            if (stage >= 2) {
                // Radiant solar diamond perched beyond each major ray + warm inner sun disc
                g.subLoop(h, Math.cos(a) * (r * 0.50), Math.sin(a) * (r * 0.50), r * 0.08, 4, a,
                    rgb, opacity * 0.78, fineW, false);
            }
        }
        if (stage >= 1) {
            g.loopStyled(h, r * 0.56, Math.max(16, sym * 2), phase, rgb, opacity * 0.74, fineW, false);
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
        double tx = Math.cos(angle) * tipR;
        double tz = Math.sin(angle) * tipR;
        double lx = Math.cos(angle - halfSpread) * baseR;
        double lz = Math.sin(angle - halfSpread) * baseR;
        double rx = Math.cos(angle + halfSpread) * baseR;
        double rz = Math.sin(angle + halfSpread) * baseR;
        g.segment(h, lx, lz, tx, tz, rgb, opacity, w, withGlow);
        g.segment(h, rx, rz, tx, tz, rgb, opacity, w, withGlow);
    }

    private static void drawSparkleStar(BeaconEffectMesh g, double h, double cx, double cz,
                                        double arm, double angle, int rgb, double opacity, double w) {
        double ca = Math.cos(angle), sa = Math.sin(angle);
        double px = -sa, pz = ca;
        double waist = arm * 0.28;
        double nX = cx + ca * arm, nZ = cz + sa * arm;
        double sX = cx - ca * arm, sZ = cz - sa * arm;
        double eX = cx + px * arm, eZ = cz + pz * arm;
        double wX = cx - px * arm, wZ = cz - pz * arm;
        double neX = cx + (ca + px) * waist, neZ = cz + (sa + pz) * waist;
        double seX = cx + (-ca + px) * waist, seZ = cz + (-sa + pz) * waist;
        double swX = cx + (-ca - px) * waist, swZ = cz + (-sa - pz) * waist;
        double nwX = cx + (ca - px) * waist, nwZ = cz + (sa - pz) * waist;
        g.segment(h, nX, nZ, neX, neZ, rgb, opacity, w, false);
        g.segment(h, neX, neZ, eX, eZ, rgb, opacity, w, false);
        g.segment(h, eX, eZ, seX, seZ, rgb, opacity, w, false);
        g.segment(h, seX, seZ, sX, sZ, rgb, opacity, w, false);
        g.segment(h, sX, sZ, swX, swZ, rgb, opacity, w, false);
        g.segment(h, swX, swZ, wX, wZ, rgb, opacity, w, false);
        g.segment(h, wX, wZ, nwX, nwZ, rgb, opacity, w, false);
        g.segment(h, nwX, nwZ, nX, nZ, rgb, opacity, w, false);
    }
}
