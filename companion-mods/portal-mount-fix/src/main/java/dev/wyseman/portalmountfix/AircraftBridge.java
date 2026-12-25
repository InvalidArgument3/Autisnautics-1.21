package dev.wyseman.portalmountfix;

import immersive_aircraft.entity.EngineVehicle;
import immersive_aircraft.entity.VehicleEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;

/** EngineVehicle saves fuel and inventory to NBT, but its running engine and bank are transient. */
public final class AircraftBridge {
    private AircraftBridge() {}

    public static void transfer(Entity source, Entity destination) {
        if (ModList.get().isLoaded("immersive_aircraft")) {
            Aircraft.copy(source, destination);
        }
    }

    public static int seat(Entity rider) {
        return ModList.get().isLoaded("immersive_aircraft") ? Aircraft.seat(rider) : -1;
    }

    public static void restoreSeat(Entity rider, int seat) {
        if (seat >= 0) Aircraft.restoreSeat(rider, seat);
    }

    private static final class Aircraft {
        static int seat(Entity rider) {
            return rider.getVehicle() instanceof VehicleEntity plane ? plane.getSeatIndex(rider) : -1;
        }

        static void restoreSeat(Entity rider, int seat) {
            if (rider instanceof Player player && player.getVehicle() instanceof VehicleEntity plane) {
                plane.changeSeat(player, seat);
            }
        }

        static void copy(Entity source, Entity destination) {
            if (source instanceof EngineVehicle oldPlane && destination instanceof EngineVehicle plane) {
                plane.setZRot(oldPlane.getRoll());
                plane.prevRoll = oldPlane.prevRoll;
                plane.enginePower.reset(oldPlane.enginePower.getSmooth());
                plane.engineRotation.reset(oldPlane.engineRotation.getSmooth());
                // Client throttle comes from server entity data. Setting it locally can send input.
                if (!plane.level().isClientSide) {
                    plane.setEngineTarget(oldPlane.getEngineTarget());
                }
            }
        }
    }
}
