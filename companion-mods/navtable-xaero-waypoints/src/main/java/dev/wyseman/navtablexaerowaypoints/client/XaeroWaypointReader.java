package dev.wyseman.navtablexaerowaypoints.client;

import dev.wyseman.navtablexaerowaypoints.NavTableXaeroWaypointsMod;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import xaero.common.minimap.waypoints.Waypoint;
import xaero.hud.minimap.BuiltInHudModules;
import xaero.hud.minimap.module.MinimapSession;
import xaero.hud.minimap.waypoint.WaypointColor;
import xaero.hud.minimap.waypoint.set.WaypointSet;
import xaero.hud.minimap.world.MinimapWorld;
import xaero.hud.minimap.world.MinimapWorldManager;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class XaeroWaypointReader {
    public record Entry(
        String name,
        int x,
        int y,
        int z,
        int colorRgb,
        String setName,
        boolean disabled,
        double horizontalDist
    ) {}

    private XaeroWaypointReader() {}

    public static List<Entry> loadCurrentDimensionWaypoints(Vec3 originWorldPos) {
        List<Entry> result = new ArrayList<>();
        if (!ModList.get().isLoaded("xaerominimap")) {
            return result;
        }
        try {
            MinimapSession session = BuiltInHudModules.MINIMAP.getCurrentSession();
            if (session == null) {
                return result;
            }
            MinimapWorldManager worldManager = session.getWorldManager();
            if (worldManager == null) {
                return result;
            }
            MinimapWorld world = worldManager.getCurrentWorld();
            if (world == null) {
                world = worldManager.getAutoWorld();
            }
            if (world == null) {
                return result;
            }

            Set<WaypointSet> sets = new LinkedHashSet<>();
            WaypointSet currentSet = world.getCurrentWaypointSet();
            if (currentSet != null) {
                sets.add(currentSet);
            }
            Iterable<WaypointSet> allSets = world.getIterableWaypointSets();
            if (allSets != null) {
                for (WaypointSet ws : allSets) {
                    if (ws != null) {
                        sets.add(ws);
                    }
                }
            }

            for (WaypointSet ws : sets) {
                String setName = ws.getName() != null ? ws.getName() : "";
                Iterable<Waypoint> waypoints = ws.getWaypoints();
                if (waypoints == null) {
                    continue;
                }
                for (Waypoint wp : waypoints) {
                    if (wp == null) {
                        continue;
                    }
                    String name = wp.getLocalizedName();
                    if (name == null || name.isBlank()) {
                        name = wp.getName();
                    }
                    if (name == null || name.isBlank()) {
                        name = "Unnamed";
                    }
                    int wx = wp.getX();
                    int wy = wp.getY();
                    int wz = wp.getZ();
                    WaypointColor wc = wp.getWaypointColor();
                    int rgb = wc != null ? (wc.getHex() & 0xFFFFFF) : 0xFFFFFF;
                    double dx = wx + 0.5 - originWorldPos.x;
                    double dz = wz + 0.5 - originWorldPos.z;
                    double dist = Math.hypot(dx, dz);
                    result.add(new Entry(name, wx, wy, wz, rgb, setName, wp.isDisabled(), dist));
                }
            }

            result.sort(Comparator.comparingDouble(Entry::horizontalDist));
        } catch (Throwable t) {
            NavTableXaeroWaypointsMod.LOGGER.warn("Failed reading Xaero Minimap waypoints: {}", t.toString());
        }
        return result;
    }
}
