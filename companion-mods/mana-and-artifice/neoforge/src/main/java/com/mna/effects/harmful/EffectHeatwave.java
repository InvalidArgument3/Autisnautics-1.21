package com.mna.effects.harmful;


import com.mna.port.IMobEffectLifecycle;
import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import com.mna.effects.interfaces.INoCreeperLingering;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.player.Player;
import com.mna.port.capabilities.Opt;
import com.mna.port.capabilities.Opt;

public class EffectHeatwave extends SimpleHarmfulEffect implements IMobEffectLifecycle, INoCreeperLingering {
    public static final String ID_MANA_REGEN_SLOW = "705bf838-ed4b-4d88-8a27-c3ac20ecae82";

    public void onEffectStarted(LivingEntity living, int amp) {
        if (living instanceof Player) {
            Opt.of(PlayerMagicProvider.get(living))
                .ifPresent(m -> m.getCastingResource().addRegenerationModifier("705bf838-ed4b-4d88-8a27-c3ac20ecae82", 1.0F - 0.1F * (amp + 1)));
        }
    }

    @Override
    public void onEffectRemoved(LivingEntity living, int amp) {
        if (living instanceof Player) {
            Opt.of(PlayerMagicProvider.get(living))
                .ifPresent(m -> m.getCastingResource().removeRegenerationModifier("705bf838-ed4b-4d88-8a27-c3ac20ecae82"));
        }
    }

    public boolean isDurationEffectTick(int pDuration, int pAmplifier) {
        return true;
    }

    public boolean applyEffectTick(LivingEntity pLivingEntity, int pAmplifier) {
        if (pLivingEntity instanceof Player) {
            ((Player)pLivingEntity).causeFoodExhaustion(0.005F * (pAmplifier + 1));
        }
            return true;
    }
}
