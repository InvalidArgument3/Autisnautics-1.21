package com.mna.entities.ai;

import java.util.EnumSet;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.AABB;

public class RetaliateOnAttackGoal extends TargetGoal {
    private static final TargetingConditions HURT_BY_TARGETING = TargetingConditions.forCombat().ignoreLineOfSight().ignoreInvisibilityTesting();
    private boolean entityCallsForHelp;
    private int revengeTimerOld;
    private final Class<?>[] excludedReinforcementTypes;
    private Class<?>[] reinforcementTypes;

    public RetaliateOnAttackGoal(Mob creatureIn, Class<?>... excludeReinforcementTypes) {
        super(creatureIn, true);
        this.excludedReinforcementTypes = excludeReinforcementTypes;
        this.setFlags(EnumSet.of(Flag.TARGET));
    }

    public boolean canUse() {
        int i = this.mob.getLastHurtByMobTimestamp();
        LivingEntity livingentity = this.mob.getLastHurtByMob();
        if (livingentity == this.mob) {
            this.mob.setLastHurtByMob(null);
            return false;
        }

        if (i != this.revengeTimerOld && livingentity != null) {
            if (livingentity.getType() == EntityType.PLAYER && this.mob.level().getGameRules().getBoolean(GameRules.RULE_UNIVERSAL_ANGER)) {
                return false;
            }

            for (Class<?> oclass : this.excludedReinforcementTypes) {
                if (oclass.isAssignableFrom(livingentity.getClass())) {
                    return false;
                }
            }

            return this.canAttack(livingentity, HURT_BY_TARGETING);
        } else {
            return false;
        }
    }

    public RetaliateOnAttackGoal setCallsForHelp(Class<?>... reinforcementTypes) {
        this.entityCallsForHelp = true;
        this.reinforcementTypes = reinforcementTypes;
        return this;
    }

    public void start() {
        this.mob.setTarget(this.mob.getLastHurtByMob());
        this.targetMob = this.mob.getTarget();
        this.revengeTimerOld = this.mob.getLastHurtByMobTimestamp();
        this.unseenMemoryTicks = 300;
        if (this.entityCallsForHelp) {
            this.alertOthers();
        }

        super.start();
    }

    protected void alertOthers() {
        double d0 = this.getFollowDistance();
        AABB axisalignedbb = AABB.unitCubeFromLowerCorner(this.mob.position()).inflate(d0, 10.0, d0);

        label56:
        for (Mob mobentity : this.mob.level().getEntitiesOfClass(this.mob.getClass(), axisalignedbb)) {
            if (this.mob != mobentity
                && mobentity.getTarget() == null
                && (!(this.mob instanceof TamableAnimal) || ((TamableAnimal)this.mob).getOwner() == ((TamableAnimal)mobentity).getOwner())
                && !mobentity.isAlliedTo(this.mob.getLastHurtByMob())) {
                if (this.reinforcementTypes != null) {
                    boolean flag = false;
                    Class[] var8 = this.reinforcementTypes;
                    int var9 = var8.length;
                    int var10 = 0;

                    while (true) {
                        if (var10 < var9) {
                            Class<?> oclass = var8[var10];
                            if (mobentity.getClass() != oclass) {
                                var10++;
                                continue;
                            }

                            flag = true;
                        }

                        if (!flag) {
                            break;
                        }
                        continue label56;
                    }
                }

                this.setAttackTarget(mobentity, this.mob.getLastHurtByMob());
            }
        }
    }

    protected void setAttackTarget(Mob mobIn, LivingEntity targetIn) {
        mobIn.setTarget(targetIn);
    }
}
