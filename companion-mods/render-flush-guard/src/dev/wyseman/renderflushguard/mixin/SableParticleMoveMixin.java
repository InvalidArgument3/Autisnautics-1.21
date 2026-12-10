package dev.wyseman.renderflushguard.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.mixinterface.particle.ParticleExtension;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fast-path for Sable's per-particle wrap (#145 item 2).
 *
 * <p>Sable wraps {@code Particle.move} in
 * {@code sable$moveWithSubLevels} (sable-neoforge-1.21.1-2.0.6). Every call
 * allocates a {@code BoundingBox3d}, an {@code ObjectOpenHashSet} (119 MB/25s
 * in the audit), five {@code Vector3d}s and more, then loops the intersecting
 * sub-levels. Far from any sub-level that whole structure exists only to
 * call the original move once.
 *
 * <p>This injects at the head of Sable's own handler. When the particle has
 * no tracking sub-level, no inherited velocity, and neither its current nor
 * its destination position is inside a client sub-level plot, the handler's
 * intersecting set is necessarily empty for movement purposes, so the
 * original move is called directly and the rest of the handler is skipped.
 * Any particle inside or entering a sub-level, tracking one, or carrying
 * inherited velocity falls through to Sable's handler untouched.
 */
@Mixin(targets = "dev.ryanhcode.sable.mixin.particle.ParticleMixin", remap = false)
public class SableParticleMoveMixin {

    @Shadow
    public double x;

    @Shadow
    public double y;

    @Shadow
    public double z;

    @Shadow
    protected ClientLevel level;

    @Shadow
    private Vector3d sable$inheritedVelocity;

    @Inject(
        method = "sable$moveWithSubLevels",
        at = @At("HEAD"),
        cancellable = true,
        remap = false
    )
    private void renderflushguard$fastPath(
        double dx, double dy, double dz, Operation<Void> original, CallbackInfo ci
    ) {
        if (this.level == null) {
            return;
        }
        if (((ParticleExtension) (Object) this).sable$getTrackingSubLevel() != null) {
            return;
        }
        Vector3d inherited = this.sable$inheritedVelocity;
        if (inherited != null && inherited.lengthSquared() != 0.0) {
            return;
        }
        if (Sable.HELPER.getContainingClient(new Vec3(this.x, this.y, this.z)) != null) {
            return;
        }
        if (Sable.HELPER.getContainingClient(new Vec3(this.x + dx, this.y + dy, this.z + dz)) != null) {
            return;
        }
        original.call(dx, dy, dz);
        ci.cancel();
    }
}
