package com.mna.api.timing;

import java.util.ArrayList;
import java.util.HashMap;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;

@EventBusSubscriber(modid = "mna", bus = Bus.GAME)
public class DelayedEventQueue {
    private static HashMap<ResourceKey<Level>, ArrayList<IDelayedEvent>> _events = new HashMap<>();

    @SubscribeEvent
    public static void worldTick(LevelTickEvent.Post event) {
        if (!event.getLevel().isClientSide()) {
            if (_events.containsKey(event.getLevel().dimension())) {
                ArrayList<IDelayedEvent> worldDelayedEvents = _events.get(event.getLevel().dimension());

                for (int i = 0; i < worldDelayedEvents.size(); i++) {
                    if (worldDelayedEvents.get(i).tick()) {
                        worldDelayedEvents.remove(i);
                        i--;
                    }
                }
            }
        }
    }

    public static void pushEvent(Level world, IDelayedEvent event) {
        if (event.getID() != null) {
            if (!_events.containsKey(world.dimension())) {
                _events.put(world.dimension(), new ArrayList<>());
            }

            _events.get(world.dimension()).add(event);
        }
    }

    public static boolean hasEvent(Level world, String identifier) {
        return !_events.containsKey(world.dimension())
            ? false
            : _events.get(world.dimension()).stream().anyMatch(e -> e.getID() != null && e.getID().equals(identifier));
    }
}
