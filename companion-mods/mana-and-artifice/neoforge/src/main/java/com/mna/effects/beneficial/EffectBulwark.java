package com.mna.effects.beneficial;

import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.resources.ResourceLocation;

public class EffectBulwark extends SimpleBeneficialEffect {
    public EffectBulwark() {
        this.addAttributeModifier(Attributes.ARMOR, ResourceLocation.parse("72a01976-f534-43f6-b664-28d8fd4ba8bb"), 4.0, Operation.ADD_VALUE);
    }
}
