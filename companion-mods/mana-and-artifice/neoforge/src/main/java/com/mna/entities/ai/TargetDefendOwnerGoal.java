package com.mna.entities.ai;

import com.mna.api.entities.ISummonTargetPredicate;
import com.mna.tools.SummonUtils;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;

public class TargetDefendOwnerGoal<T extends LivingEntity> extends NearestAttackableTargetGoal<T> {
    public TargetDefendOwnerGoal(Mob goalOwnerIn, Class<T> targetClassIn, int targetChanceIn, boolean checkSight, boolean nearbyOnlyIn) {
        super(goalOwnerIn, targetClassIn, targetChanceIn, checkSight, nearbyOnlyIn, null);
        this.targetConditions = new SummonEntityPredicate().range(this.getFollowDistance() * 2.0).selector(e -> {
            boolean friendly = SummonUtils.isTargetFriendly(e, SummonUtils.getSummoner(goalOwnerIn));
            boolean result = !friendly;
            if (goalOwnerIn instanceof ISummonTargetPredicate) {
                result = ((ISummonTargetPredicate)goalOwnerIn).shouldSummonTarget(e, friendly);
            }

            return result;
        }).ignoreInvisibilityTesting();
    }

    protected void findTarget() {
        this.target = this.mob
            .level()
            .getNearestEntity(
                this.targetType,
                this.targetConditions,
                this.mob,
                this.mob.getX(),
                this.mob.getEyeY(),
                this.mob.getZ(),
                this.getTargetSearchArea(this.getFollowDistance())
            );
    }
}
