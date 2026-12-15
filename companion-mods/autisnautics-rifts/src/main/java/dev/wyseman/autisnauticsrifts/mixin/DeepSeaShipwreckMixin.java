package dev.wyseman.autisnauticsrifts.mixin;

import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.structures.ShipwreckStructure;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/**
 * Confines vanilla underwater Shipwrecks to the seabed of oceanworld:deepsea (seaLevel 300), also
 * near alexscaves:abyssal_chasm. The sky-island Overworld is an ocean world too (seaLevel 188) with
 * the same ocean biomes, so any dimension below {@link #DEEPSEA_MIN_SEA_LEVEL} never starts one.
 */
@Mixin(ShipwreckStructure.class)
public abstract class DeepSeaShipwreckMixin extends Structure {
    @Unique
    private static final int DEEPSEA_MIN_SEA_LEVEL = 256;

    @Shadow
    @Final
    public boolean isBeached;

    protected DeepSeaShipwreckMixin(StructureSettings settings) {
        super(settings);
    }

    @Shadow
    private void generatePieces(StructurePiecesBuilder builder, Structure.GenerationContext context) {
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
    private void autisnautics$allowDeepSeaShipwrecks(
        Structure.GenerationContext context,
        CallbackInfoReturnable<Optional<Structure.GenerationStub>> cir
    ) {
        if (this.isBeached || cir.getReturnValue().isPresent()) {
            return;
        }
        if (context.chunkGenerator().getSeaLevel() < DEEPSEA_MIN_SEA_LEVEL) {
            return;
        }
        cir.setReturnValue(onTopOfChunkCenter(
            context,
            Heightmap.Types.OCEAN_FLOOR_WG,
            builder -> this.generatePieces(builder, context)
        ));
    }
}
