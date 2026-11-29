package com.mna.effects.harmful;


import com.mna.port.IMobEffectLifecycle;
import com.mna.effects.interfaces.INoCreeperLingering;
import com.mna.tools.SummonUtils;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.goal.Goal.Flag;

public class EffectMindControl extends MobEffect implements IMobEffectLifecycle, INoCreeperLingering {
    public EffectMindControl() {
        super(MobEffectCategory.HARMFUL, 0);
    }

    public boolean applyEffectTick(LivingEntity entityLivingBaseIn, int amplifier) {
        if (entityLivingBaseIn instanceof Mob mob) {
            mob.targetSelector.disableControlFlag(Flag.TARGET);
            if (mob.getTarget() == null || !mob.getTarget().isAlive()) {
                mob.setTarget(null);
                this.controlTarget(mob);
            }
        }
            return true;
    }

    private void controlTarget(Mob host) {
        int controllerID = host.getPersistentData().getInt("mind_controller");
        if (controllerID >= 1) {
            Entity controller = host.level().getEntity(controllerID);
            if (controller != null && controller instanceof LivingEntity) {
                host.level()
                    .getEntitiesOfClass(
                        LivingEntity.class,
                        host.getBoundingBox().inflate(10.0),
                        e -> e != host
                            && !SummonUtils.isTargetFriendly(e, (LivingEntity)controller)
                            && Math.abs(e.getY() - host.getY()) <= 10.0
                            && host.getSensing().hasLineOfSight(e)
                    )
                    .stream()
                    .sorted((a, b) -> (int)(a.distanceToSqr(host) - b.distanceToSqr(host)))
                    .findFirst()
                    .ifPresent(e -> host.setTarget(e));
            }
        }
    }

    public boolean isDurationEffectTick(int duration, int amplifier) {
        return duration % 20 == 0;
    }

    @Override
    public void onEffectRemoved(LivingEntity entityLivingBaseIn, int amplifier) {
        this.resetAIFlags(entityLivingBaseIn);
    }

    private void resetAIFlags(LivingEntity entityLivingBaseIn) {
        if (entityLivingBaseIn instanceof Mob mob) {
            mob.targetSelector.enableControlFlag(Flag.TARGET);
        }
    }
}
