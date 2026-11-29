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

public class EffectDampenMagic extends MobEffect implements IMobEffectLifecycle, INoCreeperLingering {
    public EffectDampenMagic() {
        super(MobEffectCategory.NEUTRAL, 0);
    }

    public void onEffectStarted(LivingEntity pLivingEntity, int pAmplifier) {
        super.onEffectStarted(pLivingEntity, pAmplifier);
        Opt.of(PlayerMagicProvider.get(pLivingEntity))
            .ifPresent(m -> m.getCastingResource().addRegenerationModifier("c8072f03-ebf3-40ed-a876-e6c916b86ae4", 0.25F + pAmplifier * 0.1F));
    }

    @Override
    public void onEffectRemoved(LivingEntity pLivingEntity, int pAmplifier) {
        Opt.of(PlayerMagicProvider.get(pLivingEntity))
            .ifPresent(m -> m.getCastingResource().removeRegenerationModifier("c8072f03-ebf3-40ed-a876-e6c916b86ae4"));
    }
}
