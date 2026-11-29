package com.mna.effects.harmful;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.resources.ResourceLocation;

public class EffectChill extends SimpleHarmfulEffect {
    public EffectChill() {
        this.addAttributeModifier(Attributes.MOVEMENT_SPEED, ResourceLocation.parse("7107de5e-7ce8-4030-940e-514c1f160890"), -0.15F, Operation.ADD_MULTIPLIED_TOTAL);
    }

    public boolean isDurationEffectTick(int pDuration, int pAmplifier) {
        int k = 50 >> pAmplifier;
        return k > 0 ? pDuration % k == 0 : true;
    }

    public boolean applyEffectTick(LivingEntity pLivingEntity, int pAmplifier) {
        if (pLivingEntity.canFreeze()) {
            pLivingEntity.setTicksFrozen(pLivingEntity.getTicksFrozen() + 5 * pAmplifier);
        }
            return true;
    }
}
