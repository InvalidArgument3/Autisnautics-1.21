package com.mna.effects.neutral;


import com.mna.port.IMobEffectLifecycle;
import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import com.mna.effects.interfaces.INoCreeperLingering;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import com.mna.port.capabilities.Opt;
import com.mna.port.capabilities.Opt;

public class EffectManaStunt extends MobEffect implements IMobEffectLifecycle, INoCreeperLingering {
    public static final float increase_per_level = 0.2F;
    public static final String modifier_key = "f85477b0-216d-11eb-adc1-0242ac120002";

    public EffectManaStunt() {
        super(MobEffectCategory.BENEFICIAL, 0);
    }

    public void onEffectStarted(LivingEntity entityLivingBaseIn, int amplifier) {
        super.onEffectStarted(entityLivingBaseIn, amplifier);
        Opt.of(PlayerMagicProvider.get(entityLivingBaseIn))
            .ifPresent(m -> m.getCastingResource().addRegenerationModifier("f85477b0-216d-11eb-adc1-0242ac120002", 0.2F * (amplifier + 1)));
    }

    @Override
    public void onEffectRemoved(LivingEntity entityLivingBaseIn, int amplifier) {
        Opt.of(PlayerMagicProvider.get(entityLivingBaseIn))
            .ifPresent(m -> m.getCastingResource().removeRegenerationModifier("f85477b0-216d-11eb-adc1-0242ac120002"));
    }
}
