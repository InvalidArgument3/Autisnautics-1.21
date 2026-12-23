package com.murllo.beacon.mixin.client;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerMixin {
    @Redirect(
        method = "getFieldOfViewModifier",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/player/AbstractClientPlayer;getAttributeValue(Lnet/minecraft/core/Holder;)D"
        )
    )
    private double murllo$capSpeedFov(AbstractClientPlayer self, Holder<Attribute> attribute) {
        double value = self.getAttributeValue(attribute);
        if (Attributes.MOVEMENT_SPEED.equals(attribute)) {
            MobEffectInstance speedEffect = self.getEffect(MobEffects.MOVEMENT_SPEED);
            if (speedEffect != null && speedEffect.getAmplifier() > 0) {
                double actualMult = 1.0 + 0.2 * (double) (speedEffect.getAmplifier() + 1);
                value = value / actualMult * 1.2;
            }
        }
        return value;
    }
}
