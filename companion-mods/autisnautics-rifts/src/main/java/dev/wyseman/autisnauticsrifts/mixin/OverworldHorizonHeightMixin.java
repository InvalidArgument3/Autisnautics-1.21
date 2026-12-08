package dev.wyseman.autisnauticsrifts.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.LevelHeightAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lowers the client sky horizon height from vanilla's hardcoded Y=63 down to
 * {@link LevelHeightAccessor#getMinBuildHeight()} (-64 in Overworld).
 *
 * <p>In Skylands Over the Sea (and underground/underwater caves below Y=63/Y=30),
 * vanilla's Y=63 horizon threshold causes the dark-blue lower sky void hemisphere
 * to render across the lower half of the screen whenever the camera dips below it.
 */
@Mixin(ClientLevel.ClientLevelData.class)
public abstract class OverworldHorizonHeightMixin {

    @Inject(
        method = "getHorizonHeight(Lnet/minecraft/world/level/LevelHeightAccessor;)D",
        at = @At("HEAD"),
        cancellable = true,
        require = 0
    )
    private void autisnautics$lowerHorizonToMinBuildHeight(
        LevelHeightAccessor level,
        CallbackInfoReturnable<Double> cir
    ) {
        if (level != null) {
            cir.setReturnValue((double) level.getMinBuildHeight());
        }
    }
}
