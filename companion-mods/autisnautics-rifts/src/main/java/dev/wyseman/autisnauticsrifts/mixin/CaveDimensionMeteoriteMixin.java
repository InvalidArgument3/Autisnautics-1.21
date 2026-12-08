package dev.wyseman.autisnauticsrifts.mixin;

import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Places AE2 meteorites inside caverns (on real cave floors or buried in cave rock)
 * when generating in {@code dimension_of_caves:cave} ({@code min_y = -48, height = 176}).
 *
 * <p>AE2's {@code MeteoriteStructure.generatePieces} calls {@code ChunkGenerator.getBaseHeight}
 * with {@code WORLD_SURFACE_WG}, which hits the solid ceiling at Y=127 in roofed cave dimensions.
 * Redirecting that lookup to scan the {@link NoiseColumn} for an interior cave floor keeps
 * meteorites inside the playable caverns without punching holes in the ceiling.
 */
@Mixin(targets = "appeng.worldgen.meteorite.MeteoriteStructure", remap = false)
public abstract class CaveDimensionMeteoriteMixin {

    @Redirect(
        method = "generatePieces(Lnet/minecraft/world/level/levelgen/structure/pieces/StructurePiecesBuilder;Lnet/minecraft/world/level/levelgen/structure/Structure$GenerationContext;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/chunk/ChunkGenerator;getBaseHeight(IILnet/minecraft/world/level/levelgen/Heightmap$Types;Lnet/minecraft/world/level/LevelHeightAccessor;Lnet/minecraft/world/level/levelgen/RandomState;)I"
        ),
        remap = false,
        require = 0
    )
    private static int autisnautics$findCaveFloorForMeteorite(
        ChunkGenerator generator,
        int x,
        int z,
        Heightmap.Types type,
        LevelHeightAccessor heightAccessor,
        RandomState randomState
    ) {
        if (heightAccessor.getMinBuildHeight() == -48 && heightAccessor.getHeight() == 176) {
            NoiseColumn column = generator.getBaseColumn(x, z, heightAccessor, randomState);
            // Scan from well below the Y=127 ceiling down to above the Y=-48 floor for a cave floor.
            for (int y = 88; y >= -32; y--) {
                if (column.getBlock(y).isAir() && !column.getBlock(y - 1).isAir()) {
                    return y;
                }
            }
            // Fallback if this column is solid rock: embed underground in the mid-cavern band.
            return 24;
        }
        return generator.getBaseHeight(x, z, type, heightAccessor, randomState);
    }
}
