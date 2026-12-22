package dev.wyseman.autisnauticsrifts;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;

import java.util.Set;

/** Shared by structure placement and map searches. */
public final class SkyLandStructures {
    private SkyLandStructures() {}

    private static final ResourceLocation SKY_SETTINGS = ResourceLocation.parse("autisnautics:sky_islands");
    private static final Set<String> SKY_ONLY = Set.of(
        "minecraft:village_plains", "minecraft:village_desert", "minecraft:village_savanna",
        "minecraft:village_snowy", "minecraft:village_taiga",
        "terralith:fortified_village", "terralith:fortified_desert_village",
        "minecraft:trial_chambers", "minecraft:pillager_outpost", "minecraft:mansion",
        "minecraft:desert_pyramid", "minecraft:jungle_pyramid", "minecraft:igloo", "terralith:igloo",
        "modernfoundry:sky_slime_island", "modernfoundry:clay_island"
    );

    public static boolean isSky(ChunkGenerator generator) {
        return generator instanceof NoiseBasedChunkGenerator noise && noise.generatorSettings().is(SKY_SETTINGS);
    }

    public static boolean isRestricted(ResourceLocation id) {
        return id != null && SKY_ONLY.contains(id.toString());
    }
}
