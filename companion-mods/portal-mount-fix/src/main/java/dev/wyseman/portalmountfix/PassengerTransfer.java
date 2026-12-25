package dev.wyseman.portalmountfix;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import qouteall.imm_ptl.core.McHelper;
import qouteall.imm_ptl.core.compat.sable_integration.IPSableCompatHelper;
import qouteall.imm_ptl.core.ducks.IEServerPlayerEntity;
import qouteall.imm_ptl.core.teleportation.ServerTeleportationManager;

import java.util.IdentityHashMap;
import java.util.function.Consumer;

/** IP handles a single player and their immediate vehicle. Keep the rest of the riding tree with them. */
public final class PassengerTransfer {
    private PassengerTransfer() {}

    private record Seat(Entity entity, Entity parent, Vec3 offset, int index, Consumer<Entity> ride) {}

    public static void transfer(ServerTeleportationManager manager, ServerPlayer player,
                                ResourceKey<Level> target, Runnable original) {
        Entity root = player.getRootVehicle();
        if (root == player || player.level().dimension() == target || player.server.getLevel(target) == null
            || root instanceof Player || IPSableCompatHelper.isRidingOnShip(player)) {
            original.run();
            return;
        }
        if (root.getPassengers().size() == 1 && player.getVehicle() == root && !player.isVehicle()) {
            SeatOffset.during(player, original);
            return;
        }

        // Save the order before dismounting. The passenger whose camera crossed first
        // need not be the driver. Entity IDs are reused, so map old objects by identity.
        var seats = root.getSelfAndPassengers()
            .map(e -> new Seat(e, e.getVehicle(), e.position().subtract(player.position()),
                AircraftBridge.seat(e), CobblemonPortalBridge.captureRide(e))).toList();
        for (Seat seat : seats.reversed()) {
            if (seat.parent() == null) continue;
            if (seat.entity() instanceof ServerPlayer rider) {
                ((IEServerPlayerEntity) rider).ip_stopRidingWithoutTeleportRequest();
            } else {
                seat.entity().stopRiding();
            }
        }

        original.run();
        var moved = new IdentityHashMap<Entity, Entity>();
        Vec3 arrival = player.position();
        for (Seat seat : seats) {
            Entity entity = seat.entity();
            Vec3 feet = arrival.add(seat.offset());
            if (entity instanceof ServerPlayer rider) {
                if (rider != player) manager.forceTeleportPlayer(rider, target, feet, true);
            } else {
                entity = manager.teleportVehicleAcrossDimensions(entity, target, feet.add(McHelper.getEyeOffset(entity)));
            }
            moved.put(seat.entity(), entity);
            Entity parent = moved.get(seat.parent());
            if (parent == null) continue;
            if (entity instanceof ServerPlayer rider) {
                ((IEServerPlayerEntity) rider).ip_startRidingWithoutTeleportRequest(parent);
            } else {
                entity.startRiding(parent, true);
            }
        }
        for (Seat seat : seats) {
            Entity entity = moved.get(seat.entity());
            AircraftBridge.restoreSeat(entity, seat.index());
            AircraftBridge.transfer(seat.entity(), entity);
            if (seat.ride() != null) seat.ride().accept(entity);
            if (entity instanceof ServerPlayer rider && rider.getVehicle() != null) {
                PortalMountFixMod.schedulePassengerSync(rider, rider.getVehicle());
            }
        }
    }
}
