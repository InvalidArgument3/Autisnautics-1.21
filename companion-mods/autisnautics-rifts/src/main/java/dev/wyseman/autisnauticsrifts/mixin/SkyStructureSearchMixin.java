package dev.wyseman.autisnauticsrifts.mixin;

import com.mojang.datafixers.util.Pair;
import dev.wyseman.autisnauticsrifts.SkyLandStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChunkGenerator.class)
public abstract class SkyStructureSearchMixin {
    // Placement checks run after region I/O. Skip the search entirely when none
    // of the requested structures can generate here. Preserve mixed map tags.
    @Inject(method = "findNearestMapStructure", at = @At("HEAD"), cancellable = true)
    private void autisnautics$skipImpossibleSearch(
        ServerLevel level, HolderSet<Structure> structures, BlockPos origin, int radius, boolean skipKnown,
        CallbackInfoReturnable<Pair<BlockPos, Holder<Structure>>> cir
    ) {
        if (SkyLandStructures.isSky(level.getChunkSource().getGenerator())) {
            return;
        }
        for (Holder<Structure> structure : structures) {
            if (!structure.unwrapKey().map(key -> SkyLandStructures.isRestricted(key.location())).orElse(false)) {
                return;
            }
        }
        cir.setReturnValue(null);
    }
}
