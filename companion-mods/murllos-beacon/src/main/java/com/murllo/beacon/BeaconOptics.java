package com.murllo.beacon;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.murllo.beacon.api.BeaconHooks;
import com.murllo.beacon.network.SyncBeaconBeamsPayload.ColorBand;
import net.minecraft.core.BlockPos;
import net.minecraft.util.FastColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BeaconBeamBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/** Measured from the base of the beacon in its own grid. Zero means an open column / no rift. */
public record BeaconOptics(int effectsLimit, int beamLimit, int baseColor, int riftHeight) {
    public static final int MIN_RIFT_CLEARANCE = 64;
    public static final int SKY_RIFT_ABOVE_BUILD_LIMIT = 100;

    public static final BeaconOptics OPEN = new BeaconOptics(0, 0, 0xffffff, 0);

    public static final Codec<BeaconOptics> CODEC = RecordCodecBuilder.create(i -> i.group(
        Codec.INT.fieldOf("effects").forGetter(BeaconOptics::effectsLimit),
        Codec.INT.fieldOf("beam").forGetter(BeaconOptics::beamLimit),
        Codec.INT.fieldOf("base_color").forGetter(BeaconOptics::baseColor),
        Codec.INT.optionalFieldOf("rift_height", 0).forGetter(BeaconOptics::riftHeight)
    ).apply(i, BeaconOptics::new));

    public BeaconOptics(int effectsLimit, int beamLimit, int baseColor) {
        this(effectsLimit, beamLimit, baseColor, 0);
    }

    public boolean hasDimensionalRift() {
        return riftHeight > 0;
    }

    /** True when this beacon has a Dimensional Rift and tinted glass does not stop the beam below it. */
    public boolean riftReachable() {
        return riftHeight > 0 && (beamLimit == 0 || beamLimit >= riftHeight);
    }

    public boolean visibleAt(double height) {
        if (effectsLimit != 0 && height >= effectsLimit) return false;
        return riftHeight == 0 || height < riftHeight;
    }

    public double clipBeam(double height) {
        double clipped = beamLimit == 0 ? height : Math.min(height, beamLimit);
        return riftHeight == 0 ? clipped : Math.min(clipped, riftHeight);
    }

    public record Column(List<ColorBand> bands, BeaconOptics optics) {
        public int topColor() { return bands.getLast().color(); }
    }

    /**
     * Returns true when {@code state} is an opaque ceiling block that stops a beacon beam.
     * In ceiling dimensions (such as the Nether), bedrock also acts as a ceiling where the
     * Dimensional Rift opens; in open-sky dimensions bedrock remains beam-passable like vanilla.
     */
    public static boolean isCeilingBlock(Level level, BlockPos cursor, BlockPos beaconPos, boolean hasCeiling) {
        BlockState state = level.getBlockState(cursor);
        if (state.isAir()
            || state.is(Blocks.TINTED_GLASS)
            || state.getBlock() instanceof BeaconBeamBlock
            || state.getBeaconColorMultiplier(level, cursor, beaconPos) != null
            || state.getLightBlock(level, cursor) < 15) {
            return false;
        }
        return hasCeiling || !state.is(Blocks.BEDROCK);
    }

    /**
     * Checks whether a beacon has valid vertical clearance:
     * normal beacons require an unobstructed line of sight to the sky;
     * Dimensional Rift beacons require either open sky or at least {@link #MIN_RIFT_CLEARANCE} (64)
     * open blocks directly above the beacon before hitting a ceiling block.
     */
    public static boolean hasSkyOrRiftClearance(Level level, BlockPos pos, boolean dimensionalUnlocked) {
        if (!dimensionalUnlocked) {
            Boolean gridResult = BeaconHooks.hasGridLocalClearSky(level, pos);
            if (gridResult != null) return gridResult;
            int top = BeaconHooks.getMaxBeamScanY(level, pos);
            BlockPos.MutableBlockPos cursor = pos.mutable();
            for (int y = pos.getY() + 1; y <= top; y++) {
                cursor.setY(y);
                if (isCeilingBlock(level, cursor, pos, false)) {
                    return false;
                }
            }
            return true;
        }
        boolean hasCeiling = level.dimensionType().hasCeiling();
        int top = BeaconHooks.getMaxBeamScanY(level, pos);
        int limitY = Math.min(top, pos.getY() + MIN_RIFT_CLEARANCE - 1);
        BlockPos.MutableBlockPos cursor = pos.mutable();
        for (int y = pos.getY() + 1; y <= limitY; y++) {
            cursor.setY(y);
            if (isCeilingBlock(level, cursor, pos, hasCeiling)) {
                return false;
            }
        }
        return true;
    }

    public static Column scan(Level level, BlockPos pos) {
        return scan(level, pos, false);
    }

    public static Column scan(Level level, BlockPos pos, boolean dimensionalUnlocked) {
        int top = BeaconHooks.getMaxBeamScanY(level, pos);
        boolean hasCeiling = level.dimensionType().hasCeiling();
        List<ColorBand> bands = new ArrayList<>();
        bands.add(new ColorBand(0, -1));
        int effects = 0, beam = 0;
        int ceilingHeight = 0;
        Integer color = null;
        BlockPos.MutableBlockPos cursor = pos.mutable();
        for (int y = pos.getY() + 1; y <= top; y++) {
            cursor.setY(y);
            BlockState state = level.getBlockState(cursor);
            int height = y - pos.getY();
            if (state.is(Blocks.GLASS) || state.is(Blocks.TINTED_GLASS)) {
                if (effects == 0) effects = height;
                if (state.is(Blocks.TINTED_GLASS)) {
                    beam = height;
                    break;
                }
                continue;
            }
            Integer tint = state.getBeaconColorMultiplier(level, cursor, pos);
            if (tint != null) {
                color = color == null ? tint : FastColor.ARGB32.average(color, tint);
                if (bands.getLast().color() != color) bands.add(new ColorBand(height, color));
                continue;
            }
            if (dimensionalUnlocked && isCeilingBlock(level, cursor, pos, hasCeiling)) {
                ceilingHeight = height;
                break;
            }
        }

        int riftHeight = 0;
        if (dimensionalUnlocked) {
            if (ceilingHeight >= MIN_RIFT_CLEARANCE) {
                riftHeight = ceilingHeight;
            } else if (ceilingHeight == 0) {
                riftHeight = Math.max(MIN_RIFT_CLEARANCE, (level.getMaxBuildHeight() + SKY_RIFT_ABOVE_BUILD_LIMIT) - pos.getY());
            }
        }

        int base = switch (BeaconRules.getBlockId(level.getBlockState(pos.below()))) {
            case BeaconRules.BLOCK_DIAMOND -> 0x59f6ff;
            case BeaconRules.BLOCK_GOLD -> 0xffce38;
            case BeaconRules.BLOCK_EMERALD -> 0x48ff91;
            case BeaconRules.BLOCK_NETHERITE -> 0xc0a0c9;
            default -> 0xffffff;
        };
        return new Column(List.copyOf(bands), new BeaconOptics(effects, beam, base, riftHeight));
    }

    // A common layer must exist in the same grid, at the same Y, under both
    // independently verified pyramids. Vertically stacked builds stay separate.
    public static boolean sharesBase(BlockPos a, int tiersA, String gridA, BlockPos b, int tiersB, String gridB) {
        int overlap = 2 * Math.min(tiersA, tiersB);
        return overlap > 0 && !a.equals(b) && a.getY() == b.getY() && gridA.equals(gridB)
            && Math.abs(a.getX() - b.getX()) <= overlap && Math.abs(a.getZ() - b.getZ()) <= overlap;
    }
}
