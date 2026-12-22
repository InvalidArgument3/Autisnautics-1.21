package dev.wyseman.autisnauticsclientperf.mixin;

import dev.ryanhcode.sable.api.particle.ParticleSubLevelKickable;
import org.spongepowered.asm.mixin.Mixin;
import pigcart.particlerain.particle.WeatherParticle;

/**
 * Particle Rain's WeatherParticle subclasses already perform their own Level.clip() collision checks.
 * Implementing Sable's ParticleSubLevelKickable opt-out avoids redundant sublevel AABB queries and
 * raycasts in ParticleMixin.sable$moveWithSubLevels() on every rain/snow/dust particle every tick.
 */
@Mixin(value = WeatherParticle.class, remap = false)
public abstract class WeatherParticleMixin implements ParticleSubLevelKickable {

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
