package dev.wyseman.autisnauticsclientperf.mixin;

import dev.ryanhcode.sable.api.particle.ParticleSubLevelKickable;
import net.minecraft.client.particle.BaseAshSmokeParticle;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Smoke/ash/dust plume particles do not need per-tick Sable sublevel intersection queries and raycasts.
 */
@Mixin(BaseAshSmokeParticle.class)
public abstract class BaseAshSmokeParticleMixin implements ParticleSubLevelKickable {

    @Override
    public boolean sable$shouldCareAboutIntersectingSubLevels() {
        return false;
    }

    @Override
    public boolean sable$shouldKickFromTracking() {
        return false;
    }

    @Override
    public boolean sable$shouldCollideWithTrackingSubLevel() {
        return false;
    }
}
