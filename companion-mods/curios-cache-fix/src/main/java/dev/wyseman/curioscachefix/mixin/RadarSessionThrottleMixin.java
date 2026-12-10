package dev.wyseman.curioscachefix.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xaero.hud.minimap.radar.RadarSession;

/**
 * Xaero's {@code RadarSession.update} walks every tracked entity each call
 * and asks {@code Entity.isInvisibleTo} (Iron's Spellbooks curio check ->
 * {@code Curios.itemCacheKey}) per entity. At 60+ FPS that is 60 full entity
 * sweeps per second for data that changes at tick rate at most.
 *
 * <p>Run one sweep in {@value #STRIDE} calls. Radar positions are re-read
 * every sweep, so worst-case icon lag is 3 extra frames; entities still
 * show, appear, and disappear exactly as before.
 */
@Mixin(value = RadarSession.class, remap = false)
public abstract class RadarSessionThrottleMixin {

    @Unique
    private static final int curioscachefix$STRIDE = 4;

    @Unique
    private int curioscachefix$calls;

    @Inject(method = "update", at = @At("HEAD"), cancellable = true, remap = false)
    private void curioscachefix$throttle(ClientLevel level, Entity viewEntity, Player player, CallbackInfo ci) {
        if (++this.curioscachefix$calls % curioscachefix$STRIDE != 0) {
            ci.cancel();
        }
    }
}
