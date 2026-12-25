package dev.wyseman.portalmountfix;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * Modded seats can override positionRider without overriding getPassengerRidingPosition.
 * Capture the actual offset before IP detaches the player and use it for every adjustment
 * within this one transfer, including after the server replaces the vehicle.
 */
public record SeatOffset(Entity rider, UUID vehicleId, Vec3 offset) {
    private static final ThreadLocal<SeatOffset> ACTIVE = new ThreadLocal<>();

    public static SeatOffset current() {
        return ACTIVE.get();
    }

    public static void during(Entity player, Runnable transfer) {
        Entity vehicle = player == null ? null : player.getVehicle();
        if (vehicle == null) {
            transfer.run();
            return;
        }
        var previous = ACTIVE.get();
        var ride = CobblemonPortalBridge.captureRide(vehicle);
        int seat = AircraftBridge.seat(player);
        ACTIVE.set(new SeatOffset(player, vehicle.getUUID(), vehicle.position().subtract(player.position())));
        try {
            transfer.run();
            Entity replacement = player.getVehicle();
            if (replacement != null && replacement != vehicle && replacement.getUUID().equals(vehicle.getUUID())) {
                AircraftBridge.restoreSeat(player, seat);
                AircraftBridge.transfer(vehicle, replacement);
            }
            if (ride != null) ride.accept(replacement);
        } finally {
            if (previous == null) ACTIVE.remove();
            else ACTIVE.set(previous);
        }
    }
}
