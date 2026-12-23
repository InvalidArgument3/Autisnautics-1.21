package com.murllo.beacon;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.murllo.beacon.api.BeaconHooks;
import com.murllo.beacon.network.SyncBeaconBeamsPayload.ColorBand;
import net.minecraft.core.BlockPos;
import net.minecraft.util.FastColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/** Measured from the base of the beacon in its own grid. Zero means an open column. */
public record BeaconOptics(int effectsLimit, int beamLimit, int baseColor) {
    public static final BeaconOptics OPEN = new BeaconOptics(0, 0, 0xffffff);
    public static final Codec<BeaconOptics> CODEC = RecordCodecBuilder.create(i -> i.group(
        Codec.INT.fieldOf("effects").forGetter(BeaconOptics::effectsLimit),
        Codec.INT.fieldOf("beam").forGetter(BeaconOptics::beamLimit),
        Codec.INT.fieldOf("base_color").forGetter(BeaconOptics::baseColor)
    ).apply(i, BeaconOptics::new));

    public boolean visibleAt(double height) {
        return effectsLimit == 0 || height < effectsLimit;
    }

    public double clipBeam(double height) {
        return beamLimit == 0 ? height : Math.min(height, beamLimit);
    }

    public record Column(List<ColorBand> bands, BeaconOptics optics) {
        public int topColor() { return bands.getLast().color(); }
    }

    public static Column scan(Level level, BlockPos pos) {
        int top = BeaconHooks.getMaxBeamScanY(level, pos);
        List<ColorBand> bands = new ArrayList<>();
        bands.add(new ColorBand(0, -1));
        int effects = 0, beam = 0;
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
            if (tint == null) continue;
            color = color == null ? tint : FastColor.ARGB32.average(color, tint);
            if (bands.getLast().color() != color) bands.add(new ColorBand(height, color));
        }
        int base = switch (BeaconRules.getBlockId(level.getBlockState(pos.below()))) {
            case BeaconRules.BLOCK_DIAMOND -> 0x59f6ff;
            case BeaconRules.BLOCK_GOLD -> 0xffce38;
            case BeaconRules.BLOCK_EMERALD -> 0x48ff91;
            case BeaconRules.BLOCK_NETHERITE -> 0xc0a0c9;
            default -> 0xffffff;
        };
        return new Column(List.copyOf(bands), new BeaconOptics(effects, beam, base));
    }

    // A common layer must exist in the same grid, at the same Y, under both
    // independently verified pyramids. Vertically stacked builds stay separate.
    public static boolean sharesBase(BlockPos a, int tiersA, String gridA, BlockPos b, int tiersB, String gridB) {
        int overlap = 2 * Math.min(tiersA, tiersB);
        return overlap > 0 && !a.equals(b) && a.getY() == b.getY() && gridA.equals(gridB)
            && Math.abs(a.getX() - b.getX()) <= overlap && Math.abs(a.getZ() - b.getZ()) <= overlap;
    }
}
