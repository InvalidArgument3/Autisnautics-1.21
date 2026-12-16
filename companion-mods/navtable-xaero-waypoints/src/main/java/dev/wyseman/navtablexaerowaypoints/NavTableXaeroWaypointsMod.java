package dev.wyseman.navtablexaerowaypoints;

import dev.wyseman.navtablexaerowaypoints.network.SetNavTableTargetPayload;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(NavTableXaeroWaypointsMod.MOD_ID)
public final class NavTableXaeroWaypointsMod {
    public static final String MOD_ID = "navtablexaerowaypoints";
    public static final Logger LOGGER = LoggerFactory.getLogger("NavTableXaeroWaypoints");

    public NavTableXaeroWaypointsMod(IEventBus modBus) {
        modBus.addListener(this::registerPayloads);
        LOGGER.info("Loaded NavTable Xaero Waypoints");
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1").optional();
        registrar.playToServer(
            SetNavTableTargetPayload.TYPE,
            SetNavTableTargetPayload.STREAM_CODEC,
            SetNavTableTargetPayload::handleServer
        );
    }
}
