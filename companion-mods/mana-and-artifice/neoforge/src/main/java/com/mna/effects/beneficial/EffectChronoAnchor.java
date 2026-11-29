package com.mna.effects.beneficial;


import com.mna.port.IMobEffectLifecycle;
import com.mna.api.capabilities.IPlayerMagic;
import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import com.mna.effects.interfaces.INoCreeperLingering;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.player.Player;
import com.mna.port.capabilities.Opt;
import com.mna.port.capabilities.Opt;

public class EffectChronoAnchor extends MobEffect implements IMobEffectLifecycle, INoCreeperLingering {
    public EffectChronoAnchor() {
        super(MobEffectCategory.BENEFICIAL, 0);
    }

    public void onEffectStarted(LivingEntity entityLivingBaseIn, int amplifier) {
        super.onEffectStarted(entityLivingBaseIn, amplifier);
        if (entityLivingBaseIn instanceof Player) {
            IPlayerMagic magic = Opt.of(PlayerMagicProvider.get(entityLivingBaseIn)).orElse(null);
            if (magic != null) {
                magic.getChronoAnchorData().fromPlayer((Player)entityLivingBaseIn);
            }
        }
    }

    @Override
    public void onEffectRemoved(LivingEntity entityLivingBaseIn, int amplifier) {
        if (entityLivingBaseIn instanceof Player) {
            Opt.of(PlayerMagicProvider.get(entityLivingBaseIn)).ifPresent(m -> {
                m.getChronoAnchorData().revert((Player)entityLivingBaseIn);
                m.setNeedsChronoExhaustion();
            });
        }
    }
}
