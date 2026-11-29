package com.mna.effects.beneficial;

import com.mna.api.capabilities.resource.ICastingResource;
import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import com.mna.port.capabilities.Opt;
import com.mna.port.capabilities.Opt;

public class EffectInstantMana extends MobEffect {
    public EffectInstantMana(int liquidColorIn) {
        super(MobEffectCategory.BENEFICIAL, liquidColorIn);
    }

    public void applyInstantenousEffect(Entity source, Entity indirectSource, LivingEntity entityLivingBaseIn, int amplifier, double health) {
        if (entityLivingBaseIn instanceof Player) {
            Opt.of(PlayerMagicProvider.get(entityLivingBaseIn)).ifPresent(m -> {
                ICastingResource cr = m.getCastingResource();
                if (cr.artificialRestore()) {
                    float restored = (amplifier + 1) * 0.2F * cr.getMaxAmount();
                    cr.restore(restored);
                }
            });
        }
    }

    public boolean isInstantenous() {
        return true;
    }
}
