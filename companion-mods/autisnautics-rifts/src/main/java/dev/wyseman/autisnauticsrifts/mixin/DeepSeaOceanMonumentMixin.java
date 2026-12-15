package dev.wyseman.autisnauticsrifts.mixin;

import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.structures.OceanMonumentStructure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;
import java.util.Set;

/**
 * Confines vanilla Ocean Monuments to oceanworld:deepsea (seaLevel 300). The sky-island Overworld
 * is also an ocean world (seaLevel 188) with the same ocean biomes, so biome lists cannot tell the two
 * apart; any dimension below {@link #DEEPSEA_MIN_SEA_LEVEL} never starts one. In deepsea it also
 * allows monuments when alexscaves:abyssal_chasm is within the 29-block surrounding check.
 */
@Mixin(OceanMonumentStructure.class)
public abstract class DeepSeaOceanMonumentMixin extends Structure {
    protected DeepSeaOceanMonumentMixin(StructureSettings settings) {
        super(settings);
    }

    @Unique
    private static final int DEEPSEA_MIN_SEA_LEVEL = 256;

    @Shadow
    private static void generatePieces(StructurePiecesBuilder builder, Structure.GenerationContext context) {
        throw new AssertionError();
    }

    @Inject(method = "findGenerationPoint", at = @At("HEAD"), cancellable = true)
    private void autisnautics$deepSeaOnly(
        Structure.GenerationContext context,
        CallbackInfoReturnable<Optional<Structure.GenerationStub>> cir
    ) {
        if (context.chunkGenerator().getSeaLevel() < DEEPSEA_MIN_SEA_LEVEL) {
            cir.setReturnValue(Optional.empty());
        }
    }

    @Inject(method = "findGenerationPoint", at = @At("RETURN"), cancellable = true)
    private void autisnautics$allowDeepSeaMonuments(
        Structure.GenerationContext context,
        CallbackInfoReturnable<Optional<Structure.GenerationStub>> cir
    ) {
        if (cir.getReturnValue().isPresent()) {
            return;
        }
        if (context.chunkGenerator().getSeaLevel() < DEEPSEA_MIN_SEA_LEVEL) {
            return;
        }
        int x = context.chunkPos().getBlockX(9);
        int z = context.chunkPos().getBlockZ(9);
        Set<Holder<Biome>> surrounding = context.biomeSource().getBiomesWithin(
            x, context.chunkGenerator().getSeaLevel(), z, 29, context.randomState().sampler()
        );
        for (Holder<Biome> holder : surrounding) {
            if (!holder.is(BiomeTags.REQUIRED_OCEAN_MONUMENT_SURROUNDING)) {
                return;
            }
        }
        cir.setReturnValue(onTopOfChunkCenter(
            context,
            Heightmap.Types.OCEAN_FLOOR_WG,
            builder -> generatePieces(builder, context)
        ));
    }
}
