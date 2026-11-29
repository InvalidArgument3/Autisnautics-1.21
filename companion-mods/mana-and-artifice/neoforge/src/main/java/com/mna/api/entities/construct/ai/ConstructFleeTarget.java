package com.mna.api.entities.construct.ai;

import com.mna.api.entities.construct.ConstructCapability;
import com.mna.api.entities.construct.IConstruct;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.util.GoalUtils;
import net.minecraft.world.entity.ai.util.RandomPos;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.phys.Vec3;

public class ConstructFleeTarget extends AvoidEntityGoal<LivingEntity> {
    final IConstruct<?> construct;

    public ConstructFleeTarget(IConstruct<?> construct, float pMaxDistance, double pWalkSpeedModifier, double pSprintSpeedModifier) {
        super(construct.asEntity(), LivingEntity.class, pMaxDistance, pWalkSpeedModifier, pSprintSpeedModifier);
        this.construct = construct;
    }

    public boolean canUse() {
        if (this.construct.getIntelligence() >= 16
            && !this.construct.getConstructData().isCapabilityEnabled(ConstructCapability.BLOCK)
            && this.construct
                .getConstructData()
                .isAnyCapabilityEnabled(ConstructCapability.CAST_SPELL, ConstructCapability.RANGED_ATTACK, ConstructCapability.FLUID_DISPENSE)) {
            AbstractGolem constructEntity = this.construct.asEntity();
            this.toAvoid = constructEntity.getTarget();
            if (this.toAvoid == null) {
                return false;
            }

            if (!(constructEntity.distanceTo(this.toAvoid) > 4.0F) && !this.construct.isRangedAttacking()) {
                Vec3 vec3 = getPosAway(this.construct, 10, 7, this.toAvoid.position());
                if (vec3 == null) {
                    return false;
                }

                if (this.toAvoid.distanceToSqr(vec3.x, vec3.y, vec3.z) < this.toAvoid.distanceToSqr(this.mob)) {
                    return false;
                }

                if (this.construct.getConstructData().isCapabilityEnabled(ConstructCapability.FLY)) {
                    for (int count = 0;
                        count < 5 && constructEntity.level().isEmptyBlock(BlockPos.containing(vec3.x, vec3.y, vec3.z));
                        vec3 = vec3.add(0.0, 1.0, 0.0)
                    ) {
                        count++;
                    }

                    vec3 = vec3.subtract(0.0, 1.0, 0.0);
                }

                this.path = this.pathNav.createPath(vec3.x, vec3.y, vec3.z, 0);
                return this.path != null;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    @Nullable
    private static Vec3 getPosAway(IConstruct<?> pMob, int pRadius, int pYRange, Vec3 pVectorPosition) {
        AbstractGolem constructEntity = pMob.asEntity();
        Vec3 vec3 = constructEntity.position().subtract(pVectorPosition);
        return RandomPos.generateRandomPos(constructEntity, () -> {
            BlockPos blockpos = RandomPos.generateRandomDirectionWithinRadians(constructEntity.getRandom(), pRadius, pYRange, 0, vec3.x, vec3.z, (float) (Math.PI / 2));
            return blockpos == null ? null : generateRandomPosTowardDirection(pMob, pRadius, false, blockpos);
        });
    }

    @Nullable
    private static BlockPos generateRandomPosTowardDirection(IConstruct<?> pMob, int pRadius, boolean pShortCircuit, BlockPos pPos) {
        AbstractGolem constructEntity = pMob.asEntity();
        BlockPos blockpos = RandomPos.generateRandomPosTowardDirection(constructEntity, pRadius, constructEntity.getRandom(), pPos);
        if (!pMob.getConstructData().isCapabilityEnabled(ConstructCapability.FLY) && GoalUtils.isNotStable(constructEntity.getNavigation(), blockpos)) {
            return null;
        } else {
            return !GoalUtils.isOutsideLimits(blockpos, constructEntity) && !GoalUtils.hasMalus(constructEntity, blockpos) ? blockpos : null;
        }
    }
}
