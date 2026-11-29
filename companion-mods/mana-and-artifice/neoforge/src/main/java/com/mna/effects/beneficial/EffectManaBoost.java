package com.mna.effects.beneficial;


import com.mna.port.IMobEffectLifecycle;
import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import com.mna.effects.interfaces.INoCreeperLingering;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import com.mna.port.capabilities.Opt;
import com.mna.port.capabilities.Opt;

public class EffectManaBoost extends MobEffect implements IMobEffectLifecycle, INoCreeperLingering {
    public static final int MANA_BOOST_PER_LEVEL = 50;
    public static final String modifier_key = "9ed65596-16d7-11eb-adc1-0242ac120002";

    public EffectManaBoost() {
        super(MobEffectCategory.BENEFICIAL, 0);
    }

    public void onEffectStarted(LivingEntity entityLivingBaseIn, int amplifier) {
        super.onEffectStarted(entityLivingBaseIn, amplifier);
        Opt.of(PlayerMagicProvider.get(entityLivingBaseIn))
            .ifPresent(m -> m.getCastingResource().addModifier("9ed65596-16d7-11eb-adc1-0242ac120002", 50 * (amplifier + 1)));
    }

    @Override
    public void onEffectRemoved(LivingEntity entityLivingBaseIn, int amplifier) {
        Opt.of(PlayerMagicProvider.get(entityLivingBaseIn))
            .ifPresent(m -> m.getCastingResource().removeModifier("9ed65596-16d7-11eb-adc1-0242ac120002"));
    }
}
