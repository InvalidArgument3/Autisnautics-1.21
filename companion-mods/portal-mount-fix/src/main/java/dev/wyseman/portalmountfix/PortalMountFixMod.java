package dev.wyseman.portalmountfix;

import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Iterator;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

@Mod(PortalMountFixMod.MOD_ID)
public final class PortalMountFixMod {
    public static final String MOD_ID = "portalmountfix";
    public static final Logger LOGGER = LoggerFactory.getLogger("PortalMountFix");

    private static final class PendingSync {
        final ServerPlayer player;
        final Entity vehicle;
        int ticksRemaining;

        PendingSync(ServerPlayer player, Entity vehicle, int ticksRemaining) {
            this.player = player;
            this.vehicle = vehicle;
            this.ticksRemaining = ticksRemaining;
        }
    }

    private static final Queue<PendingSync> PENDING_SYNCS = new ConcurrentLinkedQueue<>();

    public PortalMountFixMod() {
        NeoForge.EVENT_BUS.addListener(PortalMountFixMod::onServerTick);
        NeoForge.EVENT_BUS.addListener(PortalMountFixMod::onPlayerLogout);
        NeoForge.EVENT_BUS.addListener(PortalMountFixMod::onServerStopped);
        LOGGER.info("Loaded Portal Mount Fix");
    }

    private static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PENDING_SYNCS.removeIf(sync -> sync.player == player || sync.player.getUUID().equals(player.getUUID()));
        }
    }

    private static void onServerStopped(ServerStoppedEvent event) {
        PENDING_SYNCS.clear();
    }

    /**
     * Immediately sends a passengers packet and schedules follow-up resyncs 1 and 3 ticks later
     * so clients stay mounted even if ClientboundAddEntityPacket for the teleported vehicle is
     * flushed on the next entity-tracker tick.
     */
    public static void schedulePassengerSync(ServerPlayer player, Entity vehicle) {
        if (player == null || vehicle == null || player.connection == null) {
            return;
        }
        syncPassengers(player, vehicle);
        PENDING_SYNCS.add(new PendingSync(player, vehicle, 1));
        PENDING_SYNCS.add(new PendingSync(player, vehicle, 3));
    }

    private static void syncPassengers(ServerPlayer player, Entity vehicle) {
        player.connection.send(new ClientboundSetPassengersPacket(vehicle));
        CobblemonPortalBridge.syncSeats(player, vehicle);
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        if (PENDING_SYNCS.isEmpty()) {
            return;
        }
        Iterator<PendingSync> it = PENDING_SYNCS.iterator();
        while (it.hasNext()) {
            PendingSync sync = it.next();
            if (--sync.ticksRemaining > 0) {
                continue;
            }
            it.remove();
            ServerPlayer player = sync.player;
            Entity vehicle = sync.vehicle;
            if (player.isRemoved() || vehicle.isRemoved() || player.connection == null) {
                continue;
            }
            if (player.getVehicle() == vehicle) {
                syncPassengers(player, vehicle);
            }
        }
    }
}
