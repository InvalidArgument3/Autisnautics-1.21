package com.mna.port;

import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

/**
 * 1.21.1 replacement for MobEffect#removeAttributeModifiers(LivingEntity, AttributeMap, int).
 */
public interface IMobEffectLifecycle {
    default void onEffectRemoved(LivingEntity entity, int amplifier) {}

    @EventBusSubscriber(modid = "mna", bus = EventBusSubscriber.Bus.GAME)
    final class Events {
        private Events() {}

        @SubscribeEvent
        public static void onRemove(MobEffectEvent.Remove event) {
            if (!event.isCanceled() && event.getEffectInstance() != null
                    && event.getEffectInstance().getEffect().value() instanceof IMobEffectLifecycle lc) {
                lc.onEffectRemoved(event.getEntity(), event.getEffectInstance().getAmplifier());
            }
        }

        @SubscribeEvent
        public static void onExpired(MobEffectEvent.Expired event) {
            if (!event.isCanceled() && event.getEffectInstance() != null
                    && event.getEffectInstance().getEffect().value() instanceof IMobEffectLifecycle lc) {
                lc.onEffectRemoved(event.getEntity(), event.getEffectInstance().getAmplifier());
            }
        }
    }
}
