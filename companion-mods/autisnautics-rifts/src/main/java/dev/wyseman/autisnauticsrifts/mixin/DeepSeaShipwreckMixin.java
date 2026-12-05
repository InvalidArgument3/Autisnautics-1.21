package dev.wyseman.autisnauticsrifts.mixin;

import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.structures.ShipwreckStructure;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/**
 * Allows vanilla underwater Shipwrecks to generate on the seabed of oceanworld:deepsea
 * (seaLevel == 300) even near alexscaves:abyssal_chasm.
 */
@Mixin(ShipwreckStructure.class)
public abstract class DeepSeaShipwreckMixin extends Structure {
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

    @Inject(method = "findGenerationPoint", at = @At("RETURN"), cancellable = true)
    private void autisnautics$allowDeepSeaShipwrecks(
        Structure.GenerationContext context,
        CallbackInfoReturnable<Optional<Structure.GenerationStub>> cir
    ) {
        if (this.isBeached || cir.getReturnValue().isPresent()) {
            return;
        }
        if (context.chunkGenerator().getSeaLevel() <= 128) {
            return;
        }
        cir.setReturnValue(onTopOfChunkCenter(
            context,
            Heightmap.Types.OCEAN_FLOOR_WG,
            builder -> this.generatePieces(builder, context)
        ));
    }
}
