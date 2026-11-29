package com.mna.port;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;

/**
 * 1.21.1 takes {@code Holder<MobEffect>} everywhere Forge 1.20.1 took a bare {@code MobEffect}.
 * The mod resolves effects from its own registry or from {@link BuiltInRegistries#MOB_EFFECT}, so
 * wrapping at the call site keeps the effect identity.
 */
public final class Effects {

    private Effects() {}

    public static Holder<MobEffect> holder(MobEffect effect) {
        return effect == null ? null : BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect);
    }
}
