package dev.wyseman.autisnauticsclientperf.mixin;

import dev.ryanhcode.sable.api.particle.ParticleSubLevelKickable;
import net.minecraft.client.particle.SuspendedParticle;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Ambient underwater SuspendedParticles do not need per-tick Sable sublevel intersection queries
 * and raycasts (they already check WaterOcclusionContainer.isOccluded() directly, and Sable's
 * own SuspendedParticleMixin already implements the tracking kick/collide methods).
 */
@Mixin(SuspendedParticle.class)
public abstract class SuspendedParticleMixin implements ParticleSubLevelKickable {

    @Override
    public boolean sable$shouldCareAboutIntersectingSubLevels() {
        return false;
    }
}
