package com.mna.api.entities.construct;

import com.mna.api.effects.MAEffects;
import com.mna.api.entities.DamageHelper;
import com.mna.api.events.construct.ConstructSprayEffectEvent;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;
import net.neoforged.neoforge.common.NeoForgeMod;
import com.mna.port.Effects;
import com.mna.port.ItemHelper;

@EventBusSubscriber(modid = "mna", bus = Bus.GAME)
public class DefaultFluidEventHandlers {
    @SubscribeEvent
    public static void onConstructSprayTarget(ConstructSprayEffectEvent event) {
        if (event.getFluid().isSame(Fluids.LAVA)) {
            event.getTarget()
                .hurt(DamageHelper.createSourcedType(DamageTypes.LAVA, event.getConstruct().level().registryAccess(), event.getConstruct()), 4.0F);
            event.getTarget().igniteForSeconds(15);
        } else if (event.getFluid().isSame(Fluids.WATER)) {
            event.getTarget().clearFire();
            if (!event.getTarget().hasEffect(Effects.holder(MAEffects.SOAKED))) {
                event.getTarget().addEffect(new MobEffectInstance(Effects.holder(MAEffects.SOAKED), 200));
            }

            if (!event.isTargetFriendly()) {
                event.getTarget()
                    .hurt(DamageHelper.createSourcedType(DamageHelper.FROST, event.getConstruct().level().registryAccess(), event.getConstruct()), 2.0F);
            }

            event.getTarget()
                .knockback(0.5, event.getConstruct().getX() - event.getTarget().getX(), event.getConstruct().getZ() - event.getTarget().getZ());
        } else if (event.getFluid().isSame(NeoForgeMod.MILK.get())) {
            event.getTarget().removeEffectsCuredBy(net.neoforged.neoforge.common.EffectCures.MILK);
        }
    }
}
