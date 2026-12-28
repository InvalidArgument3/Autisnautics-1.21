package com.murllo.beacon;

import com.mojang.serialization.Codec;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

import java.util.ArrayList;
import java.util.List;

/**
 * Per-beacon visual customization persisted on each {@code BeaconBlockEntity} and
 * {@code BeaconRegionData} entry and synced to all clients. When {@link #customized()}
 * is {@code false}, clients render the beacon using their global default config.
 */
public record BeaconVisualStyle(
    boolean customized,
    boolean nozzle,
    boolean pressureRings,
    boolean pyramidGlint,
    boolean plates,
    boolean containment,
    boolean ignition,
    boolean sparks,
    int ignitionShape,
    int ignitionColor,
    int ignitionRgb,
    boolean funnel,
    boolean rotate,
    boolean resonance,
    boolean contractions,
    boolean funnelLongRange,
    int shape,
    int funnelColor,
    int funnelRgb,
    boolean funnelPerLevelColors,
    List<Integer> funnelLevelRgb,
    boolean vortex,
    boolean spiral,
    boolean vortexByLevel,
    int vortexColor,
    int vortexRgb,
    int particles,
    double vortexSpeed,
    double particleSize,
    double curve,
    boolean debris,
    boolean capture,
    boolean tilt,
    boolean debrisLongRange,
    boolean countByLevel,
    boolean radiusByLevel,
    int debrisColor,
    int debrisRgb,
    int cubes,
    double radius,
    double cubeSize,
    double orbitSpeed,
    boolean skyWave,
    boolean halo,
    boolean aurora,
    boolean nightOnly,
    boolean scaleByLevel,
    int auroraColor,
    int auroraRgb,
    double transparency,
    boolean clouds,
    boolean bridges,
    boolean matchingLinks,
    boolean useCombinedReach,
    boolean throughBlocks
) {
    public static final int FUNNEL_LEVEL_COUNT = 10;

    public static final int SHAPE_CIRCLE = 0;
    public static final int SHAPE_TRIANGLE = 1;
    public static final int SHAPE_SQUARE = 2;
    public static final int SHAPE_PENTAGON = 3;
    public static final int SHAPE_HEXAGON = 4;
    public static final int SHAPE_OCTAGON = 5;
    public static final int SHAPE_COUNT = 6;

    public static final int TINT_BEAM = 0;
    public static final int TINT_WHITE = 1;
    public static final int TINT_BLOCK = 2;
    public static final int TINT_SPECTRUM = 3;
    public static final int TINT_CUSTOM = 4;
    public static final int TINT_COUNT = 5;

    public static final int AURORA_DEFAULT = 0;
    public static final int AURORA_WHITE = 1;
    public static final int AURORA_BEAM = 2;
    public static final int AURORA_CUSTOM = 3;
    public static final int AURORA_COUNT = 4;

    public static final int DEFAULT_FUNNEL_RGB = 0x55FFFF;
    public static final int DEFAULT_VORTEX_RGB = 0x55FF99;
    public static final int DEFAULT_DEBRIS_RGB = 0xFFCE38;
    public static final int DEFAULT_IGNITION_RGB = 0x55FFFF;
    public static final int DEFAULT_AURORA_RGB = 0x55FFCF;

    public static final List<Integer> DEFAULT_FUNNEL_LEVEL_RGB = List.of(
        0x55FFFF, 0x39B8FF, 0x4B6BFF, 0x7962F5, 0xB455FF,
        0xE855F5, 0xFF5C9E, 0xFF7B29, 0xFFCE38, 0x48FF91
    );

    public static final BeaconVisualStyle DEFAULT = new BeaconVisualStyle(
        false,
        true, true, true, true, true,
        true, true, SHAPE_SQUARE, TINT_BEAM, DEFAULT_IGNITION_RGB,
        true, true, true, true, true, SHAPE_CIRCLE, TINT_BEAM, DEFAULT_FUNNEL_RGB,
        false, DEFAULT_FUNNEL_LEVEL_RGB,
        true, true, true, TINT_BLOCK, DEFAULT_VORTEX_RGB, 600, 1.0, 1.0, 0.4,
        true, true, true, true, true, true, TINT_BEAM, DEFAULT_DEBRIS_RGB, 200, 22.0, 0.3, 0.55,
        true, true, true, true, true, AURORA_DEFAULT, DEFAULT_AURORA_RGB, 0.5,
        true, true, false, false, true
    );

    public static final Codec<BeaconVisualStyle> CODEC = CompoundTag.CODEC.xmap(
        BeaconVisualStyle::fromTag,
        BeaconVisualStyle::toTag
    );

    public static final StreamCodec<FriendlyByteBuf, BeaconVisualStyle> STREAM_CODEC = StreamCodec.of(
        BeaconVisualStyle::encode,
        BeaconVisualStyle::decode
    );

    /** Backward-compatible 52-argument constructor without per-level funnel colors. */
    public BeaconVisualStyle(
        boolean customized,
        boolean nozzle, boolean pressureRings, boolean pyramidGlint, boolean plates, boolean containment,
        boolean ignition, boolean sparks, int ignitionShape, int ignitionColor, int ignitionRgb,
        boolean funnel, boolean rotate, boolean resonance, boolean contractions, boolean funnelLongRange,
        int shape, int funnelColor, int funnelRgb,
        boolean vortex, boolean spiral, boolean vortexByLevel, int vortexColor, int vortexRgb,
        int particles, double vortexSpeed, double particleSize, double curve,
        boolean debris, boolean capture, boolean tilt, boolean debrisLongRange, boolean countByLevel, boolean radiusByLevel,
        int debrisColor, int debrisRgb, int cubes, double radius, double cubeSize, double orbitSpeed,
        boolean skyWave, boolean halo, boolean aurora, boolean nightOnly, boolean scaleByLevel,
        int auroraColor, int auroraRgb, double transparency,
        boolean clouds, boolean bridges, boolean matchingLinks, boolean useCombinedReach
    ) {
        this(
            customized,
            nozzle, pressureRings, pyramidGlint, plates, containment,
            ignition, sparks, ignitionShape, ignitionColor, ignitionRgb,
            funnel, rotate, resonance, contractions, funnelLongRange,
            shape, funnelColor, funnelRgb, false, DEFAULT_FUNNEL_LEVEL_RGB,
            vortex, spiral, vortexByLevel, vortexColor, vortexRgb,
            particles, vortexSpeed, particleSize, curve,
            debris, capture, tilt, debrisLongRange, countByLevel, radiusByLevel,
            debrisColor, debrisRgb, cubes, radius, cubeSize, orbitSpeed,
            skyWave, halo, aurora, nightOnly, scaleByLevel,
            auroraColor, auroraRgb, transparency,
            clouds, bridges, matchingLinks, useCombinedReach, true
        );
    }

    public BeaconVisualStyle {
        ignitionShape = clampEnum(ignitionShape, SHAPE_COUNT, SHAPE_SQUARE);
        ignitionColor = clampEnum(ignitionColor, TINT_COUNT, TINT_BEAM);
        ignitionRgb &= 0xFFFFFF;
        shape = clampEnum(shape, SHAPE_COUNT, SHAPE_CIRCLE);
        funnelColor = clampEnum(funnelColor, TINT_COUNT, TINT_BEAM);
        funnelRgb &= 0xFFFFFF;
        funnelLevelRgb = normalizeFunnelLevels(funnelLevelRgb, funnelPerLevelColors);
        vortexColor = clampEnum(vortexColor, TINT_COUNT, TINT_BLOCK);
        vortexRgb &= 0xFFFFFF;
        particles = Math.clamp(particles, 10, 600);
        vortexSpeed = limit(vortexSpeed, 0.2, 3.0, 1.0);
        particleSize = limit(particleSize, 0.25, 2.0, 1.0);
        curve = limit(curve, 0.0, 2.0, 0.4);
        debrisColor = clampEnum(debrisColor, TINT_COUNT, TINT_BEAM);
        debrisRgb &= 0xFFFFFF;
        cubes = Math.clamp(cubes, 10, 200);
        radius = limit(radius, 2.0, 32.0, 22.0);
        cubeSize = limit(cubeSize, 0.05, 0.65, 0.3);
        orbitSpeed = limit(orbitSpeed, 0.0, 2.0, 0.55);
        auroraColor = clampEnum(auroraColor, AURORA_COUNT, AURORA_DEFAULT);
        auroraRgb &= 0xFFFFFF;
        transparency = limit(transparency, 0.0, 1.0, 0.5);
    }

    private static List<Integer> normalizeFunnelLevels(List<Integer> raw, boolean enabled) {
        if (!enabled || raw == null || raw.isEmpty()) {
            return DEFAULT_FUNNEL_LEVEL_RGB;
        }
        List<Integer> normalized = new ArrayList<>(FUNNEL_LEVEL_COUNT);
        for (int i = 0; i < FUNNEL_LEVEL_COUNT; i++) {
            int val = i < raw.size() && raw.get(i) != null ? raw.get(i) : DEFAULT_FUNNEL_LEVEL_RGB.get(i);
            normalized.add(val & 0xFFFFFF);
        }
        return List.copyOf(normalized);
    }

    public static List<Integer> listFromArray(int[] arr) {
        if (arr == null || arr.length == 0) {
            return DEFAULT_FUNNEL_LEVEL_RGB;
        }
        List<Integer> list = new ArrayList<>(FUNNEL_LEVEL_COUNT);
        for (int i = 0; i < FUNNEL_LEVEL_COUNT; i++) {
            int val = i < arr.length ? arr[i] : DEFAULT_FUNNEL_LEVEL_RGB.get(i);
            list.add(val & 0xFFFFFF);
        }
        return List.copyOf(list);
    }

    public BeaconVisualStyle validated() {
        return this.customized ? this : DEFAULT;
    }

    public int packFlags() {
        int f = 0;
        if (this.nozzle) f |= 1 << 0;
        if (this.pressureRings) f |= 1 << 1;
        if (this.pyramidGlint) f |= 1 << 2;
        if (this.plates) f |= 1 << 3;
        if (this.containment) f |= 1 << 4;
        if (this.ignition) f |= 1 << 5;
        if (this.sparks) f |= 1 << 6;
        if (this.funnel) f |= 1 << 7;
        if (this.rotate) f |= 1 << 8;
        if (this.resonance) f |= 1 << 9;
        if (this.contractions) f |= 1 << 10;
        if (this.funnelLongRange) f |= 1 << 11;
        if (this.vortex) f |= 1 << 12;
        if (this.spiral) f |= 1 << 13;
        if (this.vortexByLevel) f |= 1 << 14;
        if (this.debris) f |= 1 << 15;
        if (this.capture) f |= 1 << 16;
        if (this.tilt) f |= 1 << 17;
        if (this.debrisLongRange) f |= 1 << 18;
        if (this.countByLevel) f |= 1 << 19;
        if (this.radiusByLevel) f |= 1 << 20;
        if (this.skyWave) f |= 1 << 21;
        if (this.halo) f |= 1 << 22;
        if (this.aurora) f |= 1 << 23;
        if (this.nightOnly) f |= 1 << 24;
        if (this.scaleByLevel) f |= 1 << 25;
        if (this.clouds) f |= 1 << 26;
        if (this.bridges) f |= 1 << 27;
        if (this.matchingLinks) f |= 1 << 28;
        if (this.useCombinedReach) f |= 1 << 29;
        if (this.funnelPerLevelColors) f |= 1 << 30;
        // Old styles leave the sign bit clear, so existing beacons transmit by default.
        if (!this.throughBlocks) f |= 1 << 31;
        return f;
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        if (!this.customized) {
            return tag;
        }
        BeaconVisualStyle v = this.validated();
        tag.putBoolean("custom", true);
        tag.putInt("flags", v.packFlags());
        tag.putByte("ign_shape", (byte) v.ignitionShape);
        tag.putByte("ign_col", (byte) v.ignitionColor);
        tag.putInt("ign_rgb", v.ignitionRgb);
        tag.putByte("shape", (byte) v.shape);
        tag.putByte("fun_col", (byte) v.funnelColor);
        tag.putInt("fun_rgb", v.funnelRgb);
        if (v.funnelPerLevelColors) {
            int[] arr = new int[FUNNEL_LEVEL_COUNT];
            for (int i = 0; i < FUNNEL_LEVEL_COUNT; i++) {
                arr[i] = v.funnelLevelRgb.get(i) & 0xFFFFFF;
            }
            tag.putIntArray("fun_lvl_rgb", arr);
        }
        tag.putByte("vor_col", (byte) v.vortexColor);
        tag.putInt("vor_rgb", v.vortexRgb);
        tag.putShort("particles", (short) v.particles);
        tag.putFloat("vor_spd", (float) v.vortexSpeed);
        tag.putFloat("part_sz", (float) v.particleSize);
        tag.putFloat("curve", (float) v.curve);
        tag.putByte("deb_col", (byte) v.debrisColor);
        tag.putInt("deb_rgb", v.debrisRgb);
        tag.putShort("cubes", (short) v.cubes);
        tag.putFloat("radius", (float) v.radius);
        tag.putFloat("cube_sz", (float) v.cubeSize);
        tag.putFloat("orb_spd", (float) v.orbitSpeed);
        tag.putByte("aur_col", (byte) v.auroraColor);
        tag.putInt("aur_rgb", v.auroraRgb);
        tag.putFloat("transp", (float) v.transparency);
        return tag;
    }

    public static BeaconVisualStyle fromTag(CompoundTag tag) {
        if (tag == null || !tag.getBoolean("custom")) {
            return DEFAULT;
        }
        int f = tag.contains("flags") ? tag.getInt("flags") : DEFAULT.packFlags();
        boolean perLvl = bit(f, 30);
        List<Integer> lvlCols = perLvl && tag.contains("fun_lvl_rgb")
            ? listFromArray(tag.getIntArray("fun_lvl_rgb"))
            : DEFAULT_FUNNEL_LEVEL_RGB;
        return new BeaconVisualStyle(
            true,
            bit(f, 0), bit(f, 1), bit(f, 2), bit(f, 3), bit(f, 4),
            bit(f, 5), bit(f, 6),
            tag.contains("ign_shape") ? tag.getByte("ign_shape") & 0xFF : SHAPE_SQUARE,
            tag.contains("ign_col") ? tag.getByte("ign_col") & 0xFF : TINT_BEAM,
            tag.contains("ign_rgb") ? tag.getInt("ign_rgb") : DEFAULT_IGNITION_RGB,
            bit(f, 7), bit(f, 8), bit(f, 9), bit(f, 10), bit(f, 11),
            tag.contains("shape") ? tag.getByte("shape") & 0xFF : SHAPE_CIRCLE,
            tag.contains("fun_col") ? tag.getByte("fun_col") & 0xFF : TINT_BEAM,
            tag.contains("fun_rgb") ? tag.getInt("fun_rgb") : DEFAULT_FUNNEL_RGB,
            perLvl, lvlCols,
            bit(f, 12), bit(f, 13), bit(f, 14),
            tag.contains("vor_col") ? tag.getByte("vor_col") & 0xFF : TINT_BLOCK,
            tag.contains("vor_rgb") ? tag.getInt("vor_rgb") : DEFAULT_VORTEX_RGB,
            tag.contains("particles") ? tag.getShort("particles") : 600,
            tag.contains("vor_spd") ? tag.getFloat("vor_spd") : 1.0,
            tag.contains("part_sz") ? tag.getFloat("part_sz") : 1.0,
            tag.contains("curve") ? tag.getFloat("curve") : 0.4,
            bit(f, 15), bit(f, 16), bit(f, 17), bit(f, 18), bit(f, 19), bit(f, 20),
            tag.contains("deb_col") ? tag.getByte("deb_col") & 0xFF : TINT_BEAM,
            tag.contains("deb_rgb") ? tag.getInt("deb_rgb") : DEFAULT_DEBRIS_RGB,
            tag.contains("cubes") ? tag.getShort("cubes") : 200,
            tag.contains("radius") ? tag.getFloat("radius") : 22.0,
            tag.contains("cube_sz") ? tag.getFloat("cube_sz") : 0.3,
            tag.contains("orb_spd") ? tag.getFloat("orb_spd") : 0.55,
            bit(f, 21), bit(f, 22), bit(f, 23), bit(f, 24), bit(f, 25),
            tag.contains("aur_col") ? tag.getByte("aur_col") & 0xFF : AURORA_DEFAULT,
            tag.contains("aur_rgb") ? tag.getInt("aur_rgb") : DEFAULT_AURORA_RGB,
            tag.contains("transp") ? tag.getFloat("transp") : 0.5,
            bit(f, 26), bit(f, 27), bit(f, 28), bit(f, 29), !bit(f, 31)
        ).validated();
    }

    public static void encode(FriendlyByteBuf buf, BeaconVisualStyle raw) {
        BeaconVisualStyle v = raw == null ? DEFAULT : raw.validated();
        buf.writeBoolean(v.customized);
        if (!v.customized) {
            return;
        }
        buf.writeInt(v.packFlags());
        buf.writeByte(v.ignitionShape);
        buf.writeByte(v.ignitionColor);
        buf.writeInt(v.ignitionRgb);
        buf.writeByte(v.shape);
        buf.writeByte(v.funnelColor);
        buf.writeInt(v.funnelRgb);
        if (v.funnelPerLevelColors) {
            for (int i = 0; i < FUNNEL_LEVEL_COUNT; i++) {
                buf.writeInt(v.funnelLevelRgb.get(i) & 0xFFFFFF);
            }
        }
        buf.writeByte(v.vortexColor);
        buf.writeInt(v.vortexRgb);
        buf.writeVarInt(v.particles);
        buf.writeFloat((float) v.vortexSpeed);
        buf.writeFloat((float) v.particleSize);
        buf.writeFloat((float) v.curve);
        buf.writeByte(v.debrisColor);
        buf.writeInt(v.debrisRgb);
        buf.writeVarInt(v.cubes);
        buf.writeFloat((float) v.radius);
        buf.writeFloat((float) v.cubeSize);
        buf.writeFloat((float) v.orbitSpeed);
        buf.writeByte(v.auroraColor);
        buf.writeInt(v.auroraRgb);
        buf.writeFloat((float) v.transparency);
    }

    public static BeaconVisualStyle decode(FriendlyByteBuf buf) {
        if (!buf.readBoolean()) {
            return DEFAULT;
        }
        int f = buf.readInt();
        boolean perLvl = bit(f, 30);
        int ignShape = buf.readUnsignedByte();
        int ignCol = buf.readUnsignedByte();
        int ignRgb = buf.readInt();
        int shape = buf.readUnsignedByte();
        int funCol = buf.readUnsignedByte();
        int funRgb = buf.readInt();
        List<Integer> lvlCols = DEFAULT_FUNNEL_LEVEL_RGB;
        if (perLvl) {
            List<Integer> read = new ArrayList<>(FUNNEL_LEVEL_COUNT);
            for (int i = 0; i < FUNNEL_LEVEL_COUNT; i++) {
                read.add(buf.readInt() & 0xFFFFFF);
            }
            lvlCols = List.copyOf(read);
        }
        int vorCol = buf.readUnsignedByte();
        int vorRgb = buf.readInt();
        int particles = buf.readVarInt();
        double vorSpd = buf.readFloat();
        double partSz = buf.readFloat();
        double curve = buf.readFloat();
        int debCol = buf.readUnsignedByte();
        int debRgb = buf.readInt();
        int cubes = buf.readVarInt();
        double radius = buf.readFloat();
        double cubeSz = buf.readFloat();
        double orbSpd = buf.readFloat();
        int aurCol = buf.readUnsignedByte();
        int aurRgb = buf.readInt();
        double transp = buf.readFloat();
        return new BeaconVisualStyle(
            true,
            bit(f, 0), bit(f, 1), bit(f, 2), bit(f, 3), bit(f, 4),
            bit(f, 5), bit(f, 6), ignShape, ignCol, ignRgb,
            bit(f, 7), bit(f, 8), bit(f, 9), bit(f, 10), bit(f, 11), shape, funCol, funRgb, perLvl, lvlCols,
            bit(f, 12), bit(f, 13), bit(f, 14), vorCol, vorRgb, particles, vorSpd, partSz, curve,
            bit(f, 15), bit(f, 16), bit(f, 17), bit(f, 18), bit(f, 19), bit(f, 20), debCol, debRgb, cubes, radius, cubeSz, orbSpd,
            bit(f, 21), bit(f, 22), bit(f, 23), bit(f, 24), bit(f, 25), aurCol, aurRgb, transp,
            bit(f, 26), bit(f, 27), bit(f, 28), bit(f, 29), !bit(f, 31)
        ).validated();
    }

    private static boolean bit(int flags, int bit) {
        return (flags & (1 << bit)) != 0;
    }

    private static int clampEnum(int value, int count, int fallback) {
        return (value >= 0 && value < count) ? value : fallback;
    }

    private static double limit(double v, double lo, double hi, double fallback) {
        double clamped = Double.isFinite(v) ? Math.clamp(v, lo, hi) : fallback;
        return (double) (float) clamped;
    }
}
