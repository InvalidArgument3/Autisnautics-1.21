package dev.wyseman.autisnauticsrifts;

import java.util.Map;
import net.minecraft.world.level.Level;

/**
 * Maps each dimension in the Autisnautics stack to its depth tier (0 = Overworld .. 9 = End)
 * so progression systems (such as Infernal Mobs scaling) can ramp difficulty smoothly with depth.
 */
public final class RiftDimensionDepth {
    private static final Map<String, Integer> DEPTH_BY_DIM = Map.ofEntries(
        Map.entry("autisnautics:sky_islands", 0),
        Map.entry("minecraft:overworld", 0),
        Map.entry("oceanworld:deepsea", 1),
        Map.entry("dimension_of_caves:cave", 2),
        Map.entry("infinite_abyss:first_layer", 3),
        Map.entry("deeperdarker:otherside", 4),
        Map.entry("undergarden:undergarden", 5),
        Map.entry("infernalcross:dimension", 6),
        Map.entry("minecraft:the_nether", 7),
        Map.entry("autisnautics:molten_depths", 8),
        Map.entry("minecraft:the_end", 9),
        Map.entry("thaumaturge:outer_lands", 5),
        Map.entry("dimdungeons:dungeon_dimension", 3),
        Map.entry("stellaris:moon", 7),
        Map.entry("stellaris:mars", 8),
        Map.entry("stellaris:mercury", 9),
        Map.entry("stellaris:venus", 9)
    );

    private RiftDimensionDepth() {}

    public static int of(Level level) {
        if (level == null) return 0;
        String dim = level.dimension().location().toString();
        Integer known = DEPTH_BY_DIM.get(dim);
        if (known != null) return known;
        if (dim.startsWith("stellaris:")) return 8;
        return 2;
    }

    public static int scaleDenominator(int base, int depth, double decayPerLayer, int minDenominator) {
        if (base <= minDenominator || depth <= 0) return Math.max(1, base);
        int scaled = (int) Math.round(base * Math.pow(decayPerLayer, depth));
        return Math.max(minDenominator, scaled);
    }
}
