package com.mna.effects.beneficial;

import com.mna.effects.EffectInit;
import net.minecraft.world.entity.LivingEntity;
import com.mna.port.Effects;

public class EffectSoar extends SimpleBeneficialEffect {
    public EffectSoar() {
        super(1825251);
    }

    public static boolean canSoar(LivingEntity entity) {
        return entity.hasEffect(Effects.holder(EffectInit.SOAR.get()));
    }
}
