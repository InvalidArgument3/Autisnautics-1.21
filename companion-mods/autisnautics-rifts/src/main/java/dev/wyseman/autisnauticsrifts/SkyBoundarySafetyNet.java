package dev.wyseman.autisnauticsrifts;

import java.util.List;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import qouteall.imm_ptl.core.compat.sable_integration.IPSableCompatHelper;
import qouteall.imm_ptl.core.portal.Portal;
import qouteall.imm_ptl.core.portal.global_portals.GlobalPortalStorage;
import qouteall.imm_ptl.core.portal.global_portals.VerticalConnectingPortal;
import qouteall.imm_ptl.core.teleportation.ServerTeleportationManager;

/**
 * Server-side safety net for the Overworld &lt;-&gt; Sky Islands vertical boundary.
 *
 * <p>Immersive Portals' {@link VerticalConnectingPortal} is a zero-thickness horizontal plane.
 * Players riding fast mounts (Cobblemon, gyros, elytra, etc.) can overshoot the plane in a single
 * tick and remain in the source dimension above/below the portal. This listener detects players
 * (and their root vehicle) that have overshot the live {@code overworld &lt;-&gt; sky_islands}
 * connector planes and routes them through {@link ServerTeleportationManager}.
 *
 * <p>No world NBT changes or operator commands are required; portal heights are read dynamically
 * from {@link GlobalPortalStorage}.
 */
public final class SkyBoundarySafetyNet {
    private static final Logger LOGGER = LoggerFactory.getLogger("AutisnauticsRifts");

    private static final ResourceKey<Level> SKY_ISLANDS_KEY = ResourceKey.create(
        Registries.DIMENSION,
        ResourceLocation.fromNamespaceAndPath("autisnautics", "sky_islands")
    );

    /** How far past the zero-thickness portal plane an entity must be before the safety net triggers. */
    private static final double OVERSHOOT_MARGIN = 2.0;

    /** Minimum vertical clearance placed past the destination portal plane to avoid ping-ponging. */
    private static final double EXIT_CLEARANCE = 2.5;

    /** Maximum vertical offset carried across when rescuing an entity that flew far past the plane. */
    private static final double MAX_CARRIED_OFFSET = 64.0;

    /** Cooldown in ticks after an IP teleport before the safety net may intervene for the same entity. */
    private static final long TELEPORT_COOLDOWN_TICKS = 40L;

    private SkyBoundarySafetyNet() {}

    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        var players = server.getPlayerList().getPlayers();
        if (players.isEmpty()) {
            return;
        }

        ServerLevel overworld = server.overworld();
        ServerLevel skyIslands = server.getLevel(SKY_ISLANDS_KEY);
        if (overworld == null || skyIslands == null) {
            return;
        }

        Portal upPortal = findVerticalConnector(overworld, SKY_ISLANDS_KEY, -1.0);
        Portal downPortal = findVerticalConnector(skyIslands, Level.OVERWORLD, 1.0);
        if (upPortal == null && downPortal == null) {
            return;
        }

        ServerTeleportationManager tm = ServerTeleportationManager.of(server);

        for (ServerPlayer player : List.copyOf(players)) {
            if (!player.isAlive() || IPSableCompatHelper.isRidingOnShip(player)) {
                continue;
            }
            Entity root = player.getRootVehicle();
            if (!root.isAlive() || root.level() != player.level()) {
                continue;
            }
            if (tm.isTeleporting(player) || tm.isTeleporting(root)
                || tm.isJustTeleported(player, TELEPORT_COOLDOWN_TICKS)
                || tm.isJustTeleported(root, TELEPORT_COOLDOWN_TICKS)) {
                continue;
            }

            ResourceKey<Level> dim = root.level().dimension();
            double y = root.getY();

            if (upPortal != null && dim == Level.OVERWORLD) {
                double ceilingY = upPortal.getY();
                if (y >= ceilingY + OVERSHOOT_MARGIN) {
                    double skyFloorY = upPortal.getDestination().y;
                    double offset = Math.min(MAX_CARRIED_OFFSET, Math.max(EXIT_CLEARANCE, y - ceilingY));
                    Vec3 dest = new Vec3(root.getX(), skyFloorY + offset, root.getZ());
                    rescue(tm, player, root, SKY_ISLANDS_KEY, dest, "overworld->sky_islands", y, ceilingY);
                }
            } else if (downPortal != null && dim == SKY_ISLANDS_KEY) {
                double skyFloorY = downPortal.getY();
                if (y <= skyFloorY - OVERSHOOT_MARGIN) {
                    double ceilingY = downPortal.getDestination().y;
                    double offset = Math.min(MAX_CARRIED_OFFSET, Math.max(EXIT_CLEARANCE, skyFloorY - y));
                    Vec3 dest = new Vec3(root.getX(), ceilingY - offset, root.getZ());
                    rescue(tm, player, root, Level.OVERWORLD, dest, "sky_islands->overworld", y, skyFloorY);
                }
            }
        }
    }

    private static void rescue(
        ServerTeleportationManager tm,
        ServerPlayer player,
        Entity root,
        ResourceKey<Level> targetDim,
        Vec3 dest,
        String direction,
        double currentY,
        double portalY
    ) {
        if (root != player) {
            LOGGER.info(
                "[AutisnauticsRifts] Sky boundary safety net caught {} riding {} ({}): y={} past portalY={}, teleporting to y={}",
                player.getGameProfile().getName(),
                root.getType().getDescriptionId(),
                direction,
                String.format("%.1f", currentY),
                String.format("%.1f", portalY),
                String.format("%.1f", dest.y)
            );
            // The vehicle-only IP method clones the mount and drops its passengers in the
            // source world. Ask IP to transfer the rider, using feet coordinates, so it
            // brings the vehicle and sends the client a dimension-aware position update.
            Vec3 riderFeet = dest.add(player.position().subtract(root.position()));
            tm.forceTeleportPlayer(player, targetDim, riderFeet, true);
        } else {
            LOGGER.info(
                "[AutisnauticsRifts] Sky boundary safety net caught {} ({}): y={} past portalY={}, teleporting to y={}",
                player.getGameProfile().getName(),
                direction,
                String.format("%.1f", currentY),
                String.format("%.1f", portalY),
                String.format("%.1f", dest.y)
            );
            tm.forceTeleportPlayer(player, targetDim, dest, false);
        }
    }

    private static Portal findVerticalConnector(ServerLevel level, ResourceKey<Level> targetDim, double normalYSign) {
        for (Portal portal : GlobalPortalStorage.getGlobalPortals(level)) {
            if (portal instanceof VerticalConnectingPortal
                && portal.dimensionTo == targetDim
                && portal.getNormal().y * normalYSign > 0.99) {
                return portal;
            }
        }
        return null;
    }
}
