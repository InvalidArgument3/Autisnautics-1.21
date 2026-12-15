package dev.wyseman.autisnauticsrifts.mixin;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;
import java.util.Set;

/**
 * Confines the land structures in {@link #SKY_ONLY} to autisnautics:sky_islands. The sky-island
 * Overworld shares its biomes with the new sky layer, so biome lists cannot tell them apart; these
 * structures are re-enabled in Structurify and rejected here everywhere except the sky layer.
 * In the sky layer a start is also rejected unless there is ground under its centre and the four
 * points 24 blocks out, so villages and the like do not start in the open sky or on a sliver of island.
 */
@Mixin(Structure.class)
public abstract class SkyIslandsStructuresMixin {
    @Unique
    private static final ResourceLocation SKY_SETTINGS = ResourceLocation.parse("autisnautics:sky_islands");

    @Unique
    private static final int GROUND_MIN_Y = 205;

    @Unique
    private static final int SPREAD = 24;

    @Unique
    private static final Set<String> SKY_ONLY = Set.of(
        "minecraft:village_plains", "minecraft:village_desert", "minecraft:village_savanna",
        "minecraft:village_snowy", "minecraft:village_taiga",
        "terralith:fortified_village", "terralith:fortified_desert_village",
        "minecraft:trial_chambers", "minecraft:pillager_outpost", "minecraft:mansion",
        "minecraft:desert_pyramid", "minecraft:jungle_pyramid", "minecraft:igloo", "terralith:igloo"
    );

    // findValidGenerationPoint is the common entry of generate() and of StructureCheck (/locate, maps),
    // so gating it keeps the overworld from even trying (generate() alone made /locate crawl there).
    @Inject(method = "findValidGenerationPoint", at = @At("HEAD"), cancellable = true)
    private void autisnautics$skyOnly(
        Structure.GenerationContext context,
        CallbackInfoReturnable<Optional<Structure.GenerationStub>> cir
    ) {
        ResourceLocation id = context.registryAccess().registryOrThrow(Registries.STRUCTURE).getKey((Structure) (Object) this);
        if (id == null || !SKY_ONLY.contains(id.toString())) {
            return;
        }
        ChunkGenerator generator = context.chunkGenerator();
        if (!(generator instanceof NoiseBasedChunkGenerator noise) || !noise.generatorSettings().is(SKY_SETTINGS)) {
            cir.setReturnValue(Optional.empty());
            return;
        }
        int cx = context.chunkPos().getMiddleBlockX();
        int cz = context.chunkPos().getMiddleBlockZ();
        int[][] points = {{0, 0}, {SPREAD, 0}, {-SPREAD, 0}, {0, SPREAD}, {0, -SPREAD}};
        for (int[] p : points) {
            int h = generator.getFirstOccupiedHeight(cx + p[0], cz + p[1], Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState());
            if (h <= GROUND_MIN_Y) {
                cir.setReturnValue(Optional.empty());
                return;
            }
        }
    }
}
