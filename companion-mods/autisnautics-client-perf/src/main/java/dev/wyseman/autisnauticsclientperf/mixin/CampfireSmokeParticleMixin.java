package dev.wyseman.autisnauticsclientperf.mixin;

import dev.ryanhcode.sable.api.particle.ParticleSubLevelKickable;
import net.minecraft.client.particle.CampfireSmokeParticle;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Campfire smoke particles do not need per-tick Sable sublevel intersection queries and raycasts.
 */
@Mixin(CampfireSmokeParticle.class)
public abstract class CampfireSmokeParticleMixin implements ParticleSubLevelKickable {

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
