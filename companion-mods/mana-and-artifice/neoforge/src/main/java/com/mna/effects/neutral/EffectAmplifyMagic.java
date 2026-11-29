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

public class EffectAmplifyMagic extends MobEffect implements IMobEffectLifecycle, INoCreeperLingering {
    public EffectAmplifyMagic() {
        super(MobEffectCategory.NEUTRAL, 0);
    }

    public void onEffectStarted(LivingEntity pLivingEntity, int pAmplifier) {
        super.onEffectStarted(pLivingEntity, pAmplifier);
        Opt.of(PlayerMagicProvider.get(pLivingEntity))
            .ifPresent(m -> m.getCastingResource().addRegenerationModifier("a7ba491b-39c3-480d-adc8-0af061d7ef04", -0.25F + pAmplifier * -0.1F));
    }

    @Override
    public void onEffectRemoved(LivingEntity pLivingEntity, int pAmplifier) {
        Opt.of(PlayerMagicProvider.get(pLivingEntity))
            .ifPresent(m -> m.getCastingResource().removeRegenerationModifier("a7ba491b-39c3-480d-adc8-0af061d7ef04"));
    }
}
