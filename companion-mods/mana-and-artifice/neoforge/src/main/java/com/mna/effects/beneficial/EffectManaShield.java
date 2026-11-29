package com.mna.effects.beneficial;


import com.mna.port.IMobEffectLifecycle;
import com.mna.capabilities.entity.MAPFX;
import com.mna.effects.interfaces.INoCreeperLingering;
import com.mna.effects.particles.EffectWithCustomClientParticles;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeMap;

public class EffectManaShield extends EffectWithCustomClientParticles implements IMobEffectLifecycle, INoCreeperLingering {
    public EffectManaShield() {
        super(MobEffectCategory.BENEFICIAL, 0, MAPFX.Flag.MANA_SHIELD);
    }

    public void onEffectStarted(LivingEntity entityLivingBaseIn, int amplifier) {
        super.onEffectStarted(entityLivingBaseIn, amplifier);
    }

    @Override
    public void onEffectRemoved(LivingEntity entityLivingBaseIn, int amplifier) {
    }

    public float getReductionCost(int amplifier) {
        return 20.0F;
    }
}
