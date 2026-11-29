package com.mna.brewing;

import com.mna.effects.EffectInit;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.alchemy.Potion;
import com.mna.port.Effects;

public class ManaPotion extends Potion {
    public ManaPotion(int amplifier) {
        super(new MobEffectInstance(Effects.holder(EffectInit.INSTANT_MANA.get()), 0, amplifier));
    }
}
