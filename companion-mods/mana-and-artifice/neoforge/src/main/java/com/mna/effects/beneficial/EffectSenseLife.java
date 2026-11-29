package com.mna.effects.beneficial;

import com.mna.ManaAndArtifice;
import com.mna.effects.interfaces.INoCreeperLingering;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public class EffectSenseLife extends MobEffect implements INoCreeperLingering {
    public EffectSenseLife() {
        super(MobEffectCategory.BENEFICIAL, 11900952);
    }

    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        super.applyEffectTick(entity, amplifier);
        int range = (1 + amplifier) * 16;
        if (entity.level().isClientSide() && entity == ManaAndArtifice.instance.proxy.getClientPlayer()) {
            Player player = ManaAndArtifice.instance.proxy.getClientPlayer();
            int durationRemaining = player.getEffect(com.mna.port.Effects.holder(this)).getDuration();
            player.level().getEntities(player, player.getBoundingBox().inflate(range * 2), e -> e instanceof LivingEntity).forEach(e -> {
                boolean glow = ((LivingEntity)e).getEffect(MobEffects.GLOWING) != null;
                e.setSharedFlag(6, false);
                e.setGlowingTag(glow);
            });
            if (durationRemaining > 1) {
                player.level().getEntities(player, player.getBoundingBox().inflate(range), e -> e instanceof LivingEntity).forEach(e -> {
                    e.setSharedFlag(6, true);
                    e.setGlowingTag(true);
                });
            }
        }
            return true;
    }

    public boolean isDurationEffectTick(int duration, int amplifier) {
        return true;
    }
}
