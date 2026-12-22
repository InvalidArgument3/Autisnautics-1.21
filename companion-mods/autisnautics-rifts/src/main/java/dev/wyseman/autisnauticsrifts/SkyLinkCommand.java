package dev.wyseman.autisnauticsrifts;

import com.mojang.logging.LogUtils;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import qouteall.imm_ptl.core.portal.Portal;
import qouteall.imm_ptl.core.portal.global_portals.GlobalPortalStorage;
import qouteall.imm_ptl.core.portal.global_portals.VerticalConnectingPortal;
import qouteall.imm_ptl.peripheral.dim_stack.DimStackEntry;
import qouteall.imm_ptl.peripheral.dim_stack.DimStackInfo;
import qouteall.imm_ptl.peripheral.dim_stack.DimStackManagement;

final class SkyLinkCommand {
    private SkyLinkCommand() {}

    static int run(CommandSourceStack source) {
        var server = source.getServer();
        if (!DimStackManagement.hasDimStackPortal(server)) {
            return skip(source, "No dimension stack found.");
        }

        DimStackInfo preset = DimStackManagement.getDimStackPreset();
        if (preset == null || preset.entries == null) {
            return skip(source, "Missing dimension stack preset.");
        }
        DimStackEntry sky = null;
        DimStackEntry overworld = null;
        for (DimStackEntry entry : preset.entries) {
            if (entry == null) return skip(source, "Invalid dimension stack entry.");
            if ("autisnautics:sky_islands".equals(entry.dimensionIdStr)) {
                if (sky != null) return skip(source, "Duplicate Sky Islands preset entry.");
                sky = entry;
            } else if ("minecraft:overworld".equals(entry.dimensionIdStr)) {
                if (overworld != null) return skip(source, "Duplicate Overworld preset entry.");
                overworld = entry;
            }
        }
        if (sky == null || overworld == null || preset.entries.indexOf(sky) + 1 != preset.entries.indexOf(overworld)
                || sky.flipped || overworld.flipped || !sky.connectsNext || !overworld.connectsPrevious
                || sky.bottomY == null || overworld.topY == null) {
            return skip(source, "Preset must connect the Sky Islands floor and Overworld ceiling both ways with explicit heights.");
        }

        ServerLevel islands = server.getLevel(sky.getDimension());
        if (islands == null) return skip(source, "Sky Islands dimension is unavailable.");

        int floor = sky.bottomY;
        int ceiling = overworld.topY;
        Portal up = occupiedFace(server.overworld(), ceiling, -1);
        Portal down = occupiedFace(islands, floor, 1);
        if (matches(up, islands, ceiling, floor) && matches(down, server.overworld(), floor, ceiling)) {
            source.sendSuccess(() -> Component.literal("Sky link already exists. No changes made."), false);
            return 0;
        }
        if (up != null || down != null) {
            return skip(source, "Occupied face or partial link. Overworld ceiling: " + up + ", Sky Islands floor: " + down);
        }

        // Same ordering as the dedicated-server preset. Never reapply the entire stack.
        DimStackInfo.createConnectionBetween(sky, overworld, preset.gravityTransform);
        source.sendSuccess(() -> Component.literal("Linked Overworld Y " + ceiling + " and Sky Islands Y " + floor + " both ways."), true);
        return 1;
    }

    private static Portal occupiedFace(ServerLevel level, int height, int normalY) {
        for (Portal portal : GlobalPortalStorage.getGlobalPortals(level)) {
            // A stack connector can occupy this face even if an old preset used another height.
            if (portal.getNormal().y * normalY > 0.99
                    && (portal instanceof VerticalConnectingPortal || portal.getY() == height)) return portal;
        }
        return null;
    }

    private static boolean matches(Portal portal, Level target, int from, int to) {
        return portal instanceof VerticalConnectingPortal && portal.dimensionTo == target.dimension()
                && portal.getY() == from && portal.getDestination().y == to;
    }

    private static int skip(CommandSourceStack source, String reason) {
        LogUtils.getLogger().warn("Skipping sky link: {}", reason);
        source.sendFailure(Component.literal(reason));
        return 0;
    }
}
