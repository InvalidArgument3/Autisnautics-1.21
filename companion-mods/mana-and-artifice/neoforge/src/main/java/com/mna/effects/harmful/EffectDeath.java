package com.mna.effects.harmful;


import com.mna.port.IMobEffectLifecycle;
import com.mna.effects.interfaces.INoCreeperLingering;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.player.Player;

public class EffectDeath extends MobEffect implements IMobEffectLifecycle, INoCreeperLingering {
    public EffectDeath() {
        super(MobEffectCategory.HARMFUL, 0);
    }

    @Override
    public void onEffectRemoved(LivingEntity entity, int amplifier) {
        if (!(entity instanceof Player)) {
            if (entity.getPersistentData().contains("mna:deathflag")) {
                entity.hurt(entity.damageSources().fellOutOfWorld(), Float.MAX_VALUE);
                if (entity.isAlive()) {
                    entity.remove(RemovalReason.KILLED);
                }
            }
        }
    }
}
