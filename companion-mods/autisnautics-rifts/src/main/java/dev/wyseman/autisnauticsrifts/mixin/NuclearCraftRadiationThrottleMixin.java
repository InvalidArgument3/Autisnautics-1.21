package dev.wyseman.autisnauticsrifts.mixin;

import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Throttles NuclearCraft NeoHaul's RadiationHandler.updateLevelRadiation() to run
 * once every 4 ticks instead of every single tick across every loaded dimension,
 * cutting ~8% Server-thread overhead down to ~1-2% while keeping radiation active.
 * Also skips player radiation ticks & debuffs for Creative and Spectator players.
 */
@Mixin(targets = "com.nred.nuclearcraft.radiation.RadiationHandler", remap = false)
public abstract class NuclearCraftRadiationThrottleMixin {
    @Inject(
        method = "updateLevelRadiation",
        at = @At("HEAD"),
        cancellable = true,
        remap = false,
        require = 0
    )
    private void autisnautics$throttleLevelRadiation(LevelTickEvent.Pre event, CallbackInfo ci) {
        if (event != null && event.getLevel() != null && (event.getLevel().getGameTime() & 3L) != 0L) {
            ci.cancel();
        }
    }

    @Inject(
        method = "updatePlayerRadiation",
        at = @At("HEAD"),
        cancellable = true,
        remap = false,
        require = 0
    )
    private void autisnautics$skipCreativeAndSpectatorRadiation(PlayerTickEvent.Pre event, CallbackInfo ci) {
        if (event != null) {
            Player player = event.getEntity();
            if (player != null && (player.isCreative() || player.isSpectator())) {
                ci.cancel();
            }
        }
    }
}
