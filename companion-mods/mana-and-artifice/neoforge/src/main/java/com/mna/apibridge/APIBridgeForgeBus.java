package com.mna.apibridge;

import com.mna.Registries;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;

@EventBusSubscriber(modid = "mna", bus = Bus.GAME)
public class APIBridgeForgeBus {
    @SubscribeEvent
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        Registries.Shape.get().getValues().stream().forEach(s -> s.lookupAttributeConfig());
        Registries.SpellEffect.get().getValues().stream().forEach(c -> c.lookupAttributeConfig());
    }
}
