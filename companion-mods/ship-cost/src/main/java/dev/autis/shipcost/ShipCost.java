package dev.autis.shipcost;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** Adds one operator command and nothing else: no registry entries, no network payloads. */
@Mod(value = "shipcost", dist = Dist.DEDICATED_SERVER)
public final class ShipCost {
    public ShipCost() {
        NeoForge.EVENT_BUS.addListener(RegisterCommandsEvent.class,
                event -> ShipCostCommand.register(event.getDispatcher()));
        NeoForge.EVENT_BUS.addListener(ServerStoppedEvent.class, event -> ShipCostCommand.reset());
    }
}
