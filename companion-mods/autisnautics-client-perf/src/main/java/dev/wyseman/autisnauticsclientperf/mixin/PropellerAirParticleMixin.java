package dev.wyseman.autisnauticsclientperf.mixin;

import dev.eriksonn.aeronautics.content.particle.PropellerAirParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;

/**
 * Skips the heavy Entity.collideBoundingBox() + BlockCollisions + ImmutableList allocation
 * in PropellerAirParticle.move() when the particle is moving through open air (including
 * high-RPM propeller gusts up to 4 blocks/tick by checking midpoint and destination blocks).
 * Particles that approach or enter a solid block still run full collision identically.
 */
@Mixin(value = PropellerAirParticle.class, remap = false)
public abstract class PropellerAirParticleMixin {

    @Unique
    private static final BlockPos.MutableBlockPos AUTISNAUTICS$TMP_POS = new BlockPos.MutableBlockPos();

    @Redirect(
        method = "move(DDD)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;collideBoundingBox(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Lnet/minecraft/world/level/Level;Ljava/util/List;)Lnet/minecraft/world/phys/Vec3;"
        )
    )
    private static Vec3 autisnautics$fastAirCollision(
            Entity entity,
            Vec3 vec,
            AABB collisionBox,
            Level level,
            List<VoxelShape> potentialHits
    ) {
        double dx = vec.x;
        double dy = vec.y;
        double dz = vec.z;
        double distSq = dx * dx + dy * dy + dz * dz;
        if (distSq < 16.0) {
            double bx = (collisionBox.minX + collisionBox.maxX) * 0.5;
            double by = (collisionBox.minY + collisionBox.maxY) * 0.5;
            double bz = (collisionBox.minZ + collisionBox.maxZ) * 0.5;
            if (autisnautics$isPassable(level, bx + dx, by + dy, bz + dz)) {
                if (distSq < 0.75 || autisnautics$isPassable(level, bx + dx * 0.5, by + dy * 0.5, bz + dz * 0.5)) {
                    return vec;
                }
            }
        }
        return Entity.collideBoundingBox(entity, vec, collisionBox, level, potentialHits);
    }

    @Unique
    private static boolean autisnautics$isPassable(Level level, double x, double y, double z) {
        AUTISNAUTICS$TMP_POS.set(Mth.floor(x), Mth.floor(y), Mth.floor(z));
        BlockState state = level.getBlockState(AUTISNAUTICS$TMP_POS);
        return state.isAir() || state.getCollisionShape(level, AUTISNAUTICS$TMP_POS).isEmpty();
    }
}
