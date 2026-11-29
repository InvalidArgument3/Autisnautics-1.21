package com.mna.events;

import com.mna.effects.interfaces.IInputDisable;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.EntityInteract;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.EntityInteractSpecific;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.LeftClickBlock;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickItem;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;

@EventBusSubscriber(modid = "mna", bus = Bus.GAME)
public class InputDisabler {
    public static int getDisableInputMask(LivingEntity entity) {
        int mask = 0;

        for (MobEffectInstance effect : entity.getActiveEffects()) {
            if (effect.getEffect() instanceof IInputDisable) {
                mask |= ((IInputDisable)effect.getEffect()).getDisableMask();
            }
        }

        return mask;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLeftClickBlock(LeftClickBlock event) {
        int mask = getDisableInputMask(event.getEntity());
        if ((mask & IInputDisable.InputMask.LEFT_CLICK.mask()) != 0) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRightClickBlock(RightClickBlock event) {
        int mask = getDisableInputMask(event.getEntity());
        if ((mask & IInputDisable.InputMask.RIGHT_CLICK.mask()) != 0) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRightClickItem(RightClickItem event) {
        int mask = getDisableInputMask(event.getEntity());
        if ((mask & IInputDisable.InputMask.RIGHT_CLICK.mask()) != 0) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onEntityInteractSpecific(EntityInteractSpecific event) {
        int mask = getDisableInputMask(event.getEntity());
        if ((mask & IInputDisable.InputMask.RIGHT_CLICK.mask()) != 0) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onEntityInteract(EntityInteract event) {
        int mask = getDisableInputMask(event.getEntity());
        if ((mask & IInputDisable.InputMask.RIGHT_CLICK.mask()) != 0) {
            event.setCanceled(true);
        }
    }
}
