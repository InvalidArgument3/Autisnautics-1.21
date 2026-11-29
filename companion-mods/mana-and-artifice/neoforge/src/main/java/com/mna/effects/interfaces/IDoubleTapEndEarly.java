package com.mna.effects.interfaces;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

public interface IDoubleTapEndEarly {
    default boolean canEndEarly(LivingEntity player, MobEffectInstance effect) {
        return true;
    }

    default void onRemoved(LivingEntity living, MobEffectInstance effect) {
    }
}
