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

public class EffectManaRegen extends MobEffect implements IMobEffectLifecycle, INoCreeperLingering {
    public static final float PCT_REDUCTION_PER_LEVEL = 0.05F;
    public static final String IDENTIFIER = "d56fa65a-b26b-43ba-9bb2-ab12f3e7ab9e";

    public EffectManaRegen() {
        super(MobEffectCategory.BENEFICIAL, 0);
    }

    public void onEffectStarted(LivingEntity entityLivingBaseIn, int amplifier) {
        super.onEffectStarted(entityLivingBaseIn, amplifier);
        Opt.of(PlayerMagicProvider.get(entityLivingBaseIn))
            .ifPresent(m -> m.getCastingResource().addRegenerationModifier("d56fa65a-b26b-43ba-9bb2-ab12f3e7ab9e", -0.05F * (amplifier + 1)));
    }

    @Override
    public void onEffectRemoved(LivingEntity entityLivingBaseIn, int amplifier) {
        Opt.of(PlayerMagicProvider.get(entityLivingBaseIn))
            .ifPresent(m -> m.getCastingResource().removeRegenerationModifier("d56fa65a-b26b-43ba-9bb2-ab12f3e7ab9e"));
    }
}
